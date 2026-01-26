package com.zkx.fsrsvocab.modules.study.fsrs;

import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.CardAndReviewLog;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
/**
 * FsrsEngineSmokeTest：自动化测试用例。
 * <p>
 * 用于验证关键业务规则或 FSRS 适配层的行为；测试应可重复执行。
 * <p>源码位置：`src/test/java/com/zkx/fsrsvocab/modules/study/fsrs/FsrsEngineSmokeTest.java`
 */


public class FsrsEngineSmokeTest {

    @Test
    void engine_shouldReviewAndSerializeCard() {
        UserSettings settings = new UserSettings();
        settings.setFsrsDesiredRetention(new BigDecimal("0.90"));
        settings.setFsrsMaxIntervalDays(3650);
        settings.setFsrsFuzzEnabled(1);
        settings.setLearningSteps("1m,10m");
        settings.setRelearningSteps("10m");

        FsrsSchedulerFactory factory = new FsrsSchedulerFactory();
        FsrsEngine engine = new FsrsEngine(factory);

        Card card = engine.newCard();
        CardAndReviewLog result = engine.review(settings, card, 3);

        Assertions.assertNotNull(result);
        Assertions.assertNotNull(result.getCard());

        String json = result.getCard().toJson();
        Assertions.assertNotNull(json);
        Assertions.assertFalse(json.isBlank());

        Card restored = Card.fromJson(json);
        Assertions.assertNotNull(restored);
        Assertions.assertNotNull(restored.getDue());
    }
}
