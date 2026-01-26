package com.zkx.fsrsvocab.modules.words.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
/**
 * WordListResp：words 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/words/dto/WordListResp.java`
 */


@Data
@AllArgsConstructor
public class WordListResp {


    /** 词书 ID（wordbook.id） */
    private Long wordbookId;


    /** 业务字段 */
    private String view;


    /** 业务字段 */
    private Integer listNo;


    /** 学习批次目标容量/快照值（详见服务注释） */
    private Integer groupSize;


    /** 业务字段 */
    private Long totalLists;


    /** 业务字段 */
    private Integer page;


    /** 业务字段 */
    private Integer pageSize;


    /** 业务字段 */
    private Long totalPages;


    /** 业务字段 */
    private Long totalWords;


    /** 业务字段 */
    private List<WordListItemResp> items;
}
