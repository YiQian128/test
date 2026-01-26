package com.zkx.fsrsvocab.modules.study.service.core;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.auth.mapper.UserSettingsMapper;
import com.zkx.fsrsvocab.modules.study.dto.StudyGradeResp;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroupItem;
import com.zkx.fsrsvocab.modules.study.entity.UserDailyStats;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupStatus;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupType;
import com.zkx.fsrsvocab.modules.study.enums.StudyItemStatus;
import com.zkx.fsrsvocab.modules.study.mapper.ReviewLogMapper;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupItemMapper;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupMapper;
import com.zkx.fsrsvocab.modules.study.mapper.UserDailyStatsMapper;
import com.zkx.fsrsvocab.modules.study.service.selector.StudyNextSelector;
import com.zkx.fsrsvocab.modules.words.entity.UserWordState;
import com.zkx.fsrsvocab.modules.words.enums.UserWordStatus;
import com.zkx.fsrsvocab.modules.words.mapper.UserWordStateMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
/**
 * StudyProgressServiceQueueFlowTest：自动化测试用例。
 * <p>
 * 用于验证关键业务规则或 FSRS 适配层的行为；测试应可重复执行。
 * <p>源码位置：`src/test/java/com/zkx/fsrsvocab/modules/study/service/core/StudyProgressServiceQueueFlowTest.java`
 */


@ExtendWith(MockitoExtension.class)
class StudyProgressServiceQueueFlowTest {

    @Mock private StudyGroupService groupService;
    @Mock private StudyNextSelector nextSelector;

    @Mock private ReviewLogMapper reviewLogMapper;
    @Mock private StudyGroupMapper groupMapper;
    @Mock private StudyGroupItemMapper itemMapper;
    @Mock private UserWordStateMapper userWordStateMapper;
    @Mock private UserSettingsMapper settingsMapper;
    @Mock private UserDailyStatsMapper dailyStatsMapper;

    @InjectMocks private StudyProgressService progressService;

    @Test
    void newGroup_againShouldEnterLearning_notFinishItem_orGroup() {
        Long userId = 1L;
        Long groupId = 20L;
        Long wordId = 100L;
        String requestId = "req-1";
        LocalDateTime nowUtc = LocalDateTime.of(2026, 1, 1, 0, 0);


        StudyGroup group = new StudyGroup();
        group.setId(groupId);
        group.setUserId(userId);
        group.setGroupType(StudyGroupType.NEW.name());
        group.setGroupStatus(StudyGroupStatus.IN_PROGRESS.name());
        group.setTotalCount(10);
        group.setDoneCount(0);
        when(groupService.requireActiveGroup(userId)).thenReturn(group);


        when(nextSelector.selectNextWordIdForGuard(eq(userId), eq(group), any(LocalDateTime.class)))
                .thenReturn(wordId);


        StudyGroupItem item = new StudyGroupItem();
        item.setId(999L);
        item.setGroupId(groupId);
        item.setWordId(wordId);
        item.setItemStatus(StudyItemStatus.PENDING.name());
        item.setOrderNo(1);
        when(itemMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(item);


        UserSettings settings = new UserSettings();
        settings.setUserId(userId);
        settings.setUseFsrs(false);
        settings.setNewSteps("1m 10m");
        settings.setRelearnSteps("10m");
        when(settingsMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(settings);


        when(userWordStateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(userWordStateMapper.insert(any(UserWordState.class))).thenReturn(1);


        when(dailyStatsMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(dailyStatsMapper.insert(any(UserDailyStats.class))).thenReturn(1);


        when(reviewLogMapper.insert(any())).thenReturn(1);
        when(reviewLogMapper.updateById(any())).thenReturn(1);


        StudyGradeResp resp = progressService.submitGrade(userId, requestId, wordId, 1, 0);
        assertNotNull(resp);


        assertEquals(StudyItemStatus.PENDING.name(), item.getItemStatus());
        assertEquals(0, group.getDoneCount());
        assertEquals(StudyGroupStatus.IN_PROGRESS.name(), group.getGroupStatus());


        ArgumentCaptor<UserWordState> stateCaptor = ArgumentCaptor.forClass(UserWordState.class);
        verify(userWordStateMapper).insert(stateCaptor.capture());
        UserWordState inserted = stateCaptor.getValue();
        assertEquals(userId, inserted.getUserId());
        assertEquals(wordId, inserted.getWordId());
        assertEquals(UserWordStatus.LEARNING.name(), inserted.getStatus());
        assertNotNull(inserted.getDueAt());


        verify(groupMapper, never()).updateById(argThat(g -> StudyGroupStatus.FINISHED.name().equals(g.getGroupStatus())));
    }
}
