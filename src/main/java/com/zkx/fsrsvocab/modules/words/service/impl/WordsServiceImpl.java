package com.zkx.fsrsvocab.modules.words.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.constants.Defaults;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.auth.mapper.UserSettingsMapper;
import com.zkx.fsrsvocab.modules.wordbook.entity.Wordbook;
import com.zkx.fsrsvocab.modules.wordbook.mapper.WordbookMapper;
import com.zkx.fsrsvocab.modules.words.dto.*;
import com.zkx.fsrsvocab.modules.words.entity.DictWord;
import com.zkx.fsrsvocab.modules.words.mapper.DictWordMapper;
import com.zkx.fsrsvocab.modules.words.service.WordsService;
import com.zkx.fsrsvocab.modules.study.util.StudyTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
/**
 * WordsServiceImpl：单词列表与详情查询（M2/M3）。
 * <p>
 * 功能：
 * <ul>
 *   <li>按当前词书分页列出单词（ALL/NEW/REVIEW 视图）。</li>
 *   <li>NEW 视图口径与 M4 startNewGroup 一致：仅包含 status IS NULL 或 NEW。</li>
 *   <li>详情接口返回词条释义/例句等展示信息；不直接推进学习状态。</li>
 * </ul>
 */


@Service
@RequiredArgsConstructor
public class WordsServiceImpl implements WordsService {

    private final DictWordMapper dictWordMapper;
    private final WordbookMapper wordbookMapper;
    private final UserSettingsMapper settingsMapper;
    /**
     * listWords：执行业务操作（words）。
     */


    @Override
    public WordListResp listWords(Long userId, Long wordbookId, String view, Integer listNo, Integer page, Integer pageSize) {

        UserSettings settings = null;
        if (userId != null) {
            settings = settingsMapper.selectOne(new LambdaQueryWrapper<UserSettings>()
                    .select(
                            UserSettings::getCurrentWordbookId,
                            UserSettings::getGroupSize,
                            UserSettings::getListPageSize,
                            UserSettings::getListDefaultView,
                            UserSettings::getTimezoneId
                    )
                    .eq(UserSettings::getUserId, userId)
                    .last("LIMIT 1"));
        }

        ZoneId userZone = StudyTime.parseUserZoneOrDefault(settings == null ? null : settings.getTimezoneId());

        Long resolvedWordbookId;
        if (wordbookId != null) {
            resolvedWordbookId = wordbookId;
        } else if (settings != null && settings.getCurrentWordbookId() != null) {
            resolvedWordbookId = settings.getCurrentWordbookId();
        } else {
            resolvedWordbookId = Defaults.DEFAULT_WORDBOOK_ID;
        }


        String effectiveView = view;
        if (effectiveView == null || effectiveView.isBlank()) {
            if (settings != null && settings.getListDefaultView() != null && !settings.getListDefaultView().isBlank()) {
                effectiveView = settings.getListDefaultView();
            }
        }
        WordListView v = WordListView.fromNullable(effectiveView);

        Wordbook wb = wordbookMapper.selectById(resolvedWordbookId);
        if (wb == null) {
            throw BizException.of(ErrorCode.WORDBOOK_NOT_FOUND);
        }


        if (listNo != null) {
            int ln = listNo;
            if (ln < 1) {
                throw BizException.of(ErrorCode.PARAM_ERROR);
            }

            int groupSize = settings != null && settings.getGroupSize() != null ? settings.getGroupSize() : 20;
            if (groupSize < 1) {
                groupSize = 20;
            }

            long totalWords = dictWordMapper.countListRows(userId, resolvedWordbookId, v.name());
            long totalLists = ceilDiv(totalWords, groupSize);

            int offset = (ln - 1) * groupSize;
            List<DictWordListRow> rows = dictWordMapper.selectListRows(userId, resolvedWordbookId, v.name(), offset, groupSize);

            List<WordListItemResp> items = toListItems(rows, userZone);

            return new WordListResp(
                    resolvedWordbookId,
                    v.name(),
                    ln,
                    groupSize,
                    totalLists,
                    null,
                    null,
                    null,
                    totalWords,
                    items
            );
        }


        int p = page != null ? page : 1;
        if (p < 1) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }

        int ps;
        if (pageSize != null) {
            ps = pageSize;
        } else {
            ps = settings != null && settings.getListPageSize() != null ? settings.getListPageSize() : 50;
        }
        if (ps < 1 || ps > 200) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }

        long totalWords = dictWordMapper.countListRows(userId, resolvedWordbookId, v.name());
        long totalPages = ceilDiv(totalWords, ps);

        int offset = (p - 1) * ps;
        List<DictWordListRow> rows = dictWordMapper.selectListRows(userId, resolvedWordbookId, v.name(), offset, ps);
        List<WordListItemResp> items = toListItems(rows, userZone);

        return new WordListResp(
                resolvedWordbookId,
                v.name(),
                null,
                null,
                null,
                p,
                ps,
                totalPages,
                totalWords,
                items
        );
    }
    /**
     * getWordDetail：执行业务操作（words）。
     */


    @Override
    public WordDetailResp getWordDetail(Long wordId) {
        if (wordId == null || wordId <= 0) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }

        DictWord w = dictWordMapper.selectById(wordId);
        if (w == null) {
            throw BizException.of(ErrorCode.WORD_NOT_FOUND);
        }

        return new WordDetailResp(
                w.getWordId(),
                w.getWordbookId(),
                w.getSeqNo(),
                w.getWord(),
                w.getLevel(),
                w.getPhoneticUk(),
                w.getPhoneticUs(),
                w.getAudioUk(),
                w.getAudioUs(),
                w.getCoreMeaning(),
                w.getExamMeaning(),
                w.getFullMeaning(),
                w.getMorpheme(),
                w.getEtymologyStory(),
                w.getExamFrequency(),
                w.getExamExamples(),
                w.getExtraExamples(),
                w.getInflections(),
                w.getDerivSynAnt(),
                w.getCollocations(),
                w.getExamContextData(),
                w.getExamInflectionData(),
                w.getExamCollocationData()
        );
    }

    private List<WordListItemResp> toListItems(List<DictWordListRow> rows, ZoneId userZone) {
        List<WordListItemResp> items = new ArrayList<>(rows.size());
        int idx = 1;
        for (DictWordListRow r : rows) {
            items.add(new WordListItemResp(
                    r.getWordId(),
                    r.getSeqNo(),
                    idx++,
                    r.getWord(),
                    r.getCoreMeaning(),
                    r.getPhoneticUk(),
                    r.getPhoneticUs(),
                    r.getAudioUk(),
                    r.getAudioUs(),
                    r.getUserStatus(),
                    StudyTime.toUserLocalFromUtcLdt(r.getDueAt(), userZone)
            ));
        }
        return items;
    }

    private long ceilDiv(long a, long b) {
        if (b <= 0) {
            return 0;
        }
        return (a + b - 1) / b;
    }
}
