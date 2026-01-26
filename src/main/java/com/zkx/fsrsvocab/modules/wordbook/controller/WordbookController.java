package com.zkx.fsrsvocab.modules.wordbook.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.wordbook.dto.WordbookItemResp;
import com.zkx.fsrsvocab.modules.wordbook.service.WordbookService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
/**
 * WordbookController：wordbook 模块的 HTTP 接口层。
 * <p>
 * 负责参数接收与基础校验，并将请求转交给 Service；鉴权上下文来自 JWT。
 * <p>主要端点（Batch 6C 终态）：
 * - GET /api/wordbook/list
 * <p>原则：接口层不直接写业务状态；事务边界在 Service 层。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/wordbook/controller/WordbookController.java`
 */


@RestController
@RequestMapping("/api/wordbook")
@RequiredArgsConstructor
public class WordbookController {
    private final WordbookService wordbookService;
    /**
     * list：处理 wordbook 模块的接口请求。
     * <p>读取数据，不应产生业务副作用。
     */


    @Operation(summary = "获取词书列表（游客可用；登录会标记 current）")
    @GetMapping("/list")
    public ApiResponse<List<WordbookItemResp>> list(@AuthenticationPrincipal JwtUserPrincipal principal) {
        Long userId = principal != null ? principal.getUserId() : null;
        return ApiResponse.ok(wordbookService.listWordbooks(userId));
    }
}
