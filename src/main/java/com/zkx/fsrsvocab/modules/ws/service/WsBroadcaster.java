package com.zkx.fsrsvocab.modules.ws.service;

import com.zkx.fsrsvocab.common.tx.TxAfterCommit;
import com.zkx.fsrsvocab.modules.study.dto.HeatmapPointResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGradeResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGroupResp;
import com.zkx.fsrsvocab.modules.study.dto.StudySummaryResp;
import com.zkx.fsrsvocab.modules.study.dto.TodayStatsResp;
import com.zkx.fsrsvocab.modules.study.service.StatsService;
import com.zkx.fsrsvocab.modules.study.service.StudyService;
import com.zkx.fsrsvocab.modules.study.service.StudySummaryService;
import com.zkx.fsrsvocab.modules.settings.dto.UserSettingsResp;
import com.zkx.fsrsvocab.modules.ws.model.WsCommandType;
import com.zkx.fsrsvocab.modules.ws.model.WsDestinations;
import com.zkx.fsrsvocab.modules.ws.model.WsEnvelope;
import com.zkx.fsrsvocab.modules.ws.model.WsEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Central broadcaster for M4 WebSocket messages.
 *
 * <p>Key invariants (Batch 6A):
 * <ul>
 *   <li>Domain broadcast events -> {@link WsDestinations#USER_QUEUE_EVENTS} (all sessions of same user)</li>
 *   <li>Command replies (ACK/ERROR/NOT_IMPLEMENTED) -> {@link WsDestinations#USER_QUEUE_REPLY} (session-scoped)</li>
 *   <li>All write-related broadcasts MUST be scheduled by {@link TxAfterCommit}</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WsBroadcaster {

    private static final int DEFAULT_HEATMAP_DAYS = 365;
    private static final int MIN_HEATMAP_DAYS = 7;
    private static final int MAX_HEATMAP_DAYS = 730;

    private final SimpMessagingTemplate messagingTemplate;
    private final StudyService studyService;
    private final StudySummaryService studySummaryService;
    private final StatsService statsService;

    public void broadcastEventNow(String userKey, Object envelope) {
        if (!StringUtils.hasText(userKey) || envelope == null) {
            return;
        }
        messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, envelope);
    }

    public void broadcastEventAfterCommit(String userKey, Object envelope) {
        TxAfterCommit.run(() -> broadcastEventNow(userKey, envelope));
    }

    /**
     * Reply ONLY to the initiating session. No fallback broadcast.
     */
    public void replyToSessionNow(String userKey, String sessionId, Object envelope) {
        if (!StringUtils.hasText(userKey) || !StringUtils.hasText(sessionId) || envelope == null) {
            log.warn("Skip reply: missing userKey/sessionId. userKey={}, sessionIdPresent={}", userKey, StringUtils.hasText(sessionId));
            return;
        }
        SimpMessageHeaderAccessor headers = SimpMessageHeaderAccessor.create(SimpMessageType.MESSAGE);
        headers.setSessionId(sessionId);
        headers.setLeaveMutable(true);
        messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_REPLY, envelope, headers.getMessageHeaders());
    }

    public void replyToSessionAfterCommit(String userKey, String sessionId, Object envelope) {
        TxAfterCommit.run(() -> replyToSessionNow(userKey, sessionId, envelope));
    }

    /**
     * ACK reply to initiating session ONLY.
     *
     * <p>HARD RULE: ACK must never go to {@code events} stream.
     */
    public void replyAckNow(String userKey, String sessionId, WsCommandType commandType, String requestId) {
        if (commandType == null) {
            return;
        }
        long now = System.currentTimeMillis();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("command", commandType.name());
        payload.put("ts", now);
        WsEnvelope<Map<String, Object>> ack = WsEnvelope.event(WsEventType.ACK.name(), requestId, now, payload);
        replyToSessionNow(userKey, sessionId, ack);
    }

    public void replyAckAfterCommit(String userKey, String sessionId, WsCommandType commandType, String requestId) {
        TxAfterCommit.run(() -> replyAckNow(userKey, sessionId, commandType, requestId));
    }

    /**
     * SETTINGS_UPDATED broadcast (after-commit).
     */
    public void broadcastSettingsUpdatedAfterCommit(Long userId, String requestId, UserSettingsResp settings) {
        if (userId == null) {
            return;
        }
        String userKey = String.valueOf(userId);
        TxAfterCommit.run(() -> {
            long now = System.currentTimeMillis();
            WsEnvelope<UserSettingsResp> event = WsEnvelope.event(WsEventType.SETTINGS_UPDATED.name(), requestId, now, settings);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, event);
        });
    }

    /**
     * STUDY_STATE broadcast (after-commit).
     */
    public void broadcastStudyStateAfterCommit(Long userId, String requestId, StudyGroupResp group) {
        if (userId == null) {
            return;
        }
        String userKey = String.valueOf(userId);
        TxAfterCommit.run(() -> {
            long now = System.currentTimeMillis();
            WsEnvelope<StudyGroupResp> event = WsEnvelope.event(WsEventType.STUDY_STATE.name(), requestId, now, group);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, event);
        });
    }

    /**
     * STUDY_GRADE bundle (after-commit):
     * <ul>
     *   <li>events: STUDY_GRADE_RESULT</li>
     *   <li>events: STUDY_STATE (authoritative snapshot after commit)</li>
     *   <li>events: WORD_STATE_PATCH</li>
     *   <li>events: HEATMAP_POINT_PATCH (today only)</li>
     *   <li>events: DASHBOARD_STATE (summary + today)</li>
     *   <li>reply:  ACK (initiating session only)</li>
     * </ul>
     */
    public void broadcastStudyGradeBundleAfterCommit(Long userId,
                                                     String sessionId,
                                                     String requestId,
                                                     StudyGradeResp gradeResp,
                                                     int grade) {
        if (userId == null || gradeResp == null) {
            return;
        }
        String userKey = String.valueOf(userId);
        TxAfterCommit.run(() -> {
            long now = System.currentTimeMillis();

            // 1) STUDY_GRADE_RESULT
            WsEnvelope<StudyGradeResp> gradeEvent = WsEnvelope.event(WsEventType.STUDY_GRADE_RESULT.name(), requestId, now, gradeResp);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, gradeEvent);

            // 2) STUDY_STATE snapshot (after commit)
            StudyGroupResp group = studyService.getCurrentGroup(userId);
            WsEnvelope<StudyGroupResp> stateEvent = WsEnvelope.event(WsEventType.STUDY_STATE.name(), requestId, now, group);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, stateEvent);

            // 3) WORD_STATE_PATCH
            Map<String, Object> wordPatch = new LinkedHashMap<>();
            wordPatch.put("wordId", gradeResp.getWordId());
            wordPatch.put("prevStatus", gradeResp.getPrevStatus());
            wordPatch.put("nextStatus", gradeResp.getNextStatus());
            wordPatch.put("dueAt", gradeResp.getDueAt());
            wordPatch.put("grade", grade);
            wordPatch.put("reviewedAtTs", now);
            WsEnvelope<Map<String, Object>> wordPatchEvent = WsEnvelope.event(WsEventType.WORD_STATE_PATCH.name(), requestId, now, wordPatch);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, wordPatchEvent);

            // 4) HEATMAP_POINT_PATCH (today)
            TodayStatsResp today = statsService.getTodayStats(userId);
            int newDone = today != null && today.getNewDone() != null ? today.getNewDone() : 0;
            int reviewDone = today != null && today.getReviewDone() != null ? today.getReviewDone() : 0;
            Map<String, Object> heatmapPoint = new LinkedHashMap<>();
            if (today != null) {
                heatmapPoint.put("statDate", today.getStatDate());
                heatmapPoint.put("againCount", today.getAgainCount());
                heatmapPoint.put("hardCount", today.getHardCount());
                heatmapPoint.put("goodCount", today.getGoodCount());
                heatmapPoint.put("easyCount", today.getEasyCount());
            }
            heatmapPoint.put("newDone", newDone);
            heatmapPoint.put("reviewDone", reviewDone);
            heatmapPoint.put("totalDone", newDone + reviewDone);
            heatmapPoint.put("ts", now);
            WsEnvelope<Map<String, Object>> heatmapPointEvent = WsEnvelope.event(WsEventType.HEATMAP_POINT_PATCH.name(), requestId, now, heatmapPoint);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, heatmapPointEvent);

            // 5) DASHBOARD_STATE (summary + today)
            StudySummaryResp summary = studySummaryService.getSummary(userId);
            Map<String, Object> dashboardPayload = new LinkedHashMap<>();
            dashboardPayload.put("summary", summary);
            dashboardPayload.put("today", today);
            dashboardPayload.put("ts", now);
            WsEnvelope<Map<String, Object>> dashboardEvent = WsEnvelope.event(WsEventType.DASHBOARD_STATE.name(), requestId, now, dashboardPayload);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, dashboardEvent);

            // 6) ACK (reply stream only)
            replyAckNow(userKey, sessionId, WsCommandType.STUDY_GRADE, requestId);
        });
    }

    /**
     * WORDBOOK_SWITCHED + DASHBOARD_STATE + HEATMAP_FULL bundle broadcast (after-commit).
     */
    public void broadcastWordbookSwitchedBundleAfterCommit(Long userId, String requestId, Long wordbookId) {
        if (userId == null || wordbookId == null) {
            return;
        }
        String userKey = String.valueOf(userId);
        TxAfterCommit.run(() -> {
            long now = System.currentTimeMillis();

            // 1) WORDBOOK_SWITCHED
            Map<String, Object> switched = new LinkedHashMap<>();
            switched.put("wordbookId", wordbookId);
            switched.put("ts", now);
            WsEnvelope<Map<String, Object>> switchedEvent = WsEnvelope.event(WsEventType.WORDBOOK_SWITCHED.name(), requestId, now, switched);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, switchedEvent);

            // 2) DASHBOARD_STATE (summary + today)
            StudySummaryResp summary = studySummaryService.getSummary(userId, wordbookId);
            TodayStatsResp today = statsService.getTodayStats(userId);
            Map<String, Object> dashboardPayload = new LinkedHashMap<>();
            dashboardPayload.put("summary", summary);
            dashboardPayload.put("today", today);
            dashboardPayload.put("ts", now);
            WsEnvelope<Map<String, Object>> dashboardEvent = WsEnvelope.event(WsEventType.DASHBOARD_STATE.name(), requestId, now, dashboardPayload);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, dashboardEvent);

            // 3) HEATMAP_FULL (default 365 days, with clamp guard)
            int days = clampHeatmapDays(DEFAULT_HEATMAP_DAYS);
            List<HeatmapPointResp> points = statsService.getHeatmap(userId, days);
            Map<String, Object> heatmapPayload = new LinkedHashMap<>();
            heatmapPayload.put("days", days);
            heatmapPayload.put("points", points);
            heatmapPayload.put("ts", now);
            WsEnvelope<Map<String, Object>> heatmapEvent = WsEnvelope.event(WsEventType.HEATMAP_FULL.name(), requestId, now, heatmapPayload);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, heatmapEvent);
        });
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
}
