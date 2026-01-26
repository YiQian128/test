package com.zkx.fsrsvocab.modules.study.mapper.row;

import lombok.Data;

import java.time.LocalDateTime;
/**
 * ReviewCandidateRow：study 模块的 MyBatis-Plus Mapper。
 * <p>
 * 用于访问数据库表与执行自定义 SQL；复杂业务更新应由 Service 统一封装。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/mapper/row/ReviewCandidateRow.java`
 */


@Data
public class ReviewCandidateRow {
  private Long wordId;
  private LocalDateTime dueAt;
  private String fsrsState;
}
