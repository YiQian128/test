package com.zkx.fsrsvocab.modules.study.service.selector;

import com.zkx.fsrsvocab.modules.study.dto.StudyGroupItemResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyNextResp;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupType;
import com.zkx.fsrsvocab.modules.study.mapper.StudyQueryMapper;
import com.zkx.fsrsvocab.modules.study.mapper.row.StudyGroupItemWordRow;
import com.zkx.fsrsvocab.modules.words.enums.UserWordStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
/**
 * StudyNextSelector：学习批次内“下一题”选择器（M4 核心队列策略）。
 * <p>
 * 选择优先级（从高到低）：
 * <ol>
 *   <li>同批次内 LEARNING/RELEARNING 且 due_at <= now 的条目（必须先完成学习步）。</li>
 *   <li>同批次内尚未评分（reviewed_at IS NULL）的条目（新卡/复习卡的首次出题）。</li>
 *   <li>learn-ahead：due_at 在 (now, now + learnAheadMinutes] 内的条目，按最早到期优先。</li>
 * </ol>
 * <p>
 * 时间口径：now 参数为 UTC LocalDateTime（由 StudyTime.nowUtc 提供）；FSRS 到期时间以 Instant(UTC) 计算；【展示】接口返回前按 user_settings.timezone_id 转换。
 */


@Component
@RequiredArgsConstructor
public class StudyNextSelector {

    private final StudyQueryMapper queryMapper;
    /**
     * selectNext：执行业务操作（study）。
     */


    public StudyNextResp selectNext(Long userId, StudyGroup group, LocalDateTime nowLocal) {

        return selectNext(userId, group, nowLocal, 0);
    }
    /**
     * selectNext：执行业务操作（study）。
     */


    public StudyNextResp selectNext(Long userId, StudyGroup group, LocalDateTime nowLocal, int learnAheadMinutes) {
        if (group == null) {
            return null;
        }

        Long groupId = group.getId();
        String groupType = group.getGroupType();

        if (StudyGroupType.NEW.name().equals(groupType)) {

            StudyGroupItemWordRow row = queryMapper.selectNextDuePendingItemInGroupByStatus(
                    groupId, userId, UserWordStatus.LEARNING.name(), nowLocal
            );
            if (row != null) {
                return buildNextResp(group, row, null);
            }


            row = queryMapper.selectNextUnreviewedPendingItemWithWord(groupId);
            if (row != null) {
                return buildNextResp(group, row, null);
            }


            LocalDateTime nextLearningDueAt = queryMapper.selectMinFutureDueInGroupByStatus(
                    groupId, userId, UserWordStatus.LEARNING.name(), nowLocal
            );
            if (nextLearningDueAt == null) {
                return buildNextResp(group, null, null);
            }

            if (learnAheadMinutes > 0) {
                LocalDateTime cutoffLocal = nowLocal.plusMinutes(learnAheadMinutes);
                if (!nextLearningDueAt.isAfter(cutoffLocal)) {
                    StudyGroupItemWordRow ahead = queryMapper.selectNextFuturePendingItemInGroupByStatusWithinCutoff(
                            groupId, userId, UserWordStatus.LEARNING.name(), nowLocal, cutoffLocal
                    );
                    if (ahead != null) {
                        return buildNextResp(group, ahead, null);
                    }
                }
            }


            return buildNextResp(group, null, nextLearningDueAt);
        }


        StudyGroupItemWordRow row = queryMapper.selectNextDuePendingItemInGroupByStatus(
                groupId, userId, UserWordStatus.RELEARNING.name(), nowLocal
        );
        if (row != null) {
            return buildNextResp(group, row, null);
        }


        row = queryMapper.selectNextUnreviewedPendingItemWithWord(groupId);
        if (row != null) {
            return buildNextResp(group, row, null);
        }


        LocalDateTime nextRelearnDueAt = queryMapper.selectMinFutureDueInGroupByStatus(
                groupId, userId, UserWordStatus.RELEARNING.name(), nowLocal
        );
        if (nextRelearnDueAt == null) {
            return buildNextResp(group, null, null);
        }

        if (learnAheadMinutes > 0) {
            LocalDateTime cutoffLocal = nowLocal.plusMinutes(learnAheadMinutes);
            if (!nextRelearnDueAt.isAfter(cutoffLocal)) {
                StudyGroupItemWordRow ahead = queryMapper.selectNextFuturePendingItemInGroupByStatusWithinCutoff(
                        groupId, userId, UserWordStatus.RELEARNING.name(), nowLocal, cutoffLocal
                );
                if (ahead != null) {
                    return buildNextResp(group, ahead, null);
                }
            }
        }


        return buildNextResp(group, null, nextRelearnDueAt);
    }
    /**
     * selectNextWordIdForGuard：执行业务操作（study）。
     */


    public Long selectNextWordIdForGuard(Long userId, StudyGroup group, LocalDateTime nowLocal) {

        return selectNextWordIdForGuard(userId, group, nowLocal, 0);
    }
    /**
     * selectNextWordIdForGuard：执行业务操作（study）。
     */


    public Long selectNextWordIdForGuard(Long userId, StudyGroup group, LocalDateTime nowLocal, int learnAheadMinutes) {
        if (group == null) {
            return null;
        }

        Long groupId = group.getId();
        String groupType = group.getGroupType();

        if (StudyGroupType.NEW.name().equals(groupType)) {

            Long wid = queryMapper.selectNextDuePendingWordIdInGroupByStatus(
                    groupId, userId, UserWordStatus.LEARNING.name(), nowLocal
            );
            if (wid != null) {
                return wid;
            }


            wid = queryMapper.selectNextUnreviewedPendingWordIdInGroup(groupId);
            if (wid != null) {
                return wid;
            }


            if (learnAheadMinutes > 0) {
                LocalDateTime cutoffLocal = nowLocal.plusMinutes(learnAheadMinutes);
                wid = queryMapper.selectNextFuturePendingWordIdInGroupByStatusWithinCutoff(
                        groupId, userId, UserWordStatus.LEARNING.name(), nowLocal, cutoffLocal
                );
                if (wid != null) {
                    return wid;
                }
            }

            return null;
        }


        Long wid = queryMapper.selectNextDuePendingWordIdInGroupByStatus(
                groupId, userId, UserWordStatus.RELEARNING.name(), nowLocal
        );
        if (wid != null) {
            return wid;
        }

        wid = queryMapper.selectNextUnreviewedPendingWordIdInGroup(groupId);
        if (wid != null) {
            return wid;
        }

        if (learnAheadMinutes > 0) {
            LocalDateTime cutoffLocal = nowLocal.plusMinutes(learnAheadMinutes);
            wid = queryMapper.selectNextFuturePendingWordIdInGroupByStatusWithinCutoff(
                    groupId, userId, UserWordStatus.RELEARNING.name(), nowLocal, cutoffLocal
            );
            if (wid != null) {
                return wid;
            }
        }

        return null;
    }

    private StudyNextResp buildNextResp(StudyGroup group, StudyGroupItemWordRow row, LocalDateTime nextDueAt) {
        return new StudyNextResp(
                group.getId(),
                group.getGroupType(),
                group.getStatus(),
                group.getTotalCount(),
                group.getDoneCount(),
                row == null ? null : toItemResp(row),
                nextDueAt
        );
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
