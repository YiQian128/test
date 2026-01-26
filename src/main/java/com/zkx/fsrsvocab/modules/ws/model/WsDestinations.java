package com.zkx.fsrsvocab.modules.ws.model;

/**
 * Centralized STOMP destinations used by the backend.
 */
public final class WsDestinations {

    private WsDestinations() {}

    /**
     * Server -> client user queue for generic events in Batch 1.
     * Client subscribes: /user/queue/events
     */
    public static final String USER_QUEUE_EVENTS = "/queue/events";

    /**
     * Server -> client user queue for command replies (session-scoped when possible).
     * Client subscribes: /user/queue/reply
     *
     * Rules (Batch 6A):
     * - ERROR / PARAM_ERROR / NOT_IMPLEMENTED / ACK MUST go to reply (NOT to events).
     * - Broadcast-style domain events continue to go to {@link #USER_QUEUE_EVENTS}.
     */
    public static final String USER_QUEUE_REPLY = "/queue/reply";
}
