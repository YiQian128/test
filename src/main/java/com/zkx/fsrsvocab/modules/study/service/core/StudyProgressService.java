package com.zkx.fsrsvocab.modules.study.service.core;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.settings.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.study.dto.StudyGradeResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyNextResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGroupResp;
import com.zkx.fsrsvocab.modules.study.entity.ReviewLog;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroupItem;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupItemStatus;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupStatus;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupType;
import com.zkx.fsrsvocab.modules.study.fsrs.FsrsEngine;
import com.zkx.fsrsvocab.modules.study.mapper.ReviewLogMapper;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupItemMapper;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupMapper;
import com.zkx.fsrsvocab.modules.study.mapper.UserDailyStatsMapper;
import com.zkx.fsrsvocab.modules.study.service.selector.StudyNextSelector;
import com.zkx.fsrsvocab.modules.study.util.StudyTime;
import com.zkx.fsrsvocab.modules.words.entity.UserWordState;
import com.zkx.fsrsvocab.modules.words.enums.UserWordStatus;
import com.zkx.fsrsvocab.modules.words.mapper.UserWordStateMapper;
import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.State;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
/**
 * StudyProgressService：学习进度推进与评分提交流程（M4 核心）。
 * <p>
 * 关键职责：
 * <ul>
 *   <li>处理 submitGrade 的幂等：以 (user_id, request_id) 为准；相同 request_id 重放同一响应。</li>
 *   <li>并发一致性：事务内锁定当前用户进行中的 study_group 行（FOR UPDATE），保证评分提交流程串行执行。</li>
 *   <li>事务内锁定 user_word_state 行并更新：状态（NEW/LEARNING/RELEARNING/REVIEW）、due_at、FSRS state。</li>
 *   <li>维护 study_group_item/study_group 的 done_count 与完成状态；DONE 的语义为“该卡片毕业进入 REVIEW”。</li>
 *   <li>写入 review_log（审计 + 重放响应），并增量更新 user_daily_stats（按日汇总）。</li>
 * </ul>
 * <p>
 * 时间口径：【存储/比较】UTC（DB DATETIME=UTC 语义）；FSRS 计算使用 Instant（UTC）；【展示】接口返回前按 user_settings.timezone_id 转换。
 */


@Service
@RequiredArgsConstructor
public class StudyProgressService {


    private static final int DEFAULT_LEARN_AHEAD_MINUTES = 20;

    private final StudyGroupMapper groupMapper;
    private final StudyGroupItemMapper itemMapper;
    private final UserWordStateMapper userWordStateMapper;
    private final UserDailyStatsMapper dailyStatsMapper;
    private final ReviewLogMapper reviewLogMapper;
    private final UserSettingsService userSettingsService;
    private final FsrsEngine fsrsEngine;
    private final StudyNextSelector nextSelector;
    private final StudyGroupService groupService;
    private final ObjectMapper objectMapper;
    /**
     * submitGrade：执行业务操作（study）。
     * <p>可能写入数据库；应在事务内保证一致性。
     */


    @Transactional
    public StudyGradeResp submitGrade(Long userId, String requestId, Long wordId, int rating, Integer reviewDurationMs) {

        if (!StringUtils.hasText(requestId)) {
            throw BizException.of(ErrorCode.REQUEST_ID_REQUIRED);
        }
        if (rating < 1 || rating > 4) {
            throw BizException.of(ErrorCode.INVALID_GRADE);
        }


        StudyGradeResp idempotent = loadIdempotentRespIfExists(userId, requestId);
        if (idempotent != null) {
            return idempotent;
        }


        // 并发保护：锁定进行中批次（同一用户的 submitGrade 串行执行）
        StudyGroup group = groupService.requireActiveGroupForUpdate(userId);
        LocalDateTime now = nowLocal();
        UserSettings settings = requireSettings(userId);
        int learnAheadMinutes = resolveLearnAheadMinutes(settings);
        ZoneId userZone = StudyTime.parseUserZoneOrDefault(settings.getTimezoneId());


        // 幂等加固：并发同 requestId 时，第二个请求会在 group 行锁处等待。
        // 第一个请求提交后，response_json 已写入，此处再次检查可直接回放，避免误报 NEXT_ITEM_MISMATCH。
        StudyGradeResp idempotentAfterLock = loadIdempotentRespIfExists(userId, requestId);
        if (idempotentAfterLock != null) {
            return idempotentAfterLock;
        }


        Long expectedWordId = nextSelector.selectNextWordIdForGuard(userId, group, now, learnAheadMinutes);
        if (expectedWordId == null) {
            StudyNextResp next = nextSelector.selectNext(userId, group, now, learnAheadMinutes);
            LocalDateTime cutoff = now.plusMinutes(learnAheadMinutes);
            LocalDateTime nextDueAtView = StudyTime.toUserLocalFromUtcLdt(next.getNextDueAt(), userZone);
            LocalDateTime cutoffView = StudyTime.toUserLocalFromUtcLdt(cutoff, userZone);
            String msg = String.format(
                    "Not due yet. nextDueAt=%s, learnAheadCutoff=%s",
                    nextDueAtView,
                    cutoffView
            );
            throw BizException.of(ErrorCode.NOT_DUE_YET, msg);
        }
        if (!wordId.equals(expectedWordId)) {
            String msg = String.format(
                    "Next item mismatch. expectedWordId=%d, actualWordId=%d",
                    expectedWordId,
                    wordId
            );
            throw BizException.of(ErrorCode.STUDY_NEXT_ITEM_MISMATCH, msg);
        }


        StudyGroupItem item = groupService.requirePendingItemForUpdate(group.getId(), wordId);


        ReviewLog log = new ReviewLog();
        log.setUserId(userId);
        log.setGroupId(group.getId());
        log.setWordId(wordId);
        log.setRequestId(requestId);
        log.setRating(rating);
        log.setReviewedAt(now);
        log.setCreatedAt(now);
        log.setUpdatedAt(now);
        try {
            reviewLogMapper.insert(log);
        } catch (DuplicateKeyException dup) {
            // review_log 仅对 (user_id, request_id) 做唯一约束；DuplicateKey 只应被视为“相同 requestId 的幂等重放/处理中”。
            StudyGradeResp resp = loadIdempotentRespIfExists(userId, requestId);
            if (resp != null) {
                return resp;
            }
            throw BizException.of(ErrorCode.REQUEST_IN_PROGRESS);
        }


        UserWordState prevState = userWordStateMapper.selectForUpdate(userId, wordId);

        String prevStatus = prevState == null ? UserWordStatus.NEW.name() : prevState.getStatus();

        Card nextCard;
        String reviewLogJson = null;
        if (settings.getFsrsEnabled() == null || settings.getFsrsEnabled() == 0) {
            nextCard = fallbackSchedule(prevState, now, rating);
        } else {
            Card card = fsrsEngine.restoreCard(prevState == null ? null : prevState.getFsrsState());
            CardAndReviewLog carl = fsrsEngine.review(settings, card, rating, StudyTime.toInstant(now), reviewDurationMs);
            nextCard = carl.card();
            if (carl.reviewLog() != null) {
                reviewLogJson = carl.reviewLog().toJson();
            }
        }

        String nextStatus = mapCardStateToUserStatus(nextCard.getState());
        LocalDateTime dueAt = StudyTime.fromInstant(nextCard.getDue());


        boolean completed = UserWordStatus.REVIEW.name().equals(nextStatus);


        upsertUserWordState(userId, wordId, prevState, nextCard, nextStatus, dueAt, rating, now);


        item.setGrade(rating);
        item.setReviewedAt(now);
        item.setUpdatedAt(now);
        if (completed) {
            item.setItemStatus(StudyGroupItemStatus.DONE.name());
        }
        itemMapper.updateById(item);


        if (completed) {
            int doneCount = (group.getDoneCount() == null ? 0 : group.getDoneCount()) + 1;
            group.setDoneCount(doneCount);
            if (doneCount >= group.getTotalCount()) {
                group.setStatus(StudyGroupStatus.FINISHED.name());
                group.setFinishedAt(now);
            }
        }
        group.setUpdatedAt(now);
        groupMapper.updateById(group);


        // S1-1：daily stats 的 stat_date 使用“用户时区 + dayStartHour(默认4点)换日”的 businessDate
        Instant nowI = StudyTime.instantFromUtcLdt(now);
        int dayStartHour = StudyTime.normalizeDayStartHour(settings.getDayStartHour());
        LocalDate statDate = StudyTime.businessDate(nowI, userZone, dayStartHour);
        upsertDailyStats(userId, group.getGroupType(), statDate, rating, completed);


        StudyGroupResp groupResp = StudyGroupStatus.IN_PROGRESS.name().equals(group.getStatus())
                ? groupService.buildGroupResp(userId, group)
                : null;

        LocalDateTime dueAtView = StudyTime.toUserLocalFromUtcLdt(dueAt, userZone);
        StudyGradeResp resp = new StudyGradeResp(wordId, rating, prevStatus, nextStatus, dueAtView, groupResp);


        try {
            log.setPrevStatus(prevStatus);
            log.setNextStatus(nextStatus);
            log.setCardJson(nextCard.toJson());
            log.setDueAtUtc(dueAt);
            log.setReviewLogJson(reviewLogJson);
            log.setResponseJson(objectMapper.writeValueAsString(resp));
            log.setUpdatedAt(now);
            reviewLogMapper.updateById(log);
        } catch (Exception e) {

            throw BizException.of(ErrorCode.SYSTEM_ERROR);
        }

        return resp;
    }


    private LocalDateTime nowLocal() {
        // S1-1：内部存储/比较统一使用 UTC。
        return StudyTime.nowUtc();
    }

    private int resolveLearnAheadMinutes(UserSettings settings) {
        Integer v = settings == null ? null : settings.getLearnAheadMinutes();
        if (v == null) return DEFAULT_LEARN_AHEAD_MINUTES;
        if (v < 0) return 0;
        if (v > 60) return 60;
        return v;
    }

    private UserSettings requireSettings(Long userId) {

        return userSettingsService.getOrCreateEntity(userId);
    }
    private String mapCardStateToUserStatus(State state) {
        if (state == null) {
            return UserWordStatus.LEARNING.name();
        }
        return switch (state) {
            case REVIEW -> UserWordStatus.REVIEW.name();
            case RELEARNING -> UserWordStatus.RELEARNING.name();
            case LEARNING -> UserWordStatus.LEARNING.name();
            default -> UserWordStatus.LEARNING.name();
        };
    }


    /**
     * FSRS 关闭（fsrsEnabled=0）时的兜底调度。
     *
     * 关键语义（对齐 Anki/FSRS 队列）：
     * - New/Learning：Again/Hard -> LEARNING
     * - Review/Relearning：Again/Hard -> RELEARNING（否则 Review 批次 selector 只取 RELEARNING，会导致卡片“悬空”）
     */
    private Card fallbackSchedule(UserWordState prevState, LocalDateTime now, int rating) {
        Card card = fsrsEngine.restoreCard(prevState == null ? null : prevState.getFsrsState());

        // 以 user_word_state.status 为准判断是否来自 Review 队列（避免 fsrs_state 为空/漂移时误判）
        String prevStatus = prevState == null ? null : prevState.getStatus();
        boolean fromReviewQueue = UserWordStatus.REVIEW.name().equals(prevStatus)
                || UserWordStatus.RELEARNING.name().equals(prevStatus);

        java.time.Instant reviewAt = StudyTime.toInstant(now);
        java.time.Duration next;
        switch (rating) {
            case 1 -> next = java.time.Duration.ofMinutes(10);
            case 2 -> next = java.time.Duration.ofMinutes(30);
            case 4 -> next = java.time.Duration.ofDays(3);
            case 3 -> next = java.time.Duration.ofDays(1);
            default -> next = java.time.Duration.ofDays(1);
        }
        card.setLastReview(reviewAt);
        card.setDue(reviewAt.plus(next));
        if (rating >= 3) {
            card.setState(State.REVIEW);
            card.setStep(null);
        } else {
            card.setState(fromReviewQueue ? State.RELEARNING : State.LEARNING);
            if (card.getStep() == null) {
                card.setStep(0);
            }
        }
        return card;
    }

    private void upsertUserWordState(
            Long userId,
            Long wordId,
            UserWordState existing,
            Card nextCard,
            String nextStatus,
            LocalDateTime dueAt,
            int rating,
            LocalDateTime now
    ) {
        if (existing == null) {
            UserWordState row = new UserWordState();
            row.setUserId(userId);
            row.setWordId(wordId);
            row.setStatus(nextStatus);
            row.setFsrsState(nextCard.toJson());
            row.setDueAt(dueAt);
            row.setLearnedAt(UserWordStatus.REVIEW.name().equals(nextStatus) ? now : null);
            row.setLastGrade(rating);
            row.setLastReviewedAt(now);
            row.setCreatedAt(now);
            row.setUpdatedAt(now);
            userWordStateMapper.insert(row);
            return;
        }

        existing.setStatus(nextStatus);
        existing.setFsrsState(nextCard.toJson());
        existing.setDueAt(dueAt);
        if (existing.getLearnedAt() == null && UserWordStatus.REVIEW.name().equals(nextStatus)) {
            existing.setLearnedAt(now);
        }
        existing.setLastGrade(rating);
        existing.setLastReviewedAt(now);
        existing.setUpdatedAt(now);
        userWordStateMapper.updateById(existing);
    }

    private void upsertDailyStats(Long userId, String groupType, LocalDate statDate, int rating, boolean completed) {
        boolean isNewGroup = StudyGroupType.NEW.name().equals(groupType);
        boolean isReviewGroup = StudyGroupType.REVIEW.name().equals(groupType);


        int newDoneInc = (completed && isNewGroup) ? 1 : 0;
        int reviewDoneInc = (completed && isReviewGroup) ? 1 : 0;


        int againInc = (rating == 1) ? 1 : 0;
        int hardInc = (rating == 2) ? 1 : 0;
        int goodInc = (rating == 3) ? 1 : 0;
        int easyInc = (rating == 4) ? 1 : 0;

        dailyStatsMapper.upsertDailyStatsIncrement(
                userId,
                statDate,
                newDoneInc,
                reviewDoneInc,
                againInc,
                hardInc,
                goodInc,
                easyInc
        );
    }

    private StudyGradeResp loadIdempotentRespIfExists(Long userId, String requestId) {
        ReviewLog existed = reviewLogMapper.selectOne(new LambdaQueryWrapper<ReviewLog>()
                .eq(ReviewLog::getUserId, userId)
                .eq(ReviewLog::getRequestId, requestId)
                .last("LIMIT 1"));
        if (existed == null) {
            return null;
        }
        if (!StringUtils.hasText(existed.getResponseJson())) {
            throw BizException.of(ErrorCode.REQUEST_IN_PROGRESS);
        }

        // 正常路径：可反序列化则直接回放。
        try {
            return objectMapper.readValue(existed.getResponseJson(), StudyGradeResp.class);
        } catch (Exception ignore) {
            // S3：response_json 结构演进导致反序列化失败时，必须降级/自愈，禁止 SYSTEM_ERROR。
            StudyGradeResp rebuilt = rebuildIdempotentRespFromReviewLog(userId, existed);
            if (rebuilt == null) {
                // 兜底：至少返回核心字段，避免客户端被系统错误卡死。
                return new StudyGradeResp(
                        existed.getWordId(),
                        existed.getRating(),
                        existed.getPrevStatus(),
                        existed.getNextStatus(),
                        null,
                        null
                );
            }
            // 自愈：用“当前版本结构”的 response_json 覆盖写回，避免下次再失败。
            try {
                String fixedJson = objectMapper.writeValueAsString(rebuilt);
                reviewLogMapper.updateResponseJsonAndUpdatedAt(existed.getId(), fixedJson, nowLocal());
            } catch (Exception ignore2) {
                // ignore
            }
            return rebuilt;
        }
    }

    /**
     * S3：当 review_log.response_json 反序列化失败时，基于 review_log 的字段重建 StudyGradeResp。
     * <p>
     * 重建字段：wordId/rating/prevStatus/nextStatus/dueAt(优先 due_at_utc；其次 cardJson 容错解析；最后兜底 user_word_state.due_at)。
     * group：仅在 group 仍 IN_PROGRESS 时尝试构建；否则返回 null（无法保证与历史一致）。
     */
    private StudyGradeResp rebuildIdempotentRespFromReviewLog(Long userId, ReviewLog log) {
        if (log == null) {
            return null;
        }

        UserSettings settings = requireSettings(userId);
        ZoneId userZone = StudyTime.parseUserZoneOrDefault(settings.getTimezoneId());
        // 1) dueAt：优先使用 review_log.due_at_utc（最稳定、与历史一致）。
        LocalDateTime dueAtUtc = log.getDueAtUtc();

        // 2) 其次：从 cardJson 容错提取 due（避免依赖 Card.fromJson 的完整可解析性）。
        if (dueAtUtc == null && StringUtils.hasText(log.getCardJson())) {
            Instant dueI = tryParseDueInstantFromCardJson(log.getCardJson());
            if (dueI != null) {
                dueAtUtc = StudyTime.fromInstant(dueI);
            }
        }

        // 3) 最后兜底：回退到当前 user_word_state.due_at。
        //    注意：这是“无法保证历史一致”的最后兜底路径（卡片可能已被后续评分推进，due_at 已变化）。
        if (dueAtUtc == null) {
            UserWordState state = userWordStateMapper.selectOne(new LambdaQueryWrapper<UserWordState>()
                    .eq(UserWordState::getUserId, userId)
                    .eq(UserWordState::getWordId, log.getWordId())
                    .last("LIMIT 1"));
            if (state != null) {
                dueAtUtc = state.getDueAt();
            }
        }

        LocalDateTime dueAtView = dueAtUtc == null ? null : StudyTime.toUserLocalFromUtcLdt(dueAtUtc, userZone);

        // 3) groupResp：仅当 group 仍进行中时尝试重建。
        StudyGroupResp groupResp = null;
        if (log.getGroupId() != null) {
            try {
                StudyGroup group = groupMapper.selectById(log.getGroupId());
                if (group != null
                        && userId.equals(group.getUserId())
                        && StudyGroupStatus.IN_PROGRESS.name().equals(group.getStatus())) {
                    groupResp = groupService.buildGroupResp(userId, group);
                }
            } catch (Exception ignore) {
                groupResp = null;
            }
        }

        return new StudyGradeResp(
                log.getWordId(),
                log.getRating(),
                log.getPrevStatus(),
                log.getNextStatus(),
                dueAtView,
                groupResp
        );
    }


    /**
     * S3-hardening：从 FSRS Card JSON 中尽最大努力提取 due Instant。
     * <p>优先 Card.fromJson；失败则仅用 Jackson 解析 "due" 字段（ISO-8601 或 epoch）。
     */
    private Instant tryParseDueInstantFromCardJson(String cardJson) {
        if (!StringUtils.hasText(cardJson)) {
            return null;
        }
        // 1) 优先：官方 Card JSON 反序列化（可能因结构演进失败）
        try {
            Card card = Card.fromJson(cardJson);
            if (card != null && card.getDue() != null) {
                return card.getDue();
            }
        } catch (Exception ignore) {
            // ignore
        }

        // 2) 兜底：只解析 due 字段（避免依赖完整 Card 结构）
        try {
            JsonNode root = objectMapper.readTree(cardJson);
            if (root == null) return null;
            JsonNode dueNode = root.get("due");
            if (dueNode == null || dueNode.isNull()) return null;
            if (dueNode.isTextual()) {
                return Instant.parse(dueNode.asText());
            }
            if (dueNode.isNumber()) {
                long v = dueNode.asLong();
                // heuristic: >= 1e12 -> epoch millis, else epoch seconds
                return v >= 1_000_000_000_000L ? Instant.ofEpochMilli(v) : Instant.ofEpochSecond(v);
            }
            return null;
        } catch (Exception ignore) {
            return null;
        }
    }

}
