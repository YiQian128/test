package com.zkx.fsrsvocab.config.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
/**
 * CorsConfig：应用配置组件（config）。
 * <p>
 * 用于集中声明 Bean、跨域/安全/文档等基础能力，便于审计与维护。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/config/web/CorsConfig.java`
 */


@Configuration
public class CorsConfig implements WebMvcConfigurer {


    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(false)
                .maxAge(3600);
    }
}
