package com.zkx.fsrsvocab.modules.settings.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.settings.dto.UpdateUserSettingsReq;
import com.zkx.fsrsvocab.modules.settings.dto.UserSettingsResp;
import com.zkx.fsrsvocab.modules.settings.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.ws.service.WsBroadcaster;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
/**
 * UserSettingsController：settings 模块的 HTTP 接口层。
 * <p>
 * 负责参数接收与基础校验，并将请求转交给 Service；鉴权上下文来自 JWT。
 * <p>原则：接口层不直接写业务状态；事务边界在 Service 层。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/settings/controller/UserSettingsController.java`
 */


@RestController
@RequestMapping("/api/user/settings")
@RequiredArgsConstructor
public class UserSettingsController {

    private final UserSettingsService userSettingsService;
    private final WsBroadcaster wsBroadcaster;
    /**
     * get：处理 settings 模块的接口请求。
     * <p>读取数据，不应产生业务副作用。
     */


    @Operation(summary = "获取当前用户设置（JWT）")
    @GetMapping
    public ApiResponse<UserSettingsResp> get(@AuthenticationPrincipal JwtUserPrincipal principal) {
        return ApiResponse.ok(userSettingsService.get(principal.getUserId()));
    }

    @Operation(summary = "更新当前用户设置（JWT，支持部分更新）")
    @PutMapping
    public ApiResponse<UserSettingsResp> update(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestBody @Valid UpdateUserSettingsReq req
    ) {
        UserSettingsResp resp = userSettingsService.update(principal.getUserId(), req);
        // Broadcast must happen after transaction commit.
        wsBroadcaster.broadcastSettingsUpdatedAfterCommit(principal.getUserId(), null, resp);
        return ApiResponse.ok(resp);
    }
}
