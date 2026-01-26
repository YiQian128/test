package com.zkx.fsrsvocab.modules.study.fsrs;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
/**
 * FsrsStepParser：应用基础组件。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/fsrs/FsrsStepParser.java`
 */


public final class FsrsStepParser {

    private static final Pattern TOKEN_PATTERN = Pattern.compile("^(\\d+)([smhdSMHD])$");

    private FsrsStepParser() {
    }


    public static Duration[] parseStepsStrict(String steps) {
        if (steps == null) {
            return new Duration[0];
        }
        String s = steps.trim();
        if (s.isEmpty()) {
            return new Duration[0];
        }

        String[] parts = s.split(",");
        List<Duration> list = new ArrayList<>(parts.length);
        for (String raw : parts) {
            if (raw == null) {
                throw new IllegalArgumentException("steps contains null token");
            }
            String token = raw.trim();
            if (token.isEmpty()) {

                throw new IllegalArgumentException("steps contains empty token");
            }
            Duration d = parseOneStrict(token);
            if (d.isZero() || d.isNegative()) {
                throw new IllegalArgumentException("step duration must be positive: " + token);
            }
            list.add(d);
        }

        return list.toArray(new Duration[0]);
    }


    public static Duration[] parseSteps(String steps) {
        if (steps == null) {
            return new Duration[0];
        }
        String s = steps.trim();
        if (s.isEmpty()) {
            return new Duration[0];
        }

        String[] parts = s.split(",");
        List<Duration> list = new ArrayList<>();
        for (String raw : parts) {
            if (raw == null) {
                continue;
            }
            String p = raw.trim().toLowerCase(Locale.ROOT);
            if (p.isEmpty()) {
                continue;
            }

            Duration d = parseOneLenient(p);
            if (d != null && !d.isZero() && !d.isNegative()) {
                list.add(d);
            }
        }

        return list.toArray(new Duration[0]);
    }

    private static Duration parseOneStrict(String token) {
        String t = token.trim();
        Matcher m = TOKEN_PATTERN.matcher(t);
        if (!m.matches()) {
            throw new IllegalArgumentException("invalid step token: " + token);
        }

        long n;
        try {
            n = Long.parseLong(m.group(1));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid step number: " + token);
        }
        if (n <= 0) {
            throw new IllegalArgumentException("step number must be > 0: " + token);
        }

        char unit = Character.toLowerCase(m.group(2).charAt(0));
        return switch (unit) {
            case 's' -> Duration.ofSeconds(n);
            case 'm' -> Duration.ofMinutes(n);
            case 'h' -> Duration.ofHours(n);
            case 'd' -> Duration.ofDays(n);
            default -> throw new IllegalArgumentException("invalid step unit: " + token);
        };
    }


    private static Duration parseOneLenient(String token) {

        char unit = token.charAt(token.length() - 1);
        String numPart = token.substring(0, token.length() - 1).trim();
        if (numPart.isEmpty()) {
            return null;
        }

        long n;
        try {
            n = Long.parseLong(numPart);
        } catch (NumberFormatException e) {
            return null;
        }

        return switch (unit) {
            case 's' -> Duration.ofSeconds(n);
            case 'm' -> Duration.ofMinutes(n);
            case 'h' -> Duration.ofHours(n);
            case 'd' -> Duration.ofDays(n);
            default -> null;
        };
    }
}
