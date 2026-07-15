package dev.xiaomiband.wechatrelay;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;

final class GroupMatcher {
    private static final Pattern LEADING_COUNT = Pattern.compile(
            "^\\s*[\\[【]\\s*\\d+\\s*条(?:消息)?\\s*[\\]】]\\s*");
    private static final Pattern TRAILING_COUNT = Pattern.compile(
            "\\s*[（(]\\s*\\d+\\s*条(?:消息)?\\s*[）)]\\s*$");

    private GroupMatcher() {
    }

    static Set<String> parseTargets(String raw) {
        Set<String> targets = new LinkedHashSet<>();
        if (raw == null) {
            return targets;
        }
        for (String line : raw.split("\\R")) {
            String target = line.trim();
            if (!target.isEmpty()) {
                targets.add(target);
            }
        }
        return targets;
    }

    static String findMatch(
            Collection<String> targets,
            String title,
            String subText,
            String conversationTitle,
            String text
    ) {
        for (String target : targets) {
            if (isExactGroupField(target, title)
                    || isExactGroupField(target, subText)
                    || isExactGroupField(target, conversationTitle)
                    || hasGroupPrefix(target, title)
                    || hasGroupPrefix(target, text)) {
                return target;
            }
        }
        return null;
    }

    private static boolean isExactGroupField(String target, String value) {
        return target.equals(normalizeCountDecorations(value));
    }

    private static boolean hasGroupPrefix(String target, String value) {
        String normalized = normalizeCountDecorations(value);
        return normalized.startsWith(target + ":") || normalized.startsWith(target + "：");
    }

    private static String normalizeCountDecorations(String value) {
        if (value == null) {
            return "";
        }
        String normalized = LEADING_COUNT.matcher(value.trim()).replaceFirst("");
        return TRAILING_COUNT.matcher(normalized).replaceFirst("").trim();
    }
}
