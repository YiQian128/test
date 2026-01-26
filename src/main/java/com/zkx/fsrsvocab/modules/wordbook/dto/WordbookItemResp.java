package com.zkx.fsrsvocab.modules.wordbook.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
/**
 * WordbookItemResp：wordbook 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/wordbook/dto/WordbookItemResp.java`
 */


@Data
@AllArgsConstructor
public class WordbookItemResp {


    /** 主键 ID */
    private Long id;


    /** 业务字段 */
    private String code;


    /** 业务字段 */
    private String name;


    /** 业务字段 */
    private String level;


    /** 业务字段 */
    private String description;


    /** 业务字段 */
    private Long totalWords;


    /** 业务字段 */
    private Boolean current;
}
