package com.zkx.fsrsvocab.config.ws;

import com.zkx.fsrsvocab.config.security.jwt.JwtTokenProvider;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.security.Principal;
import java.util.Map;
import java.util.Optional;

/**
 * Batch 1: STOMP CONNECT authentication.
 *
 * Supported token sources (in priority order):
 * 1) STOMP CONNECT native header: Authorization: Bearer <token>
 * 2) STOMP CONNECT native header: token: <token>
 * 3) HTTP handshake query: /ws?token=<token> (captured by WsHandshakeInterceptor)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    private final JwtTokenProvider jwtTokenProvider;

    @Override
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);

        StompCommand command = accessor.getCommand();
        if (command == null) {
            return message;
        }

        if (command == StompCommand.CONNECT) {
            String token = resolveToken(accessor);
            if (!StringUtils.hasText(token)) {
                throw new IllegalArgumentException("WS_UNAUTHORIZED: missing token");
            }

            Optional<JwtUserPrincipal> jwtPrincipalOpt = jwtTokenProvider.parse(token);
            if (jwtPrincipalOpt.isEmpty()) {
                throw new IllegalArgumentException("WS_UNAUTHORIZED: invalid token");
            }

            JwtUserPrincipal jwtPrincipal = jwtPrincipalOpt.get();
            Principal wsPrincipal = new WsUserPrincipal(jwtPrincipal.getUserId(), jwtPrincipal.getEmail(), jwtPrincipal.getNickname());
            accessor.setUser(wsPrincipal);

            return MessageBuilder.createMessage(message.getPayload(), accessor.getMessageHeaders());
        }

        // For all other STOMP frames, require an authenticated user.
        if (accessor.getUser() == null) {
            throw new IllegalArgumentException("WS_UNAUTHORIZED: unauthenticated session");
        }

        return message;
    }

    private String resolveToken(StompHeaderAccessor accessor) {
        // 1) Authorization: Bearer <token>
        String auth = accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(auth) && auth.startsWith("Bearer ")) {
            return auth.substring(7);
        }

        // 2) token: <token>
        String token = accessor.getFirstNativeHeader("token");
        if (StringUtils.hasText(token)) {
            return token;
        }

        // 3) from HTTP handshake query (saved in session attributes)
        Map<String, Object> attrs = accessor.getSessionAttributes();
        if (attrs != null) {
            Object q = attrs.get(WsHandshakeInterceptor.ATTR_TOKEN);
            if (q instanceof String s && StringUtils.hasText(s)) {
                return s;
            }
        }
        return null;
    }
}
