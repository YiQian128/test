package com.zkx.fsrsvocab.modules.study.fsrs;

import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import lombok.extern.slf4j.Slf4j;
import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.Rating;
import io.github.openspacedrepetition.Scheduler;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Instant;
/**
 * FsrsEngine：FSRS 调度引擎适配层（M4）。
 * <p>
 * 作用：
 * <ul>
 *   <li>把项目的“评分（again/hard/good/easy）+ 学习步配置”转换为 FSRS 的调度输入。</li>
 *   <li>统一处理 fsrs_state JSON 的解析/序列化，避免业务层直接操作算法内部结构。</li>
 *   <li>输出 next status、next due、以及更新后的 fsrs_state。</li>
 * </ul>
 * <p>
 * 说明：算法实现来自 Maven 依赖（java-fsrs），此处仅做调用与适配，不在业务层复制算法逻辑。
 */


@Slf4j
@Component
public class FsrsEngine {

    private final FsrsSchedulerFactory schedulerFactory;

    public FsrsEngine(FsrsSchedulerFactory schedulerFactory) {
        this.schedulerFactory = schedulerFactory;
    }
    /**
     * newCard：执行业务操作（study）。
     */


    public Card newCard() {
        return Card.builder().build();
    }
    /**
     * restoreCard：执行业务操作（study）。
     */


    public Card restoreCard(String fsrsStateJson) {
    if (!StringUtils.hasText(fsrsStateJson)) {
        return newCard();
    }
    try {
        return Card.fromJson(fsrsStateJson);
    } catch (Exception e) {
        String sample = fsrsStateJson.length() > 200 ? fsrsStateJson.substring(0, 200) + "..." : fsrsStateJson;
        log.warn("FSRS state json parse failed. sample={}", sample, e);
        throw BizException.of(ErrorCode.FSRS_STATE_CORRUPTED);
    }
}
    /**
     * review：执行业务操作（study）。
     * <p>可能写入数据库；应在事务内保证一致性。
     */


    public CardAndReviewLog review(UserSettings settings, Card card, int grade) {
        Rating rating = toRating(grade);
        Scheduler scheduler = schedulerFactory.build(settings);
        return scheduler.reviewCard(card, rating);
    }
    /**
     * review：执行业务操作（study）。
     * <p>可能写入数据库；应在事务内保证一致性。
     */


    public CardAndReviewLog review(UserSettings settings, Card card, int grade, Instant reviewAt, Integer reviewDurationMs) {
        Rating rating = toRating(grade);
        Scheduler scheduler = schedulerFactory.build(settings);
        return scheduler.reviewCard(card, rating, reviewAt, reviewDurationMs);
    }
    /**
     * retrievability：执行业务操作（study）。
     */


    public double retrievability(UserSettings settings, Card card) {
        Scheduler scheduler = schedulerFactory.build(settings);
        return scheduler.getCardRetrievability(card);
    }

    private Rating toRating(int grade) {
        return switch (grade) {
            case 1 -> Rating.AGAIN;
            case 2 -> Rating.HARD;
            case 3 -> Rating.GOOD;
            case 4 -> Rating.EASY;
            default -> throw BizException.of(ErrorCode.PARAM_ERROR);
        };
    }
}
