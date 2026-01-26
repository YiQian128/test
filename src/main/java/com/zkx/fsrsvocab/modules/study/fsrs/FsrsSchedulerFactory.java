package com.zkx.fsrsvocab.modules.study.fsrs;

import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import io.github.openspacedrepetition.Scheduler;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
/**
 * FsrsSchedulerFactory：study 模块的业务服务。
 * <p>
 * 负责封装业务规则、事务一致性、与 Mapper 交互，以及跨模块约束（如学习批次锁）。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/fsrs/FsrsSchedulerFactory.java`
 */


@Component
public class FsrsSchedulerFactory {


    private static final double DEFAULT_DESIRED_RETENTION = 0.90;
    private static final int DEFAULT_MAX_INTERVAL_DAYS = 3650;
    private static final boolean DEFAULT_FUZZ_ENABLED = true;

    private static final String DEFAULT_LEARNING_STEPS = "10m,30m";
    private static final String DEFAULT_RELEARNING_STEPS = "10m";
    /**
     * build：执行业务操作（study）。
     */


    public Scheduler build(UserSettings settings) {
        double desiredRetention = resolveDesiredRetention(settings);
        int maxInterval = resolveMaxIntervalDays(settings);
        boolean fuzz = resolveFuzzEnabled(settings);

        Duration[] learningSteps = FsrsStepParser.parseSteps(resolveLearningSteps(settings));
        Duration[] relearningSteps = FsrsStepParser.parseSteps(resolveRelearningSteps(settings));


        if (learningSteps.length == 0) {
            learningSteps = FsrsStepParser.parseSteps(DEFAULT_LEARNING_STEPS);
        }
        if (relearningSteps.length == 0) {
            relearningSteps = FsrsStepParser.parseSteps(DEFAULT_RELEARNING_STEPS);
        }


        return Scheduler.builder()
                .desiredRetention(desiredRetention)
                .learningSteps(learningSteps)
                .relearningSteps(relearningSteps)
                .maximumInterval(maxInterval)
                .enableFuzzing(fuzz)
                .build();
    }

    private double resolveDesiredRetention(UserSettings s) {
        if (s == null) {
            return DEFAULT_DESIRED_RETENTION;
        }
        BigDecimal v = s.getFsrsDesiredRetention();
        if (v == null) {
            return DEFAULT_DESIRED_RETENTION;
        }
        return v.doubleValue();
    }

    private int resolveMaxIntervalDays(UserSettings s) {
        if (s == null || s.getFsrsMaxIntervalDays() == null) {
            return DEFAULT_MAX_INTERVAL_DAYS;
        }
        int v = s.getFsrsMaxIntervalDays();

        if (v < 1) {
            return DEFAULT_MAX_INTERVAL_DAYS;
        }
        return v;
    }

    private boolean resolveFuzzEnabled(UserSettings s) {
        if (s == null || s.getFsrsFuzzEnabled() == null) {
            return DEFAULT_FUZZ_ENABLED;
        }
        return s.getFsrsFuzzEnabled() != 0;
    }

    private String resolveLearningSteps(UserSettings s) {
        if (s == null) {
            return DEFAULT_LEARNING_STEPS;
        }
        String steps = s.getLearningSteps();
        if (steps == null || steps.trim().isEmpty()) {
            return DEFAULT_LEARNING_STEPS;
        }
        return steps.trim();
    }

    private String resolveRelearningSteps(UserSettings s) {
        if (s == null) {
            return DEFAULT_RELEARNING_STEPS;
        }
        String steps = s.getRelearningSteps();
        if (steps == null || steps.trim().isEmpty()) {
            return DEFAULT_RELEARNING_STEPS;
        }
        return steps.trim();
    }
}
