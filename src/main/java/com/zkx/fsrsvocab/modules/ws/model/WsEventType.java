package com.zkx.fsrsvocab.modules.ws.model;

/**
 * Batch 1: event type registry (skeleton only, no business wiring).
 */
public enum WsEventType {
    STUDY_STATE,
    STUDY_GRADE_RESULT,
    DASHBOARD_STATE,
    HEATMAP_FULL,
    HEATMAP_POINT_PATCH,
    WORD_STATE_PATCH,
    SETTINGS_UPDATED,
    WORDBOOK_SWITCHED,
    /**
     * Session-scoped acknowledgement for a command (sent to /user/queue/reply).
     */
    ACK,
    ERROR
}
