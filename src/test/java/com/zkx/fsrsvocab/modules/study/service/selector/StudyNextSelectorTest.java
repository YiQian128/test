package com.zkx.fsrsvocab.modules.study.service.selector;

import com.zkx.fsrsvocab.modules.study.dto.StudyNextResp;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupStatus;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupType;
import com.zkx.fsrsvocab.modules.study.mapper.StudyQueryMapper;
import com.zkx.fsrsvocab.modules.study.mapper.row.StudyGroupItemWordRow;
import com.zkx.fsrsvocab.modules.words.enums.UserWordStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
/**
 * StudyNextSelectorTest：自动化测试用例。
 * <p>
 * 用于验证关键业务规则或 FSRS 适配层的行为；测试应可重复执行。
 * <p>源码位置：`src/test/java/com/zkx/fsrsvocab/modules/study/service/selector/StudyNextSelectorTest.java`
 */


@ExtendWith(MockitoExtension.class)
class StudyNextSelectorTest {

    @Mock
    private StudyQueryMapper mapper;

    @InjectMocks
    private StudyNextSelector selector;

    private final Long userId = 1L;
    private final LocalDateTime nowUtc = LocalDateTime.of(2026, 1, 1, 0, 0);

    private StudyGroup newGroup;
    private StudyGroup reviewGroup;

    @BeforeEach
    void setUp() {
        newGroup = buildGroup(10L, StudyGroupType.NEW);
        reviewGroup = buildGroup(20L, StudyGroupType.REVIEW);
    }

    @Test
    void newGroup_learningQueueShouldWin() {
        StudyGroupItemWordRow learning = row(101L, 1);
        when(mapper.selectNextDuePendingItemInGroupByStatus(eq(newGroup.getId()), eq(userId),
                eq(UserWordStatus.LEARNING.name()), any(LocalDateTime.class)))
                .thenReturn(learning);

        StudyNextResp resp = selector.selectNext(userId, newGroup, nowUtc);
        assertNotNull(resp.getNextItem());
        assertEquals(101L, resp.getNextItem().getWordId());
        assertNull(resp.getNextDueAt());
    }

    @Test
    void newGroup_newQueueWhenNoLearningDue() {
        when(mapper.selectNextDuePendingItemInGroupByStatus(eq(newGroup.getId()), eq(userId),
                eq(UserWordStatus.LEARNING.name()), any(LocalDateTime.class)))
                .thenReturn(null);

        StudyGroupItemWordRow never = row(102L, 2);
        when(mapper.selectNextUnreviewedPendingItemWithWord(eq(newGroup.getId())))
                .thenReturn(never);

        StudyNextResp resp = selector.selectNext(userId, newGroup, nowUtc);
        assertNotNull(resp.getNextItem());
        assertEquals(102L, resp.getNextItem().getWordId());
        assertNull(resp.getNextDueAt());
    }

    @Test
    void newGroup_waitingWhenNoLearningDueAndNoNew() {
        when(mapper.selectNextDuePendingItemInGroupByStatus(eq(newGroup.getId()), eq(userId),
                eq(UserWordStatus.LEARNING.name()), any(LocalDateTime.class)))
                .thenReturn(null);
        when(mapper.selectNextUnreviewedPendingItemWithWord(eq(newGroup.getId())))
                .thenReturn(null);

        LocalDateTime due = nowUtc.plusMinutes(5);
        when(mapper.selectMinFutureDueInGroupByStatus(eq(newGroup.getId()), eq(userId),
                eq(UserWordStatus.LEARNING.name()), any(LocalDateTime.class)))
                .thenReturn(due);

        StudyNextResp resp = selector.selectNext(userId, newGroup, nowUtc);
        assertNull(resp.getNextItem());
        assertEquals(due, resp.getNextDueAt());
    }

    @Test
    void reviewGroup_relearnQueueShouldWin() {
        StudyGroupItemWordRow relearn = row(201L, 1);
        when(mapper.selectNextDuePendingItemInGroupByStatus(eq(reviewGroup.getId()), eq(userId),
                eq(UserWordStatus.RELEARNING.name()), any(LocalDateTime.class)))
                .thenReturn(relearn);

        StudyNextResp resp = selector.selectNext(userId, reviewGroup, nowUtc);
        assertNotNull(resp.getNextItem());
        assertEquals(201L, resp.getNextItem().getWordId());
        assertNull(resp.getNextDueAt());
    }

    @Test
    void reviewGroup_dueQueueWhenNoRelearnDue() {
        when(mapper.selectNextDuePendingItemInGroupByStatus(eq(reviewGroup.getId()), eq(userId),
                eq(UserWordStatus.RELEARNING.name()), any(LocalDateTime.class)))
                .thenReturn(null);

        StudyGroupItemWordRow unreviewed = row(202L, 3);
        when(mapper.selectNextUnreviewedPendingItemWithWord(eq(reviewGroup.getId())))
                .thenReturn(unreviewed);

        StudyNextResp resp = selector.selectNext(userId, reviewGroup, nowUtc);
        assertNotNull(resp.getNextItem());
        assertEquals(202L, resp.getNextItem().getWordId());
        assertNull(resp.getNextDueAt());
    }

    @Test
    void reviewGroup_waitingWhenNoRelearnDueAndNoDueQueue() {
        when(mapper.selectNextDuePendingItemInGroupByStatus(eq(reviewGroup.getId()), eq(userId),
                eq(UserWordStatus.RELEARNING.name()), any(LocalDateTime.class)))
                .thenReturn(null);
        when(mapper.selectNextUnreviewedPendingItemWithWord(eq(reviewGroup.getId())))
                .thenReturn(null);

        LocalDateTime due = nowUtc.plusMinutes(10);
        when(mapper.selectMinFutureDueInGroupByStatus(eq(reviewGroup.getId()), eq(userId),
                eq(UserWordStatus.RELEARNING.name()), any(LocalDateTime.class)))
                .thenReturn(due);

        StudyNextResp resp = selector.selectNext(userId, reviewGroup, nowUtc);
        assertNull(resp.getNextItem());
        assertEquals(due, resp.getNextDueAt());
    }

    private StudyGroup buildGroup(Long id, StudyGroupType type) {
        StudyGroup g = new StudyGroup();
        g.setId(id);
        g.setUserId(userId);
        g.setGroupType(type.name());
        g.setGroupStatus(StudyGroupStatus.IN_PROGRESS.name());
        g.setTotalCount(10);
        g.setDoneCount(0);
        g.setCreatedAt(nowUtc);
        g.setUpdatedAt(nowUtc);
        return g;
    }

    private StudyGroupItemWordRow row(Long wordId, int orderNo) {
        StudyGroupItemWordRow r = new StudyGroupItemWordRow();
        r.setGroupId(999L);
        r.setWordId(wordId);
        r.setOrderNo(orderNo);
        r.setWord("word" + wordId);
        r.setPhoneticUk("uk" + wordId);
        r.setPhoneticUs("us" + wordId);
        r.setCoreMeaning("meaning" + wordId);
        return r;
    }
}
