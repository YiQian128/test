package com.zkx.fsrsvocab.modules.ws.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Unified WebSocket message envelope (Batch 1 skeleton).
 *
 * Spec:
 * {
 *   "type": "STUDY_SYNC",
 *   "requestId": "uuid-or-client-generated",
 *   "ts": 1760000000000,
 *   "payload": {...}
 * }
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WsEnvelope<T> {

    private String type;
    private String requestId;
    private Long ts;
    private T payload;

    public static <T> WsEnvelope<T> event(String eventType, String requestId, long ts, T payload) {
        return WsEnvelope.<T>builder()
                .type(eventType)
                .requestId(requestId)
                .ts(ts)
                .payload(payload)
                .build();
    }
}
