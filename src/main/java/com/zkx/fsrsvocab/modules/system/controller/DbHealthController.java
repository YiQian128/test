package com.zkx.fsrsvocab.modules.system.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
/**
 * DbHealthController：system 模块的 HTTP 接口层。
 * <p>
 * 负责参数接收与基础校验，并将请求转交给 Service；鉴权上下文来自 JWT。
 * <p>主要端点：
 * - GET /db
 * <p>原则：接口层不直接写业务状态；事务边界在 Service 层。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/system/controller/DbHealthController.java`
 */


@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
public class DbHealthController {

    private final JdbcTemplate jdbcTemplate;
    /**
     * db：处理 system 模块的接口请求。
     */


    @GetMapping("/db")
    public ApiResponse<String> db() {
        Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        return ApiResponse.ok(one != null && one == 1 ? "OK" : "BAD");
    }
}
