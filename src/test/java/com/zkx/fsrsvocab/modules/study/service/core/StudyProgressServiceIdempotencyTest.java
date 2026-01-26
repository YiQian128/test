package com.zkx.fsrsvocab.modules.study.service.core;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.mapper.UserSettingsMapper;
import com.zkx.fsrsvocab.modules.study.dto.StudyGradeResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGroupResp;
import com.zkx.fsrsvocab.modules.study.entity.ReviewLog;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
/**
 * StudyProgressServiceIdempotencyTest：自动化测试用例。
 * <p>
 * 用于验证关键业务规则或 FSRS 适配层的行为；测试应可重复执行。
 * <p>源码位置：`src/test/java/com/zkx/fsrsvocab/modules/study/service/core/StudyProgressServiceIdempotencyTest.java`
 */


@ExtendWith(MockitoExtension.class)
class StudyProgressServiceIdempotencyTest {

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
    void shouldReplayExactResponseWhenRequestIdAlreadyProcessed() throws Exception {
        Long userId = 1L;
        String requestId = "rid-001";

        StudyGradeResp expected = new StudyGradeResp();
        expected.setSuccess(true);
        expected.setMessage("ok");
        expected.setReviewedAt("2026-01-19T00:00:00Z");
        expected.setDueAt("2026-01-19T00:10:00Z");
        expected.setPrevStatus("NEW");
        expected.setNextStatus("LEARNING");
        StudyGroupResp groupResp = new StudyGroupResp();
        groupResp.setGroupId(10L);
        expected.setGroupResp(groupResp);

        ReviewLog existing = new ReviewLog();
        existing.setUserId(userId);
        existing.setRequestId(requestId);
        existing.setResponseJson(objectMapper.writeValueAsString(expected));

        when(reviewLogMapper.selectOne(any())).thenReturn(existing);

        StudyGradeResp actual = service.submitGrade(userId, requestId, 100L, 3, 0);

        assertNotNull(actual);
        assertEquals(expected.getDueAt(), actual.getDueAt());
        assertEquals(expected.getNextStatus(), actual.getNextStatus());
        assertNotNull(actual.getGroupResp());
        assertEquals(10L, actual.getGroupResp().getGroupId());


        verifyNoInteractions(groupService);
        verifyNoInteractions(nextSelector);
        verifyNoInteractions(studyGroupItemMapper);
        verifyNoInteractions(studyGroupMapper);
        verifyNoInteractions(userWordStateMapper);
        verifyNoInteractions(userDailyStatsMapper);
    }

    @Test
    void shouldReturnInProgressWhenSameRequestIdIsProcessing() {
        Long userId = 1L;
        String requestId = "rid-002";

        ReviewLog existing = new ReviewLog();
        existing.setUserId(userId);
        existing.setRequestId(requestId);
        existing.setResponseJson(null);
        existing.setPrevStatus(null);
        existing.setNextStatus(null);
        existing.setFsrsReviewLogJson(null);

        when(reviewLogMapper.selectOne(any())).thenReturn(existing);

        BizException ex = assertThrows(BizException.class,
                () -> service.submitGrade(userId, requestId, 101L, 3, 0));
        assertEquals(ErrorCode.REQUEST_IN_PROGRESS, ex.getErrorCode());

        verifyNoInteractions(groupService);
        verifyNoInteractions(nextSelector);
    }
}
