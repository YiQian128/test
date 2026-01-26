package com.zkx.fsrsvocab.modules.words.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
/**
 * DictWord：数据库表 `dict_word` 的实体映射。
 * <p>
 * 字段结构以 Flyway 迁移脚本为准；关键状态字段（如 status/due_at）应在 Service 层更新。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/words/entity/DictWord.java`
 */


@Data
@TableName("dict_word")
public class DictWord {

    @TableId(type = IdType.AUTO)
    @TableField("word_id")


    /** 单词 ID（dict_word.word_id） */
    private Long wordId;

    @TableField("wordbook_id")


    /** 词书 ID（wordbook.id） */
    private Long wordbookId;

    @TableField("seq_no")


    /** 业务字段 */
    private Integer seqNo;


    /** 业务字段 */
    private String word;


    /** 业务字段 */
    private String level;

    @TableField("phonetic_uk")


    /** 业务字段 */
    private String phoneticUk;

    @TableField("phonetic_us")


    /** 业务字段 */
    private String phoneticUs;

    @TableField("audio_uk")


    /** 业务字段 */
    private String audioUk;

    @TableField("audio_us")


    /** 业务字段 */
    private String audioUs;

    @TableField("core_meaning")


    /** 业务字段 */
    private String coreMeaning;

    @TableField("exam_meaning")


    /** 业务字段 */
    private String examMeaning;

    @TableField("full_meaning")


    /** 业务字段 */
    private String fullMeaning;


    /** 业务字段 */
    private String morpheme;

    @TableField("etymology_story")


    /** 业务字段 */
    private String etymologyStory;

    @TableField("exam_frequency")


    /** 业务字段 */
    private String examFrequency;

    @TableField("exam_examples")


    /** 业务字段 */
    private String examExamples;

    @TableField("extra_examples")


    /** 业务字段 */
    private String extraExamples;


    /** 业务字段 */
    private String inflections;

    @TableField("deriv_syn_ant")


    /** 业务字段 */
    private String derivSynAnt;


    /** 业务字段 */
    private String collocations;

    @TableField("exam_context_data")


    /** 业务字段 */
    private String examContextData;

    @TableField("exam_inflection_data")


    /** 业务字段 */
    private String examInflectionData;

    @TableField("exam_collocation_data")


    /** 业务字段 */
    private String examCollocationData;

    @TableField("created_at")


    /** 创建时间 */
    private LocalDateTime createdAt;

    @TableField("updated_at")


    /** 更新时间 */
    private LocalDateTime updatedAt;
}
