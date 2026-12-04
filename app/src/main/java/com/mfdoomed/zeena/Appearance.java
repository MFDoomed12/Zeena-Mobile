package com.mfdoomed.zeena;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;

public final class Appearance {

    public static final String[] NAMES = {
        "Amethyst", "Crimson", "Ocean",
        "Emerald", "Rose", "Amber",
        "Lavender", "Ice"
    };

    public static final String[] COLORS = {
        "#A855F7", "#EF4444", "#38BDF8",
        "#10B981", "#EC4899", "#F59E0B",
        "#818CF8", "#E2E8F0"
    };

    private final SharedPreferences prefs;

    public Appearance(Context context) {
        prefs = context.getSharedPreferences(
            "zeena_appearance", Context.MODE_PRIVATE
        );
    }

    public int selected() {
        return Math.max(0, Math.min(
            COLORS.length - 1,
            prefs.getInt("accent", 0)
        ));
    }

    public int accent() {
        return Color.parseColor(
            prefs.getString("custom_accent",
                COLORS[selected()])
        );
    }

    public void select(int index) {
        prefs.edit()
            .putInt("accent", index)
            .remove("custom_accent")
            .apply();
    }

    public void custom(String hex) {
        int color = Color.parseColor(hex);
        prefs.edit()
            .putString("custom_accent",
                String.format("#%06X",
                    color & 0xFFFFFF))
            .apply();
    }

    public boolean motion() {
        return prefs.getBoolean("motion", true);
    }

    public void motion(boolean enabled) {
        prefs.edit()
            .putBoolean("motion", enabled)
            .apply();
    }

    public static int mix(int a, int b, float r) {
        r = Math.max(0f, Math.min(1f, r));

        return Color.rgb(
            (int)(Color.red(a)*(1-r)+Color.red(b)*r),
            (int)(Color.green(a)*(1-r)+Color.green(b)*r),
            (int)(Color.blue(a)*(1-r)+Color.blue(b)*r)
        );
    }

    public GradientDrawable background() {
        return new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[] {
                Color.rgb(15,14,22),
                Color.rgb(9,9,15),
                mix(Color.rgb(12,10,20),
                    accent(), 0.10f)
            }
        );
    }

    public GradientDrawable glass(
        float radius, int stroke, boolean active
    ) {
        int base = Color.rgb(28,27,36);

        GradientDrawable d = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[] {
                active
                    ? mix(base,accent(),0.32f)
                    : Color.rgb(57,56,67),
                active
                    ? mix(base,accent(),0.16f)
                    : base,
                Color.rgb(19,18,26)
            }
        );

        d.setCornerRadius(radius);

        d.setStroke(stroke,
            active
                ? mix(base,accent(),0.65f)
                : Color.argb(85,245,245,255)
        );

        return d;
    }

    public GradientDrawable orb() {
        GradientDrawable d = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[] {
                mix(accent(),Color.WHITE,0.65f),
                accent(),
                mix(accent(),Color.BLACK,0.70f)
            }
        );

        d.setShape(GradientDrawable.OVAL);
        return d;
    }
}
