package com.zkx.fsrsvocab.modules.study.service.core;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.mapper.UserSettingsMapper;
import com.zkx.fsrsvocab.modules.study.entity.ReviewLog;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupType;
import com.zkx.fsrsvocab.modules.study.fsrs.FsrsEngine;
import com.zkx.fsrsvocab.modules.study.mapper.ReviewLogMapper;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupItemMapper;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupMapper;
import com.zkx.fsrsvocab.modules.study.mapper.UserDailyStatsMapper;
import com.zkx.fsrsvocab.modules.study.service.selector.StudyNextSelector;
import com.zkx.fsrsvocab.modules.words.mapper.UserWordStateMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;


import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
/**
 * StudyProgressServiceGuardTest：自动化测试用例。
 * <p>
 * 用于验证关键业务规则或 FSRS 适配层的行为；测试应可重复执行。
 * <p>源码位置：`src/test/java/com/zkx/fsrsvocab/modules/study/service/core/StudyProgressServiceGuardTest.java`
 */


@ExtendWith(MockitoExtension.class)
class StudyProgressServiceGuardTest {

    @Mock private StudyGroupMapper studyGroupMapper;
    @Mock private StudyGroupItemMapper studyGroupItemMapper;
    @Mock private UserWordStateMapper userWordStateMapper;
    @Mock private UserDailyStatsMapper userDailyStatsMapper;
    @Mock private ReviewLogMapper reviewLogMapper;
    @Mock private UserSettingsMapper userSettingsMapper;
    @Mock private FsrsEngine fsrsEngine;
    @Mock private StudyNextSelector nextSelector;
    @Mock private StudyGroupService groupService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private StudyProgressService service;

    @BeforeEach
    void setUp() {
        service = new StudyProgressService(
                studyGroupMapper,
                studyGroupItemMapper,
                userWordStateMapper,
                userDailyStatsMapper,
                reviewLogMapper,
                userSettingsMapper,
                fsrsEngine,
                nextSelector,
                groupService,
                objectMapper
        );
    }

    @Test
    void shouldRejectWhenNoNextItemDueYet() {
        Long userId = 1L;
        String requestId = "rid-003";

        when(reviewLogMapper.selectOne(any())).thenReturn(null);

        StudyGroup group = new StudyGroup();
        group.setId(10L);
        group.setUserId(userId);
        group.setGroupType(StudyGroupType.REVIEW.name());

        when(groupService.requireActiveGroup(eq(userId))).thenReturn(group);

        when(nextSelector.selectNextWordIdForGuard(eq(userId), eq(group), any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> service.submitGrade(userId, requestId, 100L, 3, 0));
        assertEquals(ErrorCode.NOT_DUE_YET, ex.getErrorCode());

        verify(groupService, times(1)).requireActiveGroup(userId);
        verify(nextSelector, times(1)).selectNextWordIdForGuard(eq(userId), eq(group), any());
        verify(groupService, never()).requirePendingItem(anyLong(), anyLong());
    }

    @Test
    void shouldRejectWhenSubmittedWordIsNotCurrentNextItem() {
        Long userId = 1L;
        String requestId = "rid-004";

        when(reviewLogMapper.selectOne(any())).thenReturn(null);

        StudyGroup group = new StudyGroup();
        group.setId(11L);
        group.setUserId(userId);
        group.setGroupType(StudyGroupType.NEW.name());

        when(groupService.requireActiveGroup(eq(userId))).thenReturn(group);

        when(nextSelector.selectNextWordIdForGuard(eq(userId), eq(group), any())).thenReturn(200L);

        BizException ex = assertThrows(BizException.class,
                () -> service.submitGrade(userId, requestId, 999L, 3, 0));
        assertEquals(ErrorCode.GROUP_MISMATCH, ex.getErrorCode());

        verify(groupService, never()).requirePendingItem(anyLong(), anyLong());
    }
}
