package com.zkx.fsrsvocab.modules.study.service.impl;

import com.zkx.fsrsvocab.modules.study.dto.StudyGradeResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGroupResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyNextResp;
import com.zkx.fsrsvocab.modules.study.service.StudyService;
import com.zkx.fsrsvocab.modules.study.service.core.StudyGroupService;
import com.zkx.fsrsvocab.modules.study.service.core.StudyProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
/**
 * StudyServiceImpl：study 模块的业务服务。
 * <p>
 * 负责封装业务规则、事务一致性、与 Mapper 交互，以及跨模块约束（如学习批次锁）。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/service/impl/StudyServiceImpl.java`
 */


@Service
@RequiredArgsConstructor
public class StudyServiceImpl implements StudyService {

    private final StudyGroupService groupService;
    private final StudyProgressService progressService;
    /**
     * getCurrentGroup：执行业务操作（study）。
     */


    @Override
    public StudyGroupResp getCurrentGroup(Long userId) {
        return groupService.getCurrentGroup(userId);
    }
    /**
     * startNewGroup：执行业务操作（study）。
     * <p>可能写入数据库；应在事务内保证一致性。
     */


    @Override
    public StudyGroupResp startNewGroup(Long userId) {
        return groupService.startNewGroup(userId);
    }
    /**
     * startReviewGroup：执行业务操作（study）。
     * <p>可能写入数据库；应在事务内保证一致性。
     */


    @Override
    public StudyGroupResp startReviewGroup(Long userId) {
        return groupService.startReviewGroup(userId);
    }
    /**
     * submitGrade：执行业务操作（study）。
     * <p>可能写入数据库；应在事务内保证一致性。
     */


    @Override
    public StudyGradeResp submitGrade(Long userId, String requestId, Long wordId, int rating, Integer reviewDurationMs) {
        return progressService.submitGrade(userId, requestId, wordId, rating, reviewDurationMs);
    }
    /**
     * getNext：执行业务操作（study）。
     */


    @Override
    public StudyNextResp getNext(Long userId, Long groupId) {
        return groupService.getNext(userId, groupId);
    }
}
