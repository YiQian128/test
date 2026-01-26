package com.zkx.fsrsvocab.modules.words.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
/**
 * UserWordState：数据库表 `user_word_state` 的实体映射。
 * <p>
 * 字段结构以 Flyway 迁移脚本为准；关键状态字段（如 status/due_at）应在 Service 层更新。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/words/entity/UserWordState.java`
 */


@Data
@TableName("user_word_state")
public class UserWordState {

    @TableId(type = IdType.AUTO)


    /** 主键 ID */
    private Long id;

    @TableField("user_id")


    /** 用户 ID（sys_user.id） */
    private Long userId;

    @TableField("word_id")


    /** 单词 ID（dict_word.word_id） */
    private Long wordId;


    /** 状态值（见对应枚举） */
    private String status;


    /** 业务字段 */
    private String note;


    @TableField("fsrs_state")


    /** FSRS 卡片状态（JSON） */
    private String fsrsState;

    @TableField("due_at")


    /** 到期时间（用于判断是否应出题） */
    private LocalDateTime dueAt;

    @TableField("last_grade")


    /** 业务字段 */
    private Integer lastGrade;

    @TableField("last_reviewed_at")


    /** 时间戳字段 */
    private LocalDateTime lastReviewedAt;

    @TableField("learned_at")


    /** 时间戳字段 */
    private LocalDateTime learnedAt;

    @TableField("created_at")


    /** 创建时间 */
    private LocalDateTime createdAt;

    @TableField("updated_at")


    /** 更新时间 */
    private LocalDateTime updatedAt;
}
