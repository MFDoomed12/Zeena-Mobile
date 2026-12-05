package com.mfdoomed.zeena;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;

public final class Appearance {

    public static final String[] NAMES = {
        "Amethyst", "Crimson", "Ocean",
        "Emerald", "Rose", "Amber",
        "Obsidian", "Ice"
    };

    public static final String[] COLORS = {
        "#A855F7", "#EF4444", "#38BDF8",
        "#10B981", "#EC4899", "#F59E0B",
        "#252525", "#E2E8F0"
    };

    private final SharedPreferences prefs;
    private boolean safeMode;
    public boolean safeMode(){return safeMode;}
    public void safeMode(boolean value){safeMode=value;}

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
        if(collection()==3) return Color.parseColor(COLORS[selected()]);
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

    public int performance() {
        return Math.max(0,Math.min(2,
            prefs.getInt("performance",1)));
    }

    public void performance(int value) {
        prefs.edit().putInt("performance",
            Math.max(0,Math.min(2,value))).apply();
    }

    public int writingSpeed(){return Math.max(0,Math.min(3,prefs.getInt("writing_speed",2)));}
    public void writingSpeed(int v){prefs.edit().putInt("writing_speed",v).apply();}

    public boolean motion() {
        return !safeMode && prefs.getBoolean("motion", true);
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




    public boolean auroraMotion() {
        return prefs.getBoolean("aurora_motion",true);
    }

    public void auroraMotion(boolean value) {
        prefs.edit().putBoolean(
            "aurora_motion",value).apply();
    }

    public int particles() {
        return Math.max(0,Math.min(80,
            prefs.getInt("particles",35)));
    }

    public void particles(int value) {
        prefs.edit().putInt("particles",
            Math.max(0,Math.min(80,value))).apply();
    }

    public int auroraIntensity() {
        return Math.max(0,Math.min(100,
            prefs.getInt("aurora_intensity",35)));
    }

    public void auroraIntensity(int value) {
        prefs.edit().putInt("aurora_intensity",
            Math.max(0,Math.min(100,value))).apply();
    }

    public int auroraSpeed() {
        return Math.max(0,Math.min(100,
            prefs.getInt("aurora_speed",50)));
    }

    public void auroraSpeed(int value) {
        prefs.edit().putInt("aurora_speed",
            Math.max(0,Math.min(100,value))).apply();
    }

    public int frost() {
        return prefs.getInt("frost",35);
    }

    public void frost(int value) {
        prefs.edit().putInt("frost",
            Math.max(0,Math.min(100,value))).apply();
    }

    public int collection() { return Math.max(0,Math.min(3,prefs.getInt("eden_collection",0))); }
    public void collection(int v) { SharedPreferences.Editor e=prefs.edit().putInt("eden_collection",v); if(v==3) e.remove("custom_accent"); e.apply(); }
    public int variant() { return Math.max(-1,Math.min(7,prefs.getInt("eden_variant",-1))); }
    public void variant(int v) { prefs.edit().putInt("eden_variant",v).apply(); }
    public int natureOpacity() { return Math.max(0,Math.min(100,prefs.getInt("eden_opacity",55))); }
    public void natureOpacity(int v) { prefs.edit().putInt("eden_opacity",v).apply(); }
    public boolean natureStartup() { return prefs.getBoolean("eden_startup",true); }
    public void natureStartup(boolean v) { prefs.edit().putBoolean("eden_startup",v).apply(); }
    public int eyeOpacity(){return Math.max(0,Math.min(100,prefs.getInt("eye_opacity",65)));}
    public void eyeOpacity(int v){prefs.edit().putInt("eye_opacity",v).apply();}
    public int outlineOpacity(){return prefs.getInt("outline_opacity",15);}
    public void outlineOpacity(int v){prefs.edit().putInt("outline_opacity",v).apply();}
    public int outlineGlow(){return prefs.getInt("outline_glow",40);}
    public void outlineGlow(int v){prefs.edit().putInt("outline_glow",v).apply();}
    public int outlinePosition(){return prefs.getInt("outline_position",2);}
    public void outlinePosition(int v){prefs.edit().putInt("outline_position",v).apply();}
    public boolean outlineBreathing(){return prefs.getBoolean("outline_breathing",true);}
    public void outlineBreathing(boolean v){prefs.edit().putBoolean("outline_breathing",v).apply();}
    public int demon() { return selected(); }
    public void demon(int v) { select(Math.max(0,Math.min(7,v))); collection(3); }
    public String edition() { return collection()==3?"DEMON SLAYER EDITION":collection()==1?"NATURE EDITION":"PERSONAL INTELLIGENCE"; }
    public int natureVariant() { return variant()<0?selected():variant(); }
    public int surface() {
        return selected()==6 ? Color.BLACK : Color.rgb(10,11,13);
    }

    /** Controls remain legible on dark/Obsidian accents; theme identity is unchanged. */
    public int controlAccent() {
        int c=accent();
        return Color.luminance(c)<.12f?mix(c,Color.WHITE,.56f):c;
    }

    public int muted() {
        return mix(Color.rgb(155,158,164),
            accent(),0.10f);
    }

    public GradientDrawable background() {
        return new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[] {
                mix(surface(),accent(),0.10f),
                surface(),
                mix(surface(),accent(),0.05f)
            }
        );
    }

    private int translucent(int color,int alpha) {
        return Color.argb(alpha,
            Color.red(color),
            Color.green(color),
            Color.blue(color));
    }

    public GradientDrawable glass(
        float radius,int stroke,boolean active
    ) {
        float f = Math.max(0f,Math.min(1f,frost()/100f));

        int top = mix(
            Color.rgb(48,50,54),
            accent(),active ? 0.22f : 0.055f
        );

        int bottom = mix(
            Color.rgb(19,21,25),
            accent(),active ? 0.10f : 0.025f
        );

        GradientDrawable d = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[] {
                translucent(mix(top,Color.WHITE,.065f),(int)(125+f*115)),
                translucent(top,(int)(125+f*115)),
                translucent(bottom,(int)(85+f*135))
            }
        );

        d.setCornerRadius(radius);

        d.setStroke(Math.max(1,stroke),
            active
                ? translucent(controlAccent(),108)
                : translucent(mix(controlAccent(),Color.WHITE,.72f),39));

        return d;
    }

    public GradientDrawable orb() {
        GradientDrawable d = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[] {
                mix(accent(),Color.WHITE,0.65f),
                accent(),
                mix(accent(),Color.BLACK,0.80f)
            }
        );

        d.setShape(GradientDrawable.OVAL);
        return d;
    }
}
