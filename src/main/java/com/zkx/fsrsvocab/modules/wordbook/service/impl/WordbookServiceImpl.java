package com.zkx.fsrsvocab.modules.wordbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.constants.Defaults;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.wordbook.dto.SwitchWordbookResp;
import com.zkx.fsrsvocab.modules.wordbook.dto.WordbookItemResp;
import com.zkx.fsrsvocab.modules.wordbook.dto.WordbookWithCountRow;
import com.zkx.fsrsvocab.modules.wordbook.entity.Wordbook;
import com.zkx.fsrsvocab.modules.wordbook.mapper.WordbookMapper;
import com.zkx.fsrsvocab.modules.settings.dto.UpdateUserSettingsReq;
import com.zkx.fsrsvocab.modules.settings.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.wordbook.service.WordbookService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
/**
 * WordbookServiceImpl：词书列表与“切换当前词书”的业务实现（M2/M3）。
 * <p>
 * 关键规则：
 * <ul>
 *   <li>切换词书最终通过 UserSettingsService.update() 写入 current_wordbook_id，从而继承“学习批次锁”。</li>
 *   <li>当存在进行中学习批次（study_group IN_PROGRESS）时，禁止切换词书，避免批次上下文与统计口径错乱。</li>
 *   <li>词书统计（new/review/due）以 user_word_state 为准；若某单词还没有状态行，视为 NEW。</li>
 * </ul>
 */


@Service
@RequiredArgsConstructor
public class WordbookServiceImpl implements WordbookService {

    private final WordbookMapper wordbookMapper;
    private final UserSettingsService userSettingsService;
    /**
     * listWordbooks：执行业务操作（wordbook）。
     */


    @Override
    public List<WordbookItemResp> listWordbooks(Long userId) {


        Long currentWordbookId = Defaults.DEFAULT_WORDBOOK_ID;
        if (userId != null) {
            UserSettings s = userSettingsService.getOrCreateEntity(userId);
            if (s.getCurrentWordbookId() != null) {
                currentWordbookId = s.getCurrentWordbookId();
            }
        }

        List<WordbookWithCountRow> rows = wordbookMapper.selectWordbooksWithCount();
        List<WordbookItemResp> out = new ArrayList<>(rows.size());
        for (WordbookWithCountRow r : rows) {
            boolean current = currentWordbookId != null && currentWordbookId.equals(r.getId());
            out.add(new WordbookItemResp(
                    r.getId(),
                    r.getCode(),
                    r.getName(),
                    r.getLevel(),
                    r.getDescription(),
                    r.getTotalWords() != null ? r.getTotalWords() : 0L,
                    current
            ));
        }
        return out;
    }
    /**
     * switchWordbook：执行业务操作（wordbook）。
     * <p>可能写入数据库；应在事务内保证一致性。
     */


    @Override
    @Transactional
    public SwitchWordbookResp switchWordbook(Long userId, Long wordbookId) {
        if (userId == null) {
            throw BizException.of(ErrorCode.AUTH_UNAUTHORIZED);
        }

        if (wordbookId == null || wordbookId <= 0) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }

        Wordbook wb = wordbookMapper.selectById(wordbookId);
        if (wb == null) {
            throw BizException.of(ErrorCode.WORDBOOK_NOT_FOUND);
        }


        UserSettings s = userSettingsService.getOrCreateEntity(userId);


        if (wordbookId.equals(s.getCurrentWordbookId())) {
            return new SwitchWordbookResp(wordbookId, wb.getName());
        }

        UpdateUserSettingsReq req = new UpdateUserSettingsReq();
        req.setCurrentWordbookId(wordbookId);
        userSettingsService.update(userId, req);

        return new SwitchWordbookResp(wordbookId, wb.getName());
    }
}
