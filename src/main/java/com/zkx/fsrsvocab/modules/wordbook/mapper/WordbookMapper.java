package com.zkx.fsrsvocab.modules.wordbook.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zkx.fsrsvocab.modules.wordbook.dto.WordbookWithCountRow;
import com.zkx.fsrsvocab.modules.wordbook.entity.Wordbook;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
/**
 * WordbookMapper：wordbook 模块的 MyBatis-Plus Mapper。
 * <p>
 * 用于访问数据库表与执行自定义 SQL；复杂业务更新应由 Service 统一封装。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/wordbook/mapper/WordbookMapper.java`
 */


@Mapper
public interface WordbookMapper extends BaseMapper<Wordbook> {


    @Select("""
            SELECT wb.id,
                   wb.code,
                   wb.name,
                   wb.level,
                   wb.description,
                   COALESCE(cnt.total_words, 0) AS total_words
            FROM wordbook wb
            LEFT JOIN (
                SELECT wordbook_id, COUNT(*) AS total_words
                FROM dict_word
                GROUP BY wordbook_id
            ) cnt ON cnt.wordbook_id = wb.id
            ORDER BY wb.id ASC
            """)
    List<WordbookWithCountRow> selectWordbooksWithCount();
}
