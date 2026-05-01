package com.tishicigongchang.promptfactory.optimize.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class DefaultPromptPolisher implements PromptPolisher {

    private static final Pattern MULTI_BLANK_LINE = Pattern.compile("\n{3,}");
    private static final Pattern TRAILING_WS_LINE = Pattern.compile("[ \t]+\n");
    private static final Pattern CODE_FENCE_WRAP = Pattern.compile("```[a-z]*\\n([\\s\\S]*?)\\n\\s*```");
    private static final Pattern DUPLICATE_SPACE = Pattern.compile("[ ]{2,}");
    private static final Pattern CHINESE_PUNCT_SPACE = Pattern.compile("([，。！？；：])\\s+");
    private static final Pattern ENGLISH_COMMA_SPACE = Pattern.compile("\\s+,");

    @Override
    public String polish(String rewritten) {
        if (rewritten == null || rewritten.isBlank()) {
            return rewritten;
        }

        String result = rewritten;
        result = MULTI_BLANK_LINE.matcher(result).replaceAll("\n\n");
        result = TRAILING_WS_LINE.matcher(result).replaceAll("\n");
        result = stripOuterCodeFence(result.trim());
        result = removeDuplicateBulletMarkers(result);
        result = normalizeSpacing(result);
        result = addSpacingBeforeSections(result);
        result = stripPreamble(result);
        return result.trim();
    }

    private String stripOuterCodeFence(String text) {
        String trimmed = text.trim();
        var matcher = CODE_FENCE_WRAP.matcher(trimmed);
        if (matcher.matches()) {
            return matcher.group(1).trim();
        }
        if (trimmed.startsWith("```\n") && trimmed.endsWith("\n```")) {
            return trimmed.substring(4, trimmed.length() - 4).trim();
        }
        return text;
    }

    private String addSpacingBeforeSections(String text) {
        String[] lines = text.split("\n");
        List<String> result = new ArrayList<>();
        for (String line : lines) {
            if (line.startsWith("##") && !result.isEmpty()) {
                String last = result.get(result.size() - 1);
                if (!last.isBlank()) {
                    result.add("");
                }
            }
            result.add(line);
        }
        return String.join("\n", result);
    }

    private String stripPreamble(String text) {
        String[] lines = text.split("\n", 2);
        if (lines.length > 1) {
            String firstLine = lines[0].trim().toLowerCase();
            if (firstLine.startsWith("here is") || firstLine.startsWith("here's")
                || firstLine.startsWith("以下是") || firstLine.startsWith("下面是")
                || firstLine.startsWith("sure") || firstLine.startsWith("certainly")
                || firstLine.startsWith("of course")) {
                return lines[1].trim();
            }
        }
        return text;
    }

    private String normalizeSpacing(String text) {
        String result = DUPLICATE_SPACE.matcher(text).replaceAll(" ");
        result = CHINESE_PUNCT_SPACE.matcher(result).replaceAll("$1");
        result = ENGLISH_COMMA_SPACE.matcher(result).replaceAll(",");
        result = result.replace(" ,", ",");
        return result;
    }

    private String removeDuplicateBulletMarkers(String text) {
        return text
            .replaceAll("(?m)^\\s*[-*•]\\s*[-*•]\\s*", "- ")
            .replaceAll("(?m)^\\s*\\d+[.)]\\s*\\d+[.)]\\s*", "1. ");
    }
}
