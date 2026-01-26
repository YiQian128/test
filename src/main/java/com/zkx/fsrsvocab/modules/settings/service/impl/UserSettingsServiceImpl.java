package com.zkx.fsrsvocab.modules.settings.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.auth.mapper.UserSettingsMapper;
import com.zkx.fsrsvocab.modules.wordbook.mapper.WordbookMapper;
import com.zkx.fsrsvocab.modules.settings.dto.UpdateUserSettingsReq;
import com.zkx.fsrsvocab.modules.settings.dto.UserSettingsResp;
import com.zkx.fsrsvocab.modules.settings.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.study.fsrs.FsrsStepParser;
import com.zkx.fsrsvocab.modules.study.service.StudyGroupGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
/**
 * UserSettingsServiceImpl：用户设置的读写与默认值兜底（M2/M4 共用）。
 * <p>
 * 设计目标：
 * <ul>
 *   <li>任何已注册用户必须存在 user_settings；读取时使用 getOrCreateEntity() 幂等兜底。</li>
 *   <li>默认值来源单点化：buildDefaultSettingsEntity() 生成完整默认实体，避免默认值散落导致漂移。</li>
 *   <li>并发安全：首次初始化可能被并发触发，插入时捕获 DuplicateKey 后回读。</li>
 *   <li>一致性约束：存在进行中学习批次时，锁定 current_wordbook_id 与 group_size 的修改。</li>
 *   <li>输入校验：current_wordbook_id 写入前校验词书存在，避免 FK 运行期异常。</li>
 * </ul>
 */


@Service
@RequiredArgsConstructor
public class UserSettingsServiceImpl implements UserSettingsService {

    private final UserSettingsMapper settingsMapper;
    private final WordbookMapper wordbookMapper;
    private final StudyGroupGuard studyGroupGuard;


    private static final long DEFAULT_WORDBOOK_ID = 1L;
    private static final int DEFAULT_GROUP_SIZE = 20;
    private static final String DEFAULT_VOICE_PREFERENCE = "US";
    private static final String DEFAULT_LEARN_MODE = "CARD";
    private static final int DEFAULT_LIST_PAGE_SIZE = 50;

    private static final String DEFAULT_LIST_VIEW = "ALL";
    private static final int DEFAULT_LIST_HIDE_WORD = 0;
    private static final int DEFAULT_LIST_HIDE_MEANING = 0;
    private static final int DEFAULT_ALLOW_SKIP_REVIEW = 0;
    private static final int DEFAULT_LEARN_AHEAD_MINUTES = 20;
    private static final String DEFAULT_TIMEZONE_ID = "Asia/Shanghai";
    private static final int DEFAULT_DAY_START_HOUR = 4;

    private static final String DEFAULT_A4_DISPLAY_MODE = "STEP";
    private static final int DEFAULT_A4_POPUP_SECONDS = 3;

    private static final int DEFAULT_FSRS_ENABLED = 1;
    private static final BigDecimal DEFAULT_FSRS_DESIRED_RETENTION = new BigDecimal("0.90");
    private static final int DEFAULT_FSRS_MAX_INTERVAL_DAYS = 3650;
    private static final int DEFAULT_FSRS_FUZZ_ENABLED = 1;

    private static final String DEFAULT_LEARNING_STEPS = "10m,30m";
    private static final String DEFAULT_RELEARNING_STEPS = "10m";


    private UserSettings buildDefaultSettingsEntity(Long userId) {
        UserSettings s = new UserSettings();
        s.setUserId(userId);


        s.setCurrentWordbookId(DEFAULT_WORDBOOK_ID);
        s.setGroupSize(DEFAULT_GROUP_SIZE);
        s.setVoicePreference(DEFAULT_VOICE_PREFERENCE);
        s.setLearnMode(DEFAULT_LEARN_MODE);
        s.setListPageSize(DEFAULT_LIST_PAGE_SIZE);


        s.setListDefaultView(DEFAULT_LIST_VIEW);
        s.setListHideWordDefault(DEFAULT_LIST_HIDE_WORD);
        s.setListHideMeaningDefault(DEFAULT_LIST_HIDE_MEANING);
        s.setAllowSkipReview(DEFAULT_ALLOW_SKIP_REVIEW);
        s.setLearnAheadMinutes(DEFAULT_LEARN_AHEAD_MINUTES);
        // S1-1：统计/展示使用用户时区与换日边界（内部存储仍为 UTC）。
        s.setTimezoneId(DEFAULT_TIMEZONE_ID);
        s.setDayStartHour(DEFAULT_DAY_START_HOUR);
        s.setA4DisplayMode(DEFAULT_A4_DISPLAY_MODE);
        s.setA4PopupSeconds(DEFAULT_A4_POPUP_SECONDS);


        s.setFsrsEnabled(DEFAULT_FSRS_ENABLED);
        s.setFsrsDesiredRetention(DEFAULT_FSRS_DESIRED_RETENTION);
        s.setFsrsMaxIntervalDays(DEFAULT_FSRS_MAX_INTERVAL_DAYS);
        s.setFsrsFuzzEnabled(DEFAULT_FSRS_FUZZ_ENABLED);
        s.setLearningSteps(DEFAULT_LEARNING_STEPS);
        s.setRelearningSteps(DEFAULT_RELEARNING_STEPS);

        return s;
    }
    /**
     * getOrCreateEntity：执行业务操作（settings）。
     */


    @Override
    @Transactional
    public UserSettings getOrCreateEntity(Long userId) {
        UserSettings s = settingsMapper.selectOne(new LambdaQueryWrapper<UserSettings>()
                .eq(UserSettings::getUserId, userId)
                .last("LIMIT 1"));
        if (s != null) {
            return s;
        }


        try {
            settingsMapper.insert(buildDefaultSettingsEntity(userId));
        } catch (DuplicateKeyException ignore) {

        }

        s = settingsMapper.selectOne(new LambdaQueryWrapper<UserSettings>()
                .eq(UserSettings::getUserId, userId)
                .last("LIMIT 1"));

        if (s == null) {
            throw BizException.of(ErrorCode.SYSTEM_ERROR);
        }
        return s;
    }
    /**
     * get：执行业务操作（settings）。
     * <p>读取数据，不应产生业务副作用。
     */


    @Override
    public UserSettingsResp get(Long userId) {
        return toRespWithDefault(getOrCreateEntity(userId));
    }
    /**
     * update：执行业务操作（settings）。
     * <p>可能写入数据库；应在事务内保证一致性。
     */


    @Override
    @Transactional
    public UserSettingsResp update(Long userId, UpdateUserSettingsReq req) {
        UserSettings s = getOrCreateEntity(userId);

        final boolean inGroup = studyGroupGuard.hasInProgressGroup(userId);


        if (req.getCurrentWordbookId() != null) {
            Long v = req.getCurrentWordbookId();
            if (inGroup) {
                Long old = s.getCurrentWordbookId();
                if (old != null && !old.equals(v)) {
                    throw BizException.of(ErrorCode.SETTINGS_LOCKED_BY_STUDY_GROUP);
                }
            }
            if (v <= 0) {
                throw BizException.of(ErrorCode.PARAM_ERROR);
            }
            if (wordbookMapper.selectById(v) == null) {
                throw BizException.of(ErrorCode.WORDBOOK_NOT_FOUND);
            }
            s.setCurrentWordbookId(v);
        }

        if (req.getGroupSize() != null) {
            int v = req.getGroupSize();
            if (v < 1 || v > 200) {
                throw BizException.of(ErrorCode.PARAM_ERROR);
            }

            Integer oldSize = s.getGroupSize();
            if (oldSize != null && oldSize != v && inGroup) {
                throw BizException.of(ErrorCode.SETTINGS_LOCKED_BY_STUDY_GROUP);
            }
            s.setGroupSize(v);
        }

        if (req.getVoicePreference() != null) {
            String v = req.getVoicePreference().trim().toUpperCase();
            if (!("US".equals(v) || "UK".equals(v))) {
                throw BizException.of(ErrorCode.PARAM_ERROR);
            }
            s.setVoicePreference(v);
        }

        if (req.getLearnMode() != null) {
            String v = req.getLearnMode().trim().toUpperCase();

            if (!("CARD".equals(v) || "A4".equals(v) || "LIST".equals(v))) {
                throw BizException.of(ErrorCode.PARAM_ERROR);
            }
            s.setLearnMode(v);
        }

        if (req.getListPageSize() != null) {
            int v = req.getListPageSize();
            if (v < 10 || v > 200) {
                throw BizException.of(ErrorCode.PARAM_ERROR);
            }
            s.setListPageSize(v);
        }


        if (req.getListDefaultView() != null) s.setListDefaultView(req.getListDefaultView().trim().toUpperCase());
        if (req.getListHideWordDefault() != null) s.setListHideWordDefault(req.getListHideWordDefault());
        if (req.getListHideMeaningDefault() != null) s.setListHideMeaningDefault(req.getListHideMeaningDefault());
        if (req.getAllowSkipReview() != null) s.setAllowSkipReview(req.getAllowSkipReview());
        if (req.getLearnAheadMinutes() != null) {
            int v = req.getLearnAheadMinutes();
            if (inGroup) {
                Integer old = s.getLearnAheadMinutes();
                if (old != null && old != v) {
                    throw BizException.of(ErrorCode.SETTINGS_LOCKED_BY_STUDY_GROUP);
                }
            }
            if (v < 0 || v > 60) {
                throw BizException.of(ErrorCode.INVALID_LEARN_AHEAD, "learnAheadMinutes must be between 0 and 60");
            }
            s.setLearnAheadMinutes(v);
        }


        if (req.getA4DisplayMode() != null) s.setA4DisplayMode(req.getA4DisplayMode().trim().toUpperCase());
        if (req.getA4PopupSeconds() != null) s.setA4PopupSeconds(req.getA4PopupSeconds());

        if (req.getFsrsEnabled() != null) {
            if (inGroup) {
                Integer old = s.getFsrsEnabled();
                if (old != null && !old.equals(req.getFsrsEnabled())) {
                    throw BizException.of(ErrorCode.SETTINGS_LOCKED_BY_STUDY_GROUP);
                }
            }
            s.setFsrsEnabled(req.getFsrsEnabled());
        }
        if (req.getFsrsDesiredRetention() != null) {
            double v = req.getFsrsDesiredRetention();
            if (v < 0.80 || v > 0.95) {
                throw BizException.of(ErrorCode.PARAM_ERROR);
            }
            s.setFsrsDesiredRetention(BigDecimal.valueOf(v));
        }
        if (req.getFsrsMaxIntervalDays() != null) s.setFsrsMaxIntervalDays(req.getFsrsMaxIntervalDays());
        if (req.getFsrsFuzzEnabled() != null) s.setFsrsFuzzEnabled(req.getFsrsFuzzEnabled());


        Integer effectiveFsrsEnabled = req.getFsrsEnabled() != null ? req.getFsrsEnabled() : s.getFsrsEnabled();
        String effectiveLearningSteps = req.getLearningSteps() != null ? req.getLearningSteps().trim() : s.getLearningSteps();
        String effectiveRelearningSteps = req.getRelearningSteps() != null ? req.getRelearningSteps().trim() : s.getRelearningSteps();
        validateFsrsStepsIfEnabled(effectiveFsrsEnabled, effectiveLearningSteps, effectiveRelearningSteps);

        if (req.getLearningSteps() != null) {
            if (inGroup) {
                String old = s.getLearningSteps();
                String nv = req.getLearningSteps().trim();
                if (old != null && !old.equals(nv)) {
                    throw BizException.of(ErrorCode.SETTINGS_LOCKED_BY_STUDY_GROUP);
                }
            }
            s.setLearningSteps(req.getLearningSteps().trim());
        }
        if (req.getRelearningSteps() != null) {
            if (inGroup) {
                String old = s.getRelearningSteps();
                String nv = req.getRelearningSteps().trim();
                if (old != null && !old.equals(nv)) {
                    throw BizException.of(ErrorCode.SETTINGS_LOCKED_BY_STUDY_GROUP);
                }
            }
            s.setRelearningSteps(req.getRelearningSteps().trim());
        }

        if (req.getTimezoneId() != null) {
            String tz = req.getTimezoneId().trim();
            if (tz.isEmpty()) {
                s.setTimezoneId(DEFAULT_TIMEZONE_ID);
            } else {
                // ZoneId.of 校验 IANA 时区合法性；非法则抛参错。
                try {
                    java.time.ZoneId.of(tz);
                } catch (Exception e) {
                    throw BizException.of(ErrorCode.PARAM_ERROR, "invalid timezone_id: " + tz);
                }
                s.setTimezoneId(tz);
            }
        }
        if (req.getDayStartHour() != null) {
            Integer h = req.getDayStartHour();
            if (h < 0 || h > 12) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "day_start_hour must be between 0 and 12");
            }
            s.setDayStartHour(h);
        }

        settingsMapper.updateById(s);

        UserSettings latest = settingsMapper.selectById(s.getId());
        return toRespWithDefault(latest);
    }


    private static final int MAX_FSRS_STEPS = 5;
    private static final Duration ONE_DAY = Duration.ofDays(1);

    private static void validateFsrsStepsIfEnabled(Integer fsrsEnabled, String learningSteps, String relearningSteps) {
        if (fsrsEnabled == null || fsrsEnabled != 1) {
            return;
        }
        validateOneSteps(learningSteps, ErrorCode.INVALID_LEARNING_STEPS);
        validateOneSteps(relearningSteps, ErrorCode.INVALID_RELEARNING_STEPS);
    }

    private static void validateOneSteps(String stepsStr, ErrorCode errorCode) {
        if (stepsStr == null || stepsStr.trim().isEmpty()) {

            return;
        }
        final Duration[] steps;
        try {
            steps = FsrsStepParser.parseStepsStrict(stepsStr);
        } catch (IllegalArgumentException e) {
            throw BizException.of(errorCode, e.getMessage());
        }
        if (steps.length > MAX_FSRS_STEPS) {
            throw BizException.of(errorCode, "steps 数量过多（最多 " + MAX_FSRS_STEPS + " 步）");
        }
        for (Duration d : steps) {
            if (!d.minus(ONE_DAY).isNegative()) {
                throw BizException.of(errorCode, "FSRS 模式下每一步必须 < 1 天");
            }
        }
    }

    private UserSettingsResp toRespWithDefault(UserSettings s) {
        Long currentWordbookId = s.getCurrentWordbookId() != null ? s.getCurrentWordbookId() : 1L;

        Integer groupSize = s.getGroupSize() != null ? s.getGroupSize() : 20;
        String voicePreference = s.getVoicePreference() != null ? s.getVoicePreference() : "US";
        String learnMode = s.getLearnMode() != null ? s.getLearnMode() : "CARD";
        Integer listPageSize = s.getListPageSize() != null ? s.getListPageSize() : 50;


        String listDefaultView = s.getListDefaultView() != null ? s.getListDefaultView() : "ALL";
        Integer listHideWordDefault = s.getListHideWordDefault() != null ? s.getListHideWordDefault() : 0;
        Integer listHideMeaningDefault = s.getListHideMeaningDefault() != null ? s.getListHideMeaningDefault() : 0;
        Integer allowSkipReview = s.getAllowSkipReview() != null ? s.getAllowSkipReview() : 0;
        Integer learnAheadMinutes = s.getLearnAheadMinutes() != null ? s.getLearnAheadMinutes() : DEFAULT_LEARN_AHEAD_MINUTES;
        String timezoneId = s.getTimezoneId() != null ? s.getTimezoneId() : DEFAULT_TIMEZONE_ID;
        Integer dayStartHour = s.getDayStartHour() != null ? s.getDayStartHour() : DEFAULT_DAY_START_HOUR;


        String a4DisplayMode = s.getA4DisplayMode() != null ? s.getA4DisplayMode() : "STEP";
        Integer a4PopupSeconds = s.getA4PopupSeconds() != null ? s.getA4PopupSeconds() : 3;

        Integer fsrsEnabled = s.getFsrsEnabled() != null ? s.getFsrsEnabled() : 1;
        BigDecimal fsrsDesiredRetention = s.getFsrsDesiredRetention() != null ? s.getFsrsDesiredRetention() : new BigDecimal("0.90");
        Integer fsrsMaxIntervalDays = s.getFsrsMaxIntervalDays() != null ? s.getFsrsMaxIntervalDays() : 3650;
        Integer fsrsFuzzEnabled = s.getFsrsFuzzEnabled() != null ? s.getFsrsFuzzEnabled() : 1;

        String learningSteps = s.getLearningSteps() != null ? s.getLearningSteps() : "10m,30m";
        String relearningSteps = s.getRelearningSteps() != null ? s.getRelearningSteps() : "10m";

        return new UserSettingsResp(
                currentWordbookId,
                groupSize, voicePreference, learnMode, listPageSize,
                listDefaultView, listHideWordDefault, listHideMeaningDefault, allowSkipReview, learnAheadMinutes, timezoneId, dayStartHour,
                a4DisplayMode, a4PopupSeconds,
                fsrsEnabled, fsrsDesiredRetention, fsrsMaxIntervalDays, fsrsFuzzEnabled,
                learningSteps, relearningSteps
        );
    }
}
