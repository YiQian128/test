package com.zkx.fsrsvocab.modules.ws.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.study.dto.HeatmapPointResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGradeReq;
import com.zkx.fsrsvocab.modules.study.dto.StudyGradeResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGroupResp;
import com.zkx.fsrsvocab.modules.study.dto.StudySummaryResp;
import com.zkx.fsrsvocab.modules.study.dto.TodayStatsResp;
import com.zkx.fsrsvocab.modules.study.service.StatsService;
import com.zkx.fsrsvocab.modules.study.service.StudyService;
import com.zkx.fsrsvocab.modules.study.service.StudySummaryService;
import com.zkx.fsrsvocab.modules.settings.dto.UpdateUserSettingsReq;
import com.zkx.fsrsvocab.modules.settings.dto.UserSettingsResp;
import com.zkx.fsrsvocab.modules.settings.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.ws.model.WsCommandType;
import com.zkx.fsrsvocab.modules.ws.model.WsEnvelope;
import com.zkx.fsrsvocab.modules.ws.model.WsErrorPayload;
import com.zkx.fsrsvocab.modules.ws.model.WsEventType;
import com.zkx.fsrsvocab.modules.ws.service.WsBroadcaster;
import com.zkx.fsrsvocab.modules.wordbook.service.WordbookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.security.Principal;

/**
 * Batch 2: Study session WS minimal closed-loop.
 *
 * Destination:
 * - client sends to: /app/command
 * - server broadcasts to (same user, all sessions): /user/queue/events
 *
 * Notes:
 * - Reuse existing StudyService business logic. Do NOT change transaction/idempotency/locks.
 * - All business failures must be mapped to ERROR envelope (do NOT throw to break WS session).
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class WsCommandController {

    private static final int DEFAULT_HEATMAP_DAYS = 365;
    private static final int MIN_HEATMAP_DAYS = 7;
    private static final int MAX_HEATMAP_DAYS = 730;
    private static final String INTERNAL_ERROR_CODE = "INTERNAL_ERROR";
    private static final String INTERNAL_ERROR_MESSAGE = "Internal server error";

    private final WsBroadcaster wsBroadcaster;
    private final StudyService studyService;
    private final StudySummaryService studySummaryService;
    private final StatsService statsService;
    private final UserSettingsService userSettingsService;
    private final WordbookService wordbookService;
    private final ObjectMapper objectMapper;

    @MessageMapping("/command")
    public void handle(@Payload WsEnvelope<Object> cmd, Principal principal, @Header("simpSessionId") String sessionId) {
        long now = System.currentTimeMillis();
        String requestId = (cmd != null) ? cmd.getRequestId() : null;

        Long userId = resolveUserId(principal);
        if (userId == null) {
            // Cannot reply without user destination; nothing to do.
            return;
        }
        String userKey = String.valueOf(userId);

        String type = (cmd != null) ? cmd.getType() : null;
        if (!StringUtils.hasText(type)) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Missing type", requestId, now);
            return;
        }

        WsCommandType commandType;
        try {
            commandType = WsCommandType.valueOf(type);
        } catch (Exception e) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Unknown command type: " + type, requestId, now);
            return;
        }

        try {
            switch (commandType) {
                case STUDY_SYNC -> {
                    StudyGroupResp group = studyService.getCurrentGroup(userId);
                    broadcastStudyState(userKey, requestId, now, group);
                    wsBroadcaster.replyAckNow(userKey, sessionId, commandType, requestId);
                }
                case STUDY_START_NEW -> {
                    StudyGroupResp group = studyService.startNewGroup(userId);
                    wsBroadcaster.broadcastStudyStateAfterCommit(userId, requestId, group);
                    wsBroadcaster.replyAckAfterCommit(userKey, sessionId, commandType, requestId);
                }
                case STUDY_START_REVIEW -> {
                    StudyGroupResp group = studyService.startReviewGroup(userId);
                    wsBroadcaster.broadcastStudyStateAfterCommit(userId, requestId, group);
                    wsBroadcaster.replyAckAfterCommit(userKey, sessionId, commandType, requestId);
                }
                case STUDY_GRADE -> handleStudyGrade(userId, userKey, sessionId, cmd, requestId, now);
                case DASHBOARD_SYNC -> {
                    handleDashboardSync(userId, userKey, cmd, requestId, now);
                    wsBroadcaster.replyAckNow(userKey, sessionId, commandType, requestId);
                }
                case SETTINGS_SYNC -> handleSettingsSync(userId, userKey, sessionId, requestId);
                case SETTINGS_UPDATE -> handleSettingsUpdate(userId, userKey, sessionId, cmd, requestId, now);
                case WORDBOOK_SWITCH -> handleWordbookSwitch(userId, userKey, sessionId, cmd, requestId, now);
                default -> sendErrorToSession(userKey, sessionId, "NOT_IMPLEMENTED", "Command not implemented: " + type, requestId, now);
            }
        } catch (BizException be) {
            ErrorCode ec = be.getErrorCode() != null ? be.getErrorCode() : ErrorCode.SYSTEM_ERROR;
            // Use BizException message (already sanitized by design)
            sendBizErrorToSession(userKey, sessionId, ec, be.getMessage(), requestId, now);
        } catch (Exception e) {
            log.error("WS command failed: type={}, userId={}, requestId={}", type, userKey, requestId, e);
            // Do NOT leak internal exception details
            sendErrorToSession(userKey, sessionId, INTERNAL_ERROR_CODE, INTERNAL_ERROR_MESSAGE, requestId, now);
        }
    }

    private void handleSettingsSync(Long userId, String userKey, String sessionId, String requestId) {
        // Note: settings.get() may INSERT defaults (getOrCreate). Ensure broadcast happens after commit.
        UserSettingsResp settings = userSettingsService.get(userId);
        wsBroadcaster.broadcastSettingsUpdatedAfterCommit(userId, requestId, settings);
        wsBroadcaster.replyAckAfterCommit(userKey, sessionId, WsCommandType.SETTINGS_SYNC, requestId);
    }

    private void handleSettingsUpdate(Long userId, String userKey, String sessionId, WsEnvelope<Object> cmd, String requestId, long now) {
        if (cmd == null || cmd.getPayload() == null) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Missing payload for SETTINGS_UPDATE", requestId, now);
            return;
        }

        UpdateUserSettingsReq req;
        try {
            req = objectMapper.convertValue(cmd.getPayload(), UpdateUserSettingsReq.class);
        } catch (Exception e) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Invalid payload for SETTINGS_UPDATE", requestId, now);
            return;
        }

        UserSettingsResp settings = userSettingsService.update(userId, req);
        wsBroadcaster.broadcastSettingsUpdatedAfterCommit(userId, requestId, settings);
        wsBroadcaster.replyAckAfterCommit(userKey, sessionId, WsCommandType.SETTINGS_UPDATE, requestId);
    }

    private void handleWordbookSwitch(Long userId, String userKey, String sessionId, WsEnvelope<Object> cmd, String requestId, long now) {
        if (cmd == null || cmd.getPayload() == null) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Missing payload for WORDBOOK_SWITCH", requestId, now);
            return;
        }

        WordbookSwitchReq req;
        try {
            req = objectMapper.convertValue(cmd.getPayload(), WordbookSwitchReq.class);
        } catch (Exception e) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Invalid payload for WORDBOOK_SWITCH", requestId, now);
            return;
        }

        if (req.getWordbookId() == null || req.getWordbookId() <= 0) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "wordbookId is required", requestId, now);
            return;
        }

        Long wordbookId = req.getWordbookId();

        // Service layer owns @Transactional.
        // "afterCommit" is enforced by WsBroadcaster to avoid any early push.
        wordbookService.switchWordbook(userId, wordbookId);
        wsBroadcaster.broadcastWordbookSwitchedBundleAfterCommit(userId, requestId, wordbookId);
        wsBroadcaster.replyAckAfterCommit(userKey, sessionId, WsCommandType.WORDBOOK_SWITCH, requestId);
    }

    private void handleDashboardSync(Long userId, String userKey, WsEnvelope<Object> cmd, String requestId, long now) {
        DashboardSyncReq req = null;
        if (cmd != null && cmd.getPayload() != null) {
            try {
                req = objectMapper.convertValue(cmd.getPayload(), DashboardSyncReq.class);
            } catch (Exception ignore) {
                // fall through -> use defaults
            }
        }

        Integer daysRaw = (req != null) ? req.getDays() : null;
        int days = (daysRaw != null) ? daysRaw : DEFAULT_HEATMAP_DAYS;
        if (days < MIN_HEATMAP_DAYS) {
            days = MIN_HEATMAP_DAYS;
        } else if (days > MAX_HEATMAP_DAYS) {
            days = MAX_HEATMAP_DAYS;
        }

        Long wordbookId = (req != null) ? req.getWordbookId() : null;

        // Reuse existing services (no business logic changes)
        StudySummaryResp summary = studySummaryService.getSummary(userId, wordbookId);
        TodayStatsResp today = statsService.getTodayStats(userId);
        List<HeatmapPointResp> points = statsService.getHeatmap(userId, days);

        broadcastDashboardState(userKey, requestId, now, summary, today);
        broadcastHeatmapFull(userKey, requestId, now, days, points);
    }

    private void handleStudyGrade(Long userId, String userKey, String sessionId, WsEnvelope<Object> cmd, String envelopeRequestId, long now) {
        // Parse payload -> StudyGradeReq
        if (cmd == null || cmd.getPayload() == null) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Missing payload for STUDY_GRADE", envelopeRequestId, now);
            return;
        }

        StudyGradeReq req;
        try {
            req = objectMapper.convertValue(cmd.getPayload(), StudyGradeReq.class);
        } catch (Exception e) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Invalid payload for STUDY_GRADE", envelopeRequestId, now);
            return;
        }

        // requestId must exist (idempotency anchor)
        String reqId = req.getRequestId();
        if (!StringUtils.hasText(reqId) && StringUtils.hasText(envelopeRequestId)) {
            reqId = envelopeRequestId;
            req.setRequestId(reqId);
        }
        if (!StringUtils.hasText(reqId)) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.REQUEST_ID_REQUIRED, ErrorCode.REQUEST_ID_REQUIRED.getMessage(), envelopeRequestId, now);
            return;
        }
        if (StringUtils.hasText(envelopeRequestId) && !reqId.equals(envelopeRequestId)) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "requestId mismatch between envelope and payload", envelopeRequestId, now);
            return;
        }

        if (req.getWordId() == null) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "wordId is required", reqId, now);
            return;
        }
        if (req.getGrade() == null) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "grade is required", reqId, now);
            return;
        }

        int rating = req.getGrade();
        if (rating < 1 || rating > 4) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "grade must be in [1..4]", reqId, now);
            return;
        }

        // Reuse existing service (idempotency/locking remain unchanged)
        StudyGradeResp gradeResp = studyService.submitGrade(
                userId,
                reqId,
                req.getWordId(),
                rating,
                req.getReviewDurationMs()
        );

        // Hard rule: ALL write-result broadcasts must happen AFTER COMMIT, and the
        // responsibility of afterCommit scheduling is centralized in WsBroadcaster.
        wsBroadcaster.broadcastStudyGradeBundleAfterCommit(userId, sessionId, reqId, gradeResp, rating);
    }

    private void broadcastStudyState(String userKey, String requestId, long now, StudyGroupResp group) {
        WsEnvelope<StudyGroupResp> stateEvent = WsEnvelope.event(WsEventType.STUDY_STATE.name(), requestId, now, group);
        wsBroadcaster.broadcastEventNow(userKey, stateEvent);
    }

    private void broadcastDashboardState(String userKey, String requestId, long now, StudySummaryResp summary, TodayStatsResp today) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("summary", summary);
        payload.put("today", today);
        payload.put("ts", now);

        WsEnvelope<Map<String, Object>> event = WsEnvelope.event(WsEventType.DASHBOARD_STATE.name(), requestId, now, payload);
        wsBroadcaster.broadcastEventNow(userKey, event);
    }

    private void broadcastWordbookSwitched(String userKey, String requestId, long now, Long wordbookId) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("wordbookId", wordbookId);
        payload.put("ts", now);
        WsEnvelope<Map<String, Object>> event = WsEnvelope.event(WsEventType.WORDBOOK_SWITCHED.name(), requestId, now, payload);
        wsBroadcaster.broadcastEventNow(userKey, event);
    }

    private int clampHeatmapDays(int days) {
        if (days < MIN_HEATMAP_DAYS) {
            return MIN_HEATMAP_DAYS;
        }
        if (days > MAX_HEATMAP_DAYS) {
            return MAX_HEATMAP_DAYS;
        }
        return days;
    }

    private void broadcastHeatmapFull(String userKey, String requestId, long now, int days, List<HeatmapPointResp> points) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("days", days);
        payload.put("points", points);
        payload.put("ts", now);

        WsEnvelope<Map<String, Object>> event = WsEnvelope.event(WsEventType.HEATMAP_FULL.name(), requestId, now, payload);
        wsBroadcaster.broadcastEventNow(userKey, event);
    }

    private Long resolveUserId(Principal principal) {
        if (principal == null || !StringUtils.hasText(principal.getName())) {
            return null;
        }
        try {
            return Long.parseLong(principal.getName());
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Send ERROR envelope ONLY to the initiating WS session, to avoid one client's parameter error
     * impacting other devices' UI.
     */
    private void sendBizErrorToSession(String userKey, String sessionId, ErrorCode ec, String message, String requestId, long now) {
        String codeStr = String.valueOf(ec.getCode());
        sendErrorToSession(userKey, sessionId, codeStr, message != null ? message : ec.getMessage(), requestId, now);
    }

    private void sendErrorToSession(String userKey, String sessionId, String errorCode, String message, String requestId, long now) {
        WsErrorPayload payload = WsErrorPayload.builder()
                .errorCode(errorCode)
                .message(message)
                .requestId(requestId)
                .ts(now)
                .build();

        WsEnvelope<WsErrorPayload> event = WsEnvelope.event(WsEventType.ERROR.name(), requestId, now, payload);
        wsBroadcaster.replyToSessionNow(userKey, sessionId, event);
    }

    /**
     * Batch 3 request payload for DASHBOARD_SYNC.
     * All fields are optional.
     */
    @lombok.Data
    private static class DashboardSyncReq {
        private Integer days;
        private Long wordbookId;
    }

    @lombok.Data
    private static class WordbookSwitchReq {
        private Long wordbookId;
    }
}
