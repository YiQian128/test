package com.zkx.fsrsvocab.modules.wordbook.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.ws.service.WsBroadcaster;
import com.zkx.fsrsvocab.modules.wordbook.dto.SwitchWordbookResp;
import com.zkx.fsrsvocab.modules.wordbook.service.WordbookService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Final REST route for switching wordbook (Batch 6A).
 *
 * <p>Hard constraint (conversation): ONLY one switch route exists:
 * <ul>
 *   <li>POST /api/wordbook/switch</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/wordbook")
@RequiredArgsConstructor
public class WordbookSwitchController {

    private final WordbookService wordbookService;
    private final WsBroadcaster wsBroadcaster;

    @Operation(summary = "切换当前词书（终态路由，仅此一条）")
    @PostMapping("/switch")
    public ApiResponse<SwitchWordbookResp> switchWordbook(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestBody @Valid WordbookSwitchReq req
    ) {
        // 强约束：此接口必须在认证上下文下调用；不允许 principal 为空后继续执行业务（避免静态 NPE 风险）。
        if (principal == null) {
            throw BizException.of(ErrorCode.AUTH_UNAUTHORIZED);
        }
        Long userId = principal.getUserId();
        SwitchWordbookResp resp = wordbookService.switchWordbook(userId, req.getWordbookId());

        // Broadcast must happen after transaction commit.
        wsBroadcaster.broadcastWordbookSwitchedBundleAfterCommit(userId, null, req.getWordbookId());
        return ApiResponse.ok(resp);
    }

    @Data
    public static class WordbookSwitchReq {
        @NotNull
        private Long wordbookId;
    }
}
