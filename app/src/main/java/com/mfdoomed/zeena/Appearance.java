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
            prefs.getInt("accent", 7)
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


    public int surface() {
        return mix(Color.rgb(12,12,12), accent(), 0.09f);
    }

    public int muted() {
        return mix(Color.rgb(180,180,180), accent(), 0.18f);
    }

    public GradientDrawable background() {
        return new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[] {
                mix(Color.rgb(17,17,17),accent(),0.18f),
                Color.rgb(9,9,9),
                mix(Color.rgb(15,15,15),accent(),0.12f)
            }
        );
    }

    public GradientDrawable glass(
        float radius, int stroke, boolean active
    ) {
        int tint = accent();
        int base = Color.rgb(30,30,30);

        GradientDrawable d = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[] {
                mix(Color.rgb(63,63,63),tint,
                    active ? 0.45f : 0.13f),
                mix(base,tint,
                    active ? 0.24f : 0.08f),
                mix(Color.rgb(18,18,18),tint,0.05f)
            }
        );

        d.setCornerRadius(radius);
        d.setStroke(stroke,
            active
                ? mix(tint,Color.WHITE,0.25f)
                : Color.argb(65,255,255,255)
        );

        return d;
    }

    public GradientDrawable orb() {
        GradientDrawable d = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[] {
                mix(accent(),Color.WHITE,0.82f),
                accent(),
                mix(accent(),Color.BLACK,0.75f)
            }
        );

        d.setShape(GradientDrawable.OVAL);
        d.setStroke(2,
            mix(accent(),Color.WHITE,0.45f));

        return d;
    }
}
