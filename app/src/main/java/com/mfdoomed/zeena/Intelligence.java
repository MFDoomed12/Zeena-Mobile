package com.mfdoomed.zeena;

import android.content.Context;
import android.os.BatteryManager;
import android.os.Build;
import java.text.SimpleDateFormat;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Intelligence {

    private static final Locale UK = Locale.UK;

    public static String awareness() {
        return new SimpleDateFormat(
            "EEEE, d MMMM yyyy, HH:mm z", UK
        ).format(new Date());
    }

    private static String number(double n) {
        if (!Double.isFinite(n))
            return "Undefined";

        DecimalFormat f = new DecimalFormat(
            "0.##########",
            DecimalFormatSymbols.getInstance(UK)
        );
        return f.format(n);
    }

    public static String answer(Context context, String input) {

        String q = input.toLowerCase(UK)
            .replace("\u2019", "'")
            .replace("what's", "what is")
            .replace("pi", "pi")
            .trim();

        q = q.replaceAll("[?!]+$", "").trim();

        if (q.matches(
            "(what is (today's|the current|the) date|"
            + "what date is it( today)?|"
            + "what day is it( today)?|"
            + "what is today'?s date|"
            + "today'?s date)"
        )) {
            return "Today is " +
                new SimpleDateFormat(
                    "EEEE, d MMMM yyyy", UK
                ).format(new Date()) + ".";
        }

        if (q.matches(
            "(what time is it( now)?|"
            + "what is the (current )?time|"
            + "tell me the time|current time)"
        )) {
            return "It's " +
                new SimpleDateFormat(
                    "HH:mm", UK
                ).format(new Date()) + ".";
        }

        if (q.matches(
            "(what is (my |the )?(phone )?battery"
            + "( percentage| level)?|"
            + "how much battery (do i have|is left)|"
            + "battery percentage|battery level)"
        )) {
            BatteryManager bm = (BatteryManager)
                context.getSystemService(
                    Context.BATTERY_SERVICE
                );

            if (bm == null)
                return "I can't read the battery right now.";

            int level = bm.getIntProperty(
                BatteryManager.BATTERY_PROPERTY_CAPACITY
            );

            if (level < 0 || level > 100)
                return "Battery information is unavailable.";

            return "Your battery is at " + level + "%.";
        }

        if (q.matches(
            "(what phone (am i using|do i have)|"
            + "what device am i using|"
            + "what is my phone model)"
        )) {
            return "Your device identifies itself as "
                + Build.MANUFACTURER + " "
                + Build.MODEL + ".";
        }

        if (q.matches(
            "(what android version am i (on|using)|"
            + "what is my android version)"
        )) {
            return "Your phone is running Android "
                + Build.VERSION.RELEASE + ".";
        }

        String math = q.replaceFirst(
            "^(what is|calculate|work out|solve)\\s+", ""
        ).trim();

        Matcher sqrt = Pattern.compile(
            "^(?:the )?square root of\\s+"
            + "(pi|π|-?\\d+(?:\\.\\d+)?)$"
        ).matcher(math);

        if (sqrt.matches()) {
            String raw = sqrt.group(1);
            double n = raw.equals("pi") || raw.equals("π")
                ? Math.PI : Double.parseDouble(raw);

            if (n < 0)
                return "That has no real square root.";

            return "The square root of " + raw
                + " is approximately "
                + number(Math.sqrt(n)) + ".";
        }

        math = math
            .replace(" multiplied by ", "*")
            .replace(" divided by ", "/")
            .replace(" plus ", "+")
            .replace(" minus ", "-")
            .replace(" times ", "*")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-");

        Matcher basic = Pattern.compile(
            "^(-?\\d+(?:\\.\\d+)?)\\s*"
            + "([+*/-])\\s*"
            + "(-?\\d+(?:\\.\\d+)?)$"
        ).matcher(math);

        if (basic.matches()) {
            double a = Double.parseDouble(basic.group(1));
            double b = Double.parseDouble(basic.group(3));
            String op = basic.group(2);
            double result;

            switch(op) {
                case "+": result = a + b; break;
                case "-": result = a - b; break;
                case "*": result = a * b; break;
                case "/":
                    if (b == 0)
                        return "Division by zero is undefined.";
                    result = a / b;
                    break;
                default: return null;
            }

            if (!Double.isFinite(result))
                return "That result is outside my calculator's range.";

            return number(a) + " " + op + " "
                + number(b) + " = " + number(result) + ".";
        }

        return null;
    }
}
