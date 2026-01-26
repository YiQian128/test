package com.zkx.fsrsvocab.modules.study.fsrs;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
/**
 * FsrsStepParserTest：自动化测试用例。
 * <p>
 * 用于验证关键业务规则或 FSRS 适配层的行为；测试应可重复执行。
 * <p>源码位置：`src/test/java/com/zkx/fsrsvocab/modules/study/fsrs/FsrsStepParserTest.java`
 */


public class FsrsStepParserTest {

    @Test
    void parseSteps_shouldHandleCommonFormats() {
        Duration[] steps = FsrsStepParser.parseSteps("10m, 30m,1h");
        Assertions.assertEquals(3, steps.length);
        Assertions.assertEquals(Duration.ofMinutes(10), steps[0]);
        Assertions.assertEquals(Duration.ofMinutes(30), steps[1]);
        Assertions.assertEquals(Duration.ofHours(1), steps[2]);
    }

    @Test
    void parseSteps_shouldReturnEmptyWhenBlank() {
        Assertions.assertEquals(0, FsrsStepParser.parseSteps("").length);
        Assertions.assertEquals(0, FsrsStepParser.parseSteps("   ").length);
        Assertions.assertEquals(0, FsrsStepParser.parseSteps(null).length);
    }

    @Test
    void parseSteps_shouldIgnoreInvalidTokens() {
        Duration[] steps = FsrsStepParser.parseSteps("abc,10x,5m");
        Assertions.assertEquals(1, steps.length);
        Assertions.assertEquals(Duration.ofMinutes(5), steps[0]);
    }
}
