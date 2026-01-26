package com.zkx.fsrsvocab.config.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.converter.MessageConverter;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.List;

/**
 * Batch 1: WebSocket/STOMP infrastructure only (no business wiring).
 *
 * Conventions:
 * - endpoint: /ws (SockJS enabled)
 * - app prefix: /app
 * - broker: /topic, /queue
 * - user prefix: /user
 */
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    public static final String WS_ENDPOINT = "/ws";

    private final StompAuthChannelInterceptor stompAuthChannelInterceptor;
    private final WsHandshakeInterceptor wsHandshakeInterceptor;
    private final ObjectMapper objectMapper;

    /**
     * Allowed origin patterns for WebSocket handshake.
     * <p>
     * Config key: app.ws.allowed-origin-patterns (comma separated)
     */
    @Value("${app.ws.allowed-origin-patterns:http://localhost:*}")
    private String[] allowedOriginPatterns;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint(WS_ENDPOINT)
                .setAllowedOriginPatterns(allowedOriginPatterns)
                .addInterceptors(wsHandshakeInterceptor)
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.setApplicationDestinationPrefixes("/app");
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(stompAuthChannelInterceptor);
    }

    @Override
    public boolean configureMessageConverters(List<MessageConverter> messageConverters) {
        MappingJackson2MessageConverter jacksonConverter = new MappingJackson2MessageConverter();
        jacksonConverter.setObjectMapper(objectMapper);
        jacksonConverter.setContentTypeResolver(message -> MimeTypeUtils.APPLICATION_JSON);
        messageConverters.add(jacksonConverter);

        // return false to also register default converters (safer for framework internals)
        return false;
    }
}
