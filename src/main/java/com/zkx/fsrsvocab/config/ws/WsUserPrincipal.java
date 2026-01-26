package com.zkx.fsrsvocab.config.ws;

import lombok.Getter;
import lombok.ToString;

import java.security.Principal;

/**
 * Batch 1: WebSocket principal bound from JWT at STOMP CONNECT stage.
 *
 * Hard requirement: Principal#getName() must equal the userId string,
 * so that SimpMessagingTemplate.convertAndSendToUser(userId, ...) works.
 */
@Getter
@ToString
public class WsUserPrincipal implements Principal {

    private final Long userId;
    private final String email;
    private final String nickname;

    public WsUserPrincipal(Long userId, String email, String nickname) {
        this.userId = userId;
        this.email = email;
        this.nickname = nickname;
    }

    @Override
    public String getName() {
        return String.valueOf(userId);
    }
}
