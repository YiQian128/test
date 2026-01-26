package com.zkx.fsrsvocab.modules.settings.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
/**
 * UpdateUserSettingsReq：settings 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/settings/dto/UpdateUserSettingsReq.java`
 */


@Data
public class UpdateUserSettingsReq {

    @Positive


    /** 当前词书 ID（用于列表/学习上下文） */
    private Long currentWordbookId;

    @Min(1)
    @Max(200)


    /** 学习批次目标容量/快照值（详见服务注释） */
    private Integer groupSize;

    @Size(max = 16)


    /** 业务字段 */
    private String voicePreference;

    @Size(max = 16)


    /** 业务字段 */
    private String learnMode;

    @Min(10)
    @Max(200)


    /** 业务字段 */
    private Integer listPageSize;

    @Size(max = 32)


    /** 业务字段 */
    private String listDefaultView;

    @Min(0)
    @Max(1)


    /** 业务字段 */
    private Integer listHideWordDefault;

    @Min(0)
    @Max(1)


    /** 业务字段 */
    private Integer listHideMeaningDefault;

    @Min(0)
    @Max(1)


    /** 业务字段 */
    private Integer allowSkipReview;
    @Min(0)
    @Max(60)


    /** 允许“提前复习”的窗口（分钟） */
    private Integer learnAheadMinutes;


    @Size(max = 16)


    /** 业务字段 */
    private String a4DisplayMode;

    @Min(1)
    @Max(60)


    /** 业务字段 */
    private Integer a4PopupSeconds;

    @Min(0)
    @Max(1)


    /** 业务字段 */
    private Integer fsrsEnabled;

    @DecimalMin("0.80")
    @DecimalMax("0.95")


    /** 业务字段 */
    private Double fsrsDesiredRetention;

    @Min(1)
    @Max(36500)


    /** 业务字段 */
    private Integer fsrsMaxIntervalDays;

    @Min(0)
    @Max(1)


    /** 业务字段 */
    private Integer fsrsFuzzEnabled;

    @Size(max = 64)
    @Pattern(
            regexp = "^\\s*$|^\\s*\\d+\\s*[smhdSMHD]\\s*(,\\s*\\d+\\s*[smhdSMHD]\\s*)*$",
            message = "steps 格式示例：10m,30m,12h"
    )


    /** 学习步配置（例如 10m,30m） */
    private String learningSteps;

    @Size(max = 64)
    @Pattern(
            regexp = "^\\s*$|^\\s*\\d+\\s*[smhdSMHD]\\s*(,\\s*\\d+\\s*[smhdSMHD]\\s*)*$",
            message = "steps 格式示例：10m,30m,12h"
    )


    /** 遗忘后的复习步配置（例如 10m） */
    private String relearningSteps;


    @Size(max = 64)


    /** 用户时区（IANA，例如 Asia/Tokyo）。空值将使用默认 Asia/Shanghai。 */
    private String timezoneId;

    @Min(0)
    @Max(12)


    /** 换日边界小时（0~12），默认 4：业务日从 04:00 开始。 */
    private Integer dayStartHour;

}
