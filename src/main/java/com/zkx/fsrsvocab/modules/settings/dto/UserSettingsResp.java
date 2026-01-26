package com.zkx.fsrsvocab.modules.settings.dto;

import lombok.Data;

import java.math.BigDecimal;
/**
 * UserSettingsResp：settings 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/settings/dto/UserSettingsResp.java`
 */


@Data
public class UserSettingsResp {


    /** 当前词书 ID（用于列表/学习上下文） */
    private Long currentWordbookId;


    /** 学习批次目标容量/快照值（详见服务注释） */
    private Integer groupSize;


    /** 业务字段 */
    private String voicePreference;


    /** 业务字段 */
    private String learnMode;


    /** 业务字段 */
    private Integer listPageSize;


    /** 业务字段 */
    private String listDefaultView;


    /** 业务字段 */
    private Integer listHideWordDefault;


    /** 业务字段 */
    private Integer listHideMeaningDefault;


    /** 业务字段 */
    private Integer allowSkipReview;


    /** 允许“提前复习”的窗口（分钟） */
    private Integer learnAheadMinutes;


    /** 用户时区（IANA，例如 Asia/Tokyo）。 */
    private String timezoneId;


    /** 换日边界小时（0~12），默认 4：业务日从 04:00 开始。 */
    private Integer dayStartHour;


    /** 业务字段 */
    private String a4DisplayMode;


    /** 业务字段 */
    private Integer a4PopupSeconds;


    /** 业务字段 */
    private Integer fsrsEnabled;


    /** 业务字段 */
    private BigDecimal fsrsDesiredRetention;


    /** 业务字段 */
    private Integer fsrsMaxIntervalDays;


    /** 业务字段 */
    private Integer fsrsFuzzEnabled;


    /** 学习步配置（例如 10m,30m） */
    private String learningSteps;


    /** 遗忘后的复习步配置（例如 10m） */
    private String relearningSteps;

    public UserSettingsResp(Long currentWordbookId, Integer groupSize, String voicePreference, String learnMode,
                            Integer listPageSize, String listDefaultView, Integer listHideWordDefault, Integer listHideMeaningDefault,
                            Integer allowSkipReview, Integer learnAheadMinutes, String timezoneId, Integer dayStartHour,
                            String a4DisplayMode, Integer a4PopupSeconds, Integer fsrsEnabled,
                            BigDecimal fsrsDesiredRetention, Integer fsrsMaxIntervalDays, Integer fsrsFuzzEnabled,
                            String learningSteps, String relearningSteps) {
        this.currentWordbookId = currentWordbookId;
        this.groupSize = groupSize;
        this.voicePreference = voicePreference;
        this.learnMode = learnMode;
        this.listPageSize = listPageSize;
        this.listDefaultView = listDefaultView;
        this.listHideWordDefault = listHideWordDefault;
        this.listHideMeaningDefault = listHideMeaningDefault;
        this.allowSkipReview = allowSkipReview;
        this.learnAheadMinutes = learnAheadMinutes;
        this.timezoneId = timezoneId;
        this.dayStartHour = dayStartHour;
        this.a4DisplayMode = a4DisplayMode;
        this.a4PopupSeconds = a4PopupSeconds;
        this.fsrsEnabled = fsrsEnabled;
        this.fsrsDesiredRetention = fsrsDesiredRetention;
        this.fsrsMaxIntervalDays = fsrsMaxIntervalDays;
        this.fsrsFuzzEnabled = fsrsFuzzEnabled;
        this.learningSteps = learningSteps;
        this.relearningSteps = relearningSteps;
    }
}
