package com.zkx.fsrsvocab.modules.study.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.study.dto.HeatmapPointResp;
import com.zkx.fsrsvocab.modules.study.dto.TodayStatsResp;
import com.zkx.fsrsvocab.modules.study.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
/**
 * StatsController：study 模块的 HTTP 接口层。
 * <p>
 * 负责参数接收与基础校验，并将请求转交给 Service；鉴权上下文来自 JWT。
 * <p>主要端点：
 * - GET /today
 * - GET /heatmap
 * <p>原则：接口层不直接写业务状态；事务边界在 Service 层。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/controller/StatsController.java`
 */


@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;
    /**
     * today：处理 study 模块的接口请求。
     */


    @GetMapping("/today")
    public ApiResponse<TodayStatsResp> today(@AuthenticationPrincipal JwtUserPrincipal principal) {
        Long userId = principal.getUserId();
        return ApiResponse.ok(statsService.getTodayStats(userId));
    }

    @GetMapping("/heatmap")
    public ApiResponse<List<HeatmapPointResp>> heatmap(@AuthenticationPrincipal JwtUserPrincipal principal,
                                                       @RequestParam(defaultValue = "365") int days) {
        Long userId = principal.getUserId();
        return ApiResponse.ok(statsService.getHeatmap(userId, days));
    }
}
