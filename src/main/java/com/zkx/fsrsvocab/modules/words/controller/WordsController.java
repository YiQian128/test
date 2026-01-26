package com.zkx.fsrsvocab.modules.words.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.words.dto.WordDetailResp;
import com.zkx.fsrsvocab.modules.words.dto.WordListResp;
import com.zkx.fsrsvocab.modules.words.service.WordsService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
/**
 * WordsController：words 模块的 HTTP 接口层。
 * <p>
 * 负责参数接收与基础校验，并将请求转交给 Service；鉴权上下文来自 JWT。
 * <p>主要端点：
 * - GET /list
 * - GET /{wordId}
 * <p>原则：接口层不直接写业务状态；事务边界在 Service 层。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/words/controller/WordsController.java`
 */


@RestController
@RequestMapping("/api/words")
@RequiredArgsConstructor
public class WordsController {

    private final WordsService wordsService;

    @Operation(summary = "词典列表（游客可用；登录会按用户状态返回 NEW/REVIEW 等）")
    @GetMapping("/list")
    public ApiResponse<WordListResp> list(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestParam(required = false) Long wordbookId,
            @RequestParam(required = false) String view,
            @RequestParam(required = false) Integer listNo,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize
    ) {
        Long userId = principal != null ? principal.getUserId() : null;
        return ApiResponse.ok(wordsService.listWords(userId, wordbookId, view, listNo, page, pageSize));
    }
    /**
     * detail：处理 words 模块的接口请求。
     */


    @Operation(summary = "单词详情（游客可用）")
    @GetMapping("/{wordId}")
    public ApiResponse<WordDetailResp> detail(@PathVariable Long wordId) {
        return ApiResponse.ok(wordsService.getWordDetail(wordId));
    }
}
