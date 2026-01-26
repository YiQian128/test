package com.zkx.fsrsvocab.modules.study.service.core;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.settings.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.study.dto.StudyGroupItemResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGroupResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyNextResp;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroupItem;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupItemStatus;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupStatus;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupType;
import com.zkx.fsrsvocab.modules.study.fsrs.FsrsEngine;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupItemMapper;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupMapper;
import com.zkx.fsrsvocab.modules.study.mapper.StudyQueryMapper;
import com.zkx.fsrsvocab.modules.study.mapper.row.ReviewCandidateRow;
import com.zkx.fsrsvocab.modules.study.mapper.row.StudyGroupItemWordRow;
import com.zkx.fsrsvocab.modules.study.service.selector.StudyNextSelector;
import com.zkx.fsrsvocab.modules.study.util.StudyTime;
import com.zkx.fsrsvocab.modules.wordbook.entity.Wordbook;
import com.zkx.fsrsvocab.modules.wordbook.mapper.WordbookMapper;
import com.zkx.fsrsvocab.modules.words.enums.UserWordStatus;
import com.zkx.fsrsvocab.modules.words.mapper.UserWordStateMapper;
import io.github.openspacedrepetition.Card;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
/**
 * StudyGroupService：学习批次（study_group / study_group_item）的创建与状态维护。
 * <p>
 * 业务语义：
 * <ul>
 *   <li>NEW 批次：从当前词书抽取“user_word_state 行不存在或 status=NEW”的单词；会先确保 user_word_state 行存在（INSERT IGNORE）。</li>
 *   <li>REVIEW 批次：抽取 status=REVIEW 且 due_at<=now 的单词。</li>
 *   <li>同一用户在任意时刻最多一个进行中批次（由 DB 唯一约束与服务层共同保证）。</li>
 * </ul>
 * <p>
 * 时间口径：【存储/比较】UTC（StudyTime.nowUtc，DB DATETIME=UTC 语义）；【展示】接口返回前按 user_settings.timezone_id 转换。
 */


@Service
@RequiredArgsConstructor
public class StudyGroupService {


    private static final int DEFAULT_LEARN_AHEAD_MINUTES = 20;

    private final StudyGroupMapper groupMapper;
    private final StudyGroupItemMapper itemMapper;
    private final StudyQueryMapper queryMapper;
    private final UserSettingsService userSettingsService;
    private final WordbookMapper wordbookMapper;
    private final StudyNextSelector nextSelector;
    private final FsrsEngine fsrsEngine;
    private final UserWordStateMapper userWordStateMapper;
    /**
     * getCurrentGroup：执行业务操作（study）。
     */


    public StudyGroupResp getCurrentGroup(Long userId) {
        StudyGroup active = findActiveGroup(userId);
        if (active == null) {
            return null;
        }
        return buildGroupResp(userId, active);
    }
    /**
     * startNewGroup：执行业务操作（study）。
     * <p>可能写入数据库；应在事务内保证一致性。
     */


    @Transactional
    public StudyGroupResp startNewGroup(Long userId) {
        StudyGroup active = findActiveGroup(userId);
        if (active != null) {
            return buildGroupResp(userId, active);
        }

        UserSettings settings = requireSettings(userId);
        Long wordbookId = requireCurrentWordbookId(settings);
        requireWordbookExists(wordbookId);


        LocalDateTime now = nowLocal();
        if (settings.getAllowSkipReview() == null || settings.getAllowSkipReview() == 0) {
            Long dueReview = queryMapper.countDueReviewWords(userId, wordbookId, UserWordStatus.REVIEW.name(), now);
            if (dueReview != null && dueReview > 0) {
                throw BizException.of(ErrorCode.STUDY_REVIEW_REQUIRED);
            }
        }

        int groupSize = resolveGroupSize(settings);
        List<Long> wordIds = queryMapper.selectNewWordIds(userId, wordbookId, groupSize);
        if (wordIds == null || wordIds.isEmpty()) {
            throw BizException.of(ErrorCode.STUDY_NO_NEW_WORDS);
        }


        userWordStateMapper.insertIgnoreNewStates(userId, wordIds);

        StudyGroup group = new StudyGroup();
        group.setUserId(userId);
        group.setWordbookId(wordbookId);
        group.setGroupType(StudyGroupType.NEW.name());
        group.setStatus(StudyGroupStatus.IN_PROGRESS.name());
        group.setGroupSize(wordIds.size());
        group.setTotalCount(wordIds.size());
        group.setDoneCount(0);
        group.setStartedAt(now);
        group.setCreatedAt(now);
        group.setUpdatedAt(now);
        try {
            groupMapper.insert(group);
        } catch (DuplicateKeyException dup) {

            StudyGroup existed = findActiveGroup(userId);
            if (existed != null) {
                return buildGroupResp(userId, existed);
            }
            throw dup;
        }

        batchInsertGroupItems(userId, group.getId(), wordIds, now);
        return buildGroupResp(userId, groupMapper.selectById(group.getId()));
    }
    /**
     * startReviewGroup：执行业务操作（study）。
     * <p>可能写入数据库；应在事务内保证一致性。
     */


    @Transactional
    public StudyGroupResp startReviewGroup(Long userId) {
        StudyGroup active = findActiveGroup(userId);
        if (active != null) {
            return buildGroupResp(userId, active);
        }

        UserSettings settings = requireSettings(userId);
        Long wordbookId = requireCurrentWordbookId(settings);
        requireWordbookExists(wordbookId);

        LocalDateTime now = nowLocal();
        int groupSize = resolveGroupSize(settings);
        List<Long> dueWordIds;
        if (isFsrsEnabled(settings)) {
            int candidateLimit = resolveReviewCandidateLimit(groupSize);
            List<ReviewCandidateRow> candidates = queryMapper.selectDueReviewCandidates(
                    userId,
                    wordbookId,
                    UserWordStatus.REVIEW.name(),
                    now,
                    candidateLimit
            );

            candidates.sort(
                    Comparator.comparingDouble((ReviewCandidateRow r) -> safeReviewRetrievability(settings, r))
                            .thenComparing(ReviewCandidateRow::getDueAt, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(ReviewCandidateRow::getWordId, Comparator.nullsLast(Comparator.naturalOrder()))
            );

            dueWordIds = candidates.stream()
                    .limit(groupSize)
                    .map(ReviewCandidateRow::getWordId)
                    .collect(Collectors.toList());
        } else {
            dueWordIds = queryMapper.selectDueReviewWordIds(
                    userId,
                    wordbookId,
                    UserWordStatus.REVIEW.name(),
                    now,
                    groupSize
            );
        }
        if (dueWordIds == null || dueWordIds.isEmpty()) {
            throw BizException.of(ErrorCode.STUDY_NO_DUE_REVIEW);
        }

        StudyGroup group = new StudyGroup();
        group.setUserId(userId);
        group.setWordbookId(wordbookId);
        group.setGroupType(StudyGroupType.REVIEW.name());
        group.setStatus(StudyGroupStatus.IN_PROGRESS.name());
        group.setGroupSize(dueWordIds.size());
        group.setTotalCount(dueWordIds.size());
        group.setDoneCount(0);
        group.setStartedAt(now);
        group.setCreatedAt(now);
        group.setUpdatedAt(now);
        try {
            groupMapper.insert(group);
        } catch (DuplicateKeyException dup) {

            StudyGroup existed = findActiveGroup(userId);
            if (existed != null) {
                return buildGroupResp(userId, existed);
            }
            throw dup;
        }

        batchInsertGroupItems(userId, group.getId(), dueWordIds, now);
        return buildGroupResp(userId, groupMapper.selectById(group.getId()));
    }
    /**
     * getNext：执行业务操作（study）。
     */


    public StudyNextResp getNext(Long userId, Long groupId) {
        StudyGroup group = groupMapper.selectById(groupId);
        if (group == null || !userId.equals(group.getUserId())) {
            throw BizException.of(ErrorCode.STUDY_GROUP_NOT_FOUND);
        }
        if (!StudyGroupStatus.IN_PROGRESS.name().equals(group.getStatus())) {
            return new StudyNextResp(
                    group.getId(),
                    group.getGroupType(),
                    group.getStatus(),
                    group.getTotalCount(),
                    group.getDoneCount(),
                    null,
                    null
            );
        }
        UserSettings settings = requireSettings(userId);
        int learnAheadMinutes = resolveLearnAheadMinutes(settings);
        ZoneId userZone = StudyTime.parseUserZoneOrDefault(settings.getTimezoneId());

        StudyNextResp next = nextSelector.selectNext(userId, group, nowLocal(), learnAheadMinutes);
        if (next != null) {
            next.setNextDueAt(StudyTime.toUserLocalFromUtcLdt(next.getNextDueAt(), userZone));
        }
        return next == null
                ? new StudyNextResp(group.getId(), group.getGroupType(), group.getStatus(), group.getTotalCount(), group.getDoneCount(), null, null)
                : next;
    }
    /**
     * findActiveGroup：执行业务操作（study）。
     */


    public StudyGroup findActiveGroup(Long userId) {
        return groupMapper.selectOne(new LambdaQueryWrapper<StudyGroup>()
                .eq(StudyGroup::getUserId, userId)
                .eq(StudyGroup::getStatus, StudyGroupStatus.IN_PROGRESS.name())
                .orderByDesc(StudyGroup::getId)
                .last("LIMIT 1"));
    }
    /**
     * requireActiveGroup：执行业务操作（study）。
     */


    public StudyGroup requireActiveGroup(Long userId) {
        StudyGroup active = findActiveGroup(userId);
        if (active == null) {
            throw BizException.of(ErrorCode.STUDY_NO_ACTIVE_GROUP);
        }
        return active;
    }

    /**
     * requireActiveGroupForUpdate：获取并锁定当前用户的进行中学习批次（FOR UPDATE）。
     * <p>
     * 该锁用于保护 submitGrade 的并发一致性：同一用户同一进行中批次的提交会串行执行，
     * 避免“双击/重试”导致一次作答被推进多次。
     * <p>
     * 注意：必须在事务内调用（@Transactional）。
     */
    public StudyGroup requireActiveGroupForUpdate(Long userId) {
        StudyGroup active = groupMapper.selectOne(new LambdaQueryWrapper<StudyGroup>()
                .eq(StudyGroup::getUserId, userId)
                .eq(StudyGroup::getStatus, StudyGroupStatus.IN_PROGRESS.name())
                .orderByDesc(StudyGroup::getId)
                .last("LIMIT 1 FOR UPDATE"));
        if (active == null) {
            throw BizException.of(ErrorCode.STUDY_NO_ACTIVE_GROUP);
        }
        return active;
    }

    /**
     * requirePendingItem：执行业务操作（study）。
     */


    public StudyGroupItem requirePendingItem(Long groupId, Long wordId) {
        StudyGroupItem item = itemMapper.selectOne(new LambdaQueryWrapper<StudyGroupItem>()
                .eq(StudyGroupItem::getGroupId, groupId)
                .eq(StudyGroupItem::getWordId, wordId)
                .last("LIMIT 1"));
        if (item == null) {
            throw BizException.of(ErrorCode.STUDY_WORD_NOT_IN_GROUP);
        }
        if (StudyGroupItemStatus.DONE.name().equals(item.getItemStatus())) {
            throw BizException.of(ErrorCode.STUDY_ITEM_ALREADY_DONE);
        }
        return item;
    }

    /**
     * requirePendingItemForUpdate：获取并锁定批次内某个单词的条目行（FOR UPDATE）。
     * <p>
     * 用于 submitGrade 场景，避免并发下对同一条目重复更新或读取到不一致状态。
     * 注意：必须在事务内调用（@Transactional）。
     */
    public StudyGroupItem requirePendingItemForUpdate(Long groupId, Long wordId) {
        StudyGroupItem item = itemMapper.selectOne(new LambdaQueryWrapper<StudyGroupItem>()
                .eq(StudyGroupItem::getGroupId, groupId)
                .eq(StudyGroupItem::getWordId, wordId)
                .last("LIMIT 1 FOR UPDATE"));
        if (item == null) {
            throw BizException.of(ErrorCode.STUDY_WORD_NOT_IN_GROUP);
        }
        if (StudyGroupItemStatus.DONE.name().equals(item.getItemStatus())) {
            throw BizException.of(ErrorCode.STUDY_ITEM_ALREADY_DONE);
        }
        return item;
    }

    /**
     * buildGroupResp：执行业务操作（study）。
     */


    public StudyGroupResp buildGroupResp(Long userId, StudyGroup group) {
        List<StudyGroupItemWordRow> rows = queryMapper.selectGroupItemsWithWord(group.getId());
        List<StudyGroupItemResp> items = new ArrayList<>();
        for (StudyGroupItemWordRow r : rows) {
            items.add(toItemResp(r));
        }

        UserSettings settings = requireSettings(userId);
        int learnAheadMinutes = resolveLearnAheadMinutes(settings);
        ZoneId userZone = StudyTime.parseUserZoneOrDefault(settings.getTimezoneId());
        StudyNextResp next = nextSelector.selectNext(userId, group, nowLocal(), learnAheadMinutes);
        return StudyGroupResp.builder()
                .groupId(group.getId())
                .groupType(group.getGroupType())
                .status(group.getStatus())
                .wordbookId(group.getWordbookId())
                .groupSize(group.getGroupSize())
                .totalCount(group.getTotalCount())
                .doneCount(group.getDoneCount())
                .startedAt(StudyTime.toUserLocalFromUtcLdt(group.getStartedAt(), userZone))
                .finishedAt(StudyTime.toUserLocalFromUtcLdt(group.getFinishedAt(), userZone))
                .nextItem(next == null ? null : next.getNextItem())
                .nextDueAt(next == null ? null : StudyTime.toUserLocalFromUtcLdt(next.getNextDueAt(), userZone))
                .items(items)
                .build();
    }


    private LocalDateTime nowLocal() {
        // S1-1：内部存储/比较统一使用 UTC。
        return StudyTime.nowUtc();
    }

    private UserSettings requireSettings(Long userId) {

        return userSettingsService.getOrCreateEntity(userId);
    }
    private Long requireCurrentWordbookId(UserSettings settings) {
        Long wordbookId = settings.getCurrentWordbookId();
        if (wordbookId == null) {
            throw BizException.of(ErrorCode.WORDBOOK_NOT_FOUND);
        }
        return wordbookId;
    }

    private void requireWordbookExists(Long wordbookId) {
        Wordbook wb = wordbookMapper.selectById(wordbookId);
        if (wb == null) {
            throw BizException.of(ErrorCode.WORDBOOK_NOT_FOUND);
        }
    }

    private int resolveGroupSize(UserSettings settings) {
        Integer size = settings.getGroupSize();
        if (size == null || size < 1) {
            return 20;
        }
        return Math.min(size, 200);
    }

    private int resolveLearnAheadMinutes(UserSettings settings) {
        Integer v = settings != null ? settings.getLearnAheadMinutes() : null;
        if (v == null) return DEFAULT_LEARN_AHEAD_MINUTES;
        if (v < 0) return 0;
        if (v > 60) return 60;
        return v;
    }

    private boolean isFsrsEnabled(UserSettings settings) {
        Integer enabled = settings != null ? settings.getFsrsEnabled() : null;
        return enabled != null && enabled == 1;
    }


    private int resolveReviewCandidateLimit(int groupSize) {
        int k = groupSize * 5;
        if (k < groupSize) k = groupSize;

        return Math.min(k, 200);
    }


    private double safeReviewRetrievability(UserSettings settings, ReviewCandidateRow row) {
        String json = row != null ? row.getFsrsState() : null;
        if (json == null || json.trim().isEmpty()) {
            return 0.0d;
        }
        try {

            Card card = Card.fromJson(json);
            return fsrsEngine.retrievability(settings, card);
        } catch (Exception e) {
            return 0.0d;
        }
    }


    private void batchInsertGroupItems(Long userId, Long groupId, List<Long> wordIds, LocalDateTime now) {
        if (wordIds == null || wordIds.isEmpty()) {
            return;
        }
        int order = 1;
        List<StudyGroupItem> items = new ArrayList<>(wordIds.size());
        for (Long wordId : wordIds) {
            StudyGroupItem item = new StudyGroupItem();
            item.setGroupId(groupId);
            item.setUserId(userId);
            item.setWordId(wordId);
            item.setOrderNo(order++);
            item.setItemStatus(StudyGroupItemStatus.PENDING.name());
            item.setCreatedAt(now);
            item.setUpdatedAt(now);
            items.add(item);
        }
        itemMapper.insertBatch(items);
    }

    private StudyGroupItemResp toItemResp(StudyGroupItemWordRow r) {
        return new StudyGroupItemResp(
                r.getWordId(),
                r.getOrderNo(),
                r.getItemStatus(),
                r.getWord(),
                r.getPhoneticUk(),
                r.getPhoneticUs(),
                r.getCoreMeaning()
        );
    }
}
