package com.zkx.fsrsvocab.modules.study.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.study.dto.StudySummaryResp;
import com.zkx.fsrsvocab.modules.study.service.StudySummaryService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
/**
 * StudyController：study 模块的 HTTP 接口层。
 * <p>
 * 负责参数接收与基础校验，并将请求转交给 Service；鉴权上下文来自 JWT。
 * <p>主要端点（6B 后仅保留资源型读取，禁止轮询）：
 * - GET /summary
 * <p>原则：接口层不直接写业务状态；事务边界在 Service 层。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/controller/StudyController.java`
 */


@RestController
@RequestMapping("/api/study")
@RequiredArgsConstructor
public class StudyController {
    private final StudySummaryService studySummaryService;
    @GetMapping("/summary")
    @Operation(summary = "首页学习汇总（dueCount/newAvailableCount/hasActiveGroup/nextDueAt）")
    public ApiResponse<StudySummaryResp> summary(@AuthenticationPrincipal JwtUserPrincipal principal,
                                                 @RequestParam(name = "wordbookId") Long wordbookId) {
        Long userId = principal.getUserId();
        return ApiResponse.ok(studySummaryService.getSummary(userId, wordbookId));
    }

}
