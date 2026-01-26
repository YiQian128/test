package com.zkx.fsrsvocab.modules.system.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
/**
 * HealthController：system 模块的 HTTP 接口层。
 * <p>
 * 负责参数接收与基础校验，并将请求转交给 Service；鉴权上下文来自 JWT。
 * <p>原则：接口层不直接写业务状态；事务边界在 Service 层。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/system/controller/HealthController.java`
 */


@RestController
@RequestMapping("/api/health")
public class HealthController {
    /**
     * health：处理 system 模块的接口请求。
     */


    @GetMapping
    public ApiResponse<String> health() {
        return ApiResponse.ok("OK");
    }
}
