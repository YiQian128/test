package com.zkx.fsrsvocab.modules.words.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
/**
 * WordDetailResp：words 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/words/dto/WordDetailResp.java`
 */


@Data
@AllArgsConstructor
public class WordDetailResp {


    /** 单词 ID（dict_word.word_id） */
    private Long wordId;


    /** 词书 ID（wordbook.id） */
    private Long wordbookId;


    /** 业务字段 */
    private Integer seqNo;


    /** 业务字段 */
    private String word;


    /** 业务字段 */
    private String level;


    /** 业务字段 */
    private String phoneticUk;


    /** 业务字段 */
    private String phoneticUs;


    /** 业务字段 */
    private String audioUk;


    /** 业务字段 */
    private String audioUs;


    /** 业务字段 */
    private String coreMeaning;


    /** 业务字段 */
    private String examMeaning;


    /** 业务字段 */
    private String fullMeaning;


    /** 业务字段 */
    private String morpheme;


    /** 业务字段 */
    private String etymologyStory;


    /** 业务字段 */
    private String examFrequency;


    /** 业务字段 */
    private String examExamples;


    /** 业务字段 */
    private String extraExamples;


    /** 业务字段 */
    private String inflections;


    /** 业务字段 */
    private String derivSynAnt;


    /** 业务字段 */
    private String collocations;


    /** 业务字段 */
    private String examContextData;


    /** 业务字段 */
    private String examInflectionData;


    /** 业务字段 */
    private String examCollocationData;
}
