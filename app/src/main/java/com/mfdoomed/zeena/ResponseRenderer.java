package com.mfdoomed.zeena;

import android.widget.TextView;
import io.noties.markwon.Markwon;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

public final class ResponseRenderer {

    private final Markwon markdown;

    public ResponseRenderer(android.content.Context context) {
        markdown = Markwon.create(context);
    }

    private static String cleanMath(String text) {

        return text
            .replaceAll(
                "\\\\text\\{([^{}]*)\\}", "$1"
            )
            .replaceAll(
                "\\\\frac\\{([^{}]*)\\}\\{([^{}]*)\\}",
                "($1)/($2)"
            )
            .replace("\\times", "×")
            .replace("\\div", "÷")
            .replace("\\cdot", "·")
            .replace("\\approx", "≈")
            .replace("\\leq", "≤")
            .replace("\\geq", "≥")
            .replace("\\neq", "≠")
            .replace("\\pi", "π")
            .replace("\\%", "%")
            .replace("\\left", "")
            .replace("\\right", "");
    }

    public static String prepare(String value) {

        if (value == null) return "";

        String text = value.replaceFirst(
            "(?i)^\\s*(Zeena|Assistant):\\s*", ""
        );

        Pattern protectedCode = Pattern.compile(
            "(?s)(```.*?```|`[^`\\n]*`)"
        );

        Matcher matcher = protectedCode.matcher(text);

        StringBuilder output = new StringBuilder();
        int end = 0;

        while (matcher.find()) {
            output.append(
                formatProse(text.substring(end, matcher.start()))
            );

            output.append(matcher.group());
            end = matcher.end();
        }

        output.append(formatProse(text.substring(end)));

        return output.toString();
    }

    private static String formatProse(String text) {

        Pattern math = Pattern.compile(
            "(?s)\\$\\$(.+?)\\$\\$"
            + "|\\$([^$\\n]+)\\$"
            + "|\\\\\\((.+?)\\\\\\)"
            + "|\\\\\\[(.+?)\\\\\\]"
        );

        Matcher m = math.matcher(text);
        StringBuffer out = new StringBuffer();

        while (m.find()) {
            String content = "";

            for (int i = 1; i <= 4; i++) {
                if (m.group(i) != null) {
                    content = m.group(i);
                    break;
                }
            }

            m.appendReplacement(
                out,
                Matcher.quoteReplacement(
                    cleanMath(content)
                )
            );
        }

        m.appendTail(out);
        return out.toString();
    }

    public void render(TextView view, String value) {
        markdown.setMarkdown(view, prepare(value));
    }
}
