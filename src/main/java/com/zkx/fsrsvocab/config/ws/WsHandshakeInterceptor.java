package com.zkx.fsrsvocab.config.ws;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * Batch 1: capture token from HTTP handshake query as a fallback.
 *
 * Primary auth path is STOMP CONNECT header: Authorization: Bearer <token>.
 * Fallback path: /ws?token=<token> (useful for clients that cannot set CONNECT headers).
 */
@Slf4j
@Component
public class WsHandshakeInterceptor implements HandshakeInterceptor {

    public static final String ATTR_TOKEN = "ws_token";

    /**
     * Whether to allow extracting token from URL query (e.g. /ws?token=...).
     * Default: false (must be explicitly enabled).
     */
    @Value("${app.ws.allow-query-token:false}")
    private boolean allowQueryToken;

    @Override
    public boolean beforeHandshake(
            @NonNull ServerHttpRequest request,
            @NonNull ServerHttpResponse response,
            @NonNull WebSocketHandler wsHandler,
            @NonNull Map<String, Object> attributes
    ) {
        if (allowQueryToken && request instanceof ServletServerHttpRequest servletReq) {
            HttpServletRequest raw = servletReq.getServletRequest();
            String token = raw.getParameter("token");
            if (StringUtils.hasText(token)) {
                attributes.put(ATTR_TOKEN, token);
            }
        }
        return true;
    }

    @Override
    public void afterHandshake(
            @NonNull ServerHttpRequest request,
            @NonNull ServerHttpResponse response,
            @NonNull WebSocketHandler wsHandler,
            Exception exception
    ) {
        // no-op
    }
}
