package com.zkx.fsrsvocab.modules.ws.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Standardized ERROR payload.
 *
 * Note: requestId/ts also exist in WsEnvelope, but we keep them here too
 * so clients can handle ERROR as a standalone payload if needed.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WsErrorPayload {

    private String errorCode;
    private String message;
    private String requestId;
    private Long ts;
}
