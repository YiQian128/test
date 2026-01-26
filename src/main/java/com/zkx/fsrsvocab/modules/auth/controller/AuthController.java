package com.zkx.fsrsvocab.modules.auth.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.auth.dto.*;
import com.zkx.fsrsvocab.modules.auth.service.AuthService;
import com.zkx.fsrsvocab.modules.auth.service.EmailCodeService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
/**
 * AuthController：auth 模块的 HTTP 接口层。
 * <p>
 * 负责参数接收与基础校验，并将请求转交给 Service；鉴权上下文来自 JWT。
 * <p>主要端点：
 * - POST /email/code
 * - POST /register
 * - POST /login
 * - POST /password/reset
 * - GET /me
 * - POST /logout
 * <p>原则：接口层不直接写业务状态；事务边界在 Service 层。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/auth/controller/AuthController.java`
 */


@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final EmailCodeService emailCodeService;
    private final AuthService authService;

    @Operation(summary = "发送邮箱验证码（REGISTER/RESET_PWD/CHANGE_PWD）")
    @PostMapping("/email/code")
    public ApiResponse<String> sendEmailCode(
            @RequestBody @Valid SendEmailCodeReq req,
            HttpServletRequest request
    ) {
        String ip = clientIp(request);
        String ua = request.getHeader("User-Agent");
        emailCodeService.sendCode(req.getEmail(), req.getPurpose(), ip, ua);
        return ApiResponse.ok("SENT");
    }
    /**
     * register：处理 auth 模块的接口请求。
     * <p>可能写入数据库；应在事务内保证一致性。
     */


    @Operation(summary = "注册（返回 JWT + profile）")
    @PostMapping("/register")
    public ApiResponse<AuthTokenResp> register(@RequestBody @Valid RegisterReq req) {
        return ApiResponse.ok(authService.register(req));
    }
    /**
     * login：处理 auth 模块的接口请求。
     */


    @Operation(summary = "登录（返回 JWT + profile）")
    @PostMapping("/login")
    public ApiResponse<AuthTokenResp> login(@RequestBody @Valid LoginReq req) {
        return ApiResponse.ok(authService.login(req));
    }
    /**
     * resetPassword：处理 auth 模块的接口请求。
     * <p>可能写入数据库；应在事务内保证一致性。
     */


    @Operation(summary = "忘记密码/重置密码")
    @PostMapping("/password/reset")
    public ApiResponse<String> resetPassword(@RequestBody @Valid ResetPwdReq req) {
        return ApiResponse.ok(authService.resetPassword(req));
    }
    /**
     * me：处理 auth 模块的接口请求。
     */


    @Operation(summary = "获取当前登录用户信息（JWT）")
    @GetMapping("/me")
    public ApiResponse<UserProfileResp> me(@AuthenticationPrincipal JwtUserPrincipal principal) {
        return ApiResponse.ok(authService.me(principal.getUserId()));
    }
    /**
     * logout：处理 auth 模块的接口请求。
     */


    @Operation(summary = "退出登录（前端删除 token 即可，后端预留）")
    @PostMapping("/logout")
    public ApiResponse<String> logout() {
        return ApiResponse.ok("OK");
    }

    private String clientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
