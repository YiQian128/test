package com.zkx.fsrsvocab.modules.study.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import org.apache.ibatis.annotations.Mapper;
/**
 * StudyGroupMapper：study 模块的 MyBatis-Plus Mapper。
 * <p>
 * 用于访问数据库表与执行自定义 SQL；复杂业务更新应由 Service 统一封装。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/mapper/StudyGroupMapper.java`
 */


@Mapper
public interface StudyGroupMapper extends BaseMapper<StudyGroup> {
}
