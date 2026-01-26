package com.zkx.fsrsvocab.config.security;

import com.zkx.fsrsvocab.config.security.jwt.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
/**
 * SecurityConfig：Spring Security 安全配置入口。
 * <p>
 * 核心策略：
 * <ul>
 *   <li>使用 JWT 作为无状态鉴权：JwtAuthenticationFilter 解析 token 并写入 SecurityContext。</li>
 *   <li>统一异常输出为 JSON：JsonAuthenticationEntryPoint / JsonAccessDeniedHandler。</li>
 *   <li>开放匿名接口（如注册/登录/发验证码），其余接口默认需要鉴权。</li>
 * </ul>
 */


@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JsonAuthenticationEntryPoint authenticationEntryPoint;
    private final JsonAccessDeniedHandler accessDeniedHandler;

    /**
     * Swagger/OpenAPI endpoints are only permitted when explicitly enabled (dev profile sets this to true).
     */
    @Value("${app.swagger.enabled:false}")
    private boolean swaggerEnabled;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .authorizeHttpRequests(registry -> {

                    if (swaggerEnabled) {
                        registry.requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll();
                    }

                    // Batch 1: WebSocket handshake endpoints must be reachable at HTTP layer.
                    // Actual authentication is enforced at STOMP CONNECT stage.
                    registry.requestMatchers("/ws/**").permitAll();

                    registry.requestMatchers("/api/health/**").permitAll();

                    registry.requestMatchers(HttpMethod.POST,
                            "/api/auth/email/code",
                            "/api/auth/register",
                            "/api/auth/login",
                            "/api/auth/password/reset"
                    ).permitAll();

                    registry.requestMatchers(HttpMethod.GET,
                            // Batch 6C 终态：Wordbook list 迁移到 /api/wordbook/list（不做兼容）
                            "/api/wordbook/list",
                            "/api/words/list",
                            "/api/words/*"
                    ).permitAll();

                    registry.anyRequest().authenticated();
                })

                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable);


        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }


    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
