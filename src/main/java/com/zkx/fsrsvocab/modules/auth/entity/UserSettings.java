package com.zkx.fsrsvocab.modules.auth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
/**
 * UserSettings：数据库表 `user_settings` 的实体映射。
 * <p>
 * 字段结构以 Flyway 迁移脚本为准；关键状态字段（如 status/due_at）应在 Service 层更新。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/auth/entity/UserSettings.java`
 */


@Data
@TableName("user_settings")
public class UserSettings {

    @TableId(type = IdType.AUTO)


    /** 主键 ID */
    private Long id;

    @TableField("user_id")


    /** 用户 ID（sys_user.id） */
    private Long userId;

    @TableField("current_wordbook_id")


    /** 当前词书 ID（用于列表/学习上下文） */
    private Long currentWordbookId;

    @TableField("group_size")


    /** 学习批次目标容量/快照值（详见服务注释） */
    private Integer groupSize;

    @TableField("voice_preference")


    /** 业务字段 */
    private String voicePreference;

    @TableField("learn_mode")


    /** 业务字段 */
    private String learnMode;

    @TableField("list_page_size")


    /** 业务字段 */
    private Integer listPageSize;

    @TableField("list_default_view")


    /** 业务字段 */
    private String listDefaultView;

    @TableField("list_hide_word_default")


    /** 业务字段 */
    private Integer listHideWordDefault;

    @TableField("list_hide_meaning_default")


    /** 业务字段 */
    private Integer listHideMeaningDefault;

    @TableField("allow_skip_review")


    /** 业务字段 */
    private Integer allowSkipReview;


    @TableField("learn_ahead_minutes")


    /** 允许“提前复习”的窗口（分钟） */
    private Integer learnAheadMinutes;

    @TableField("timezone_id")


    /** 用户时区（IANA，例如 Asia/Tokyo）；用于统计换日与展示口径 */
    private String timezoneId;

    @TableField("day_start_hour")


    /** 业务日换日边界（小时），默认 4：04:00 才算新一天 */
    private Integer dayStartHour;

    @TableField("a4_display_mode")


    /** 业务字段 */
    private String a4DisplayMode;

    @TableField("a4_popup_seconds")


    /** 业务字段 */
    private Integer a4PopupSeconds;

    @TableField("fsrs_enabled")


    /** 业务字段 */
    private Integer fsrsEnabled;

    @TableField("fsrs_desired_retention")


    /** 业务字段 */
    private BigDecimal fsrsDesiredRetention;

    @TableField("fsrs_max_interval_days")


    /** 业务字段 */
    private Integer fsrsMaxIntervalDays;

    @TableField("fsrs_fuzz_enabled")


    /** 业务字段 */
    private Integer fsrsFuzzEnabled;

    @TableField("learning_steps")


    /** 学习步配置（例如 10m,30m） */
    private String learningSteps;

    @TableField("relearning_steps")


    /** 遗忘后的复习步配置（例如 10m） */
    private String relearningSteps;

    @TableField("created_at")


    /** 创建时间 */
    private LocalDateTime createdAt;

    @TableField("updated_at")


    /** 更新时间 */
    private LocalDateTime updatedAt;
}
