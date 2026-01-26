package com.zkx.fsrsvocab.modules.words.service;

import com.zkx.fsrsvocab.modules.words.dto.WordDetailResp;
import com.zkx.fsrsvocab.modules.words.dto.WordListResp;
/**
 * WordsService：应用基础组件。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/words/service/WordsService.java`
 */


public interface WordsService {

    WordListResp listWords(Long userId, Long wordbookId, String view, Integer listNo, Integer page, Integer pageSize);

    WordDetailResp getWordDetail(Long wordId);
}
