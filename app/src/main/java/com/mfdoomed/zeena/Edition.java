package com.mfdoomed.zeena;

import android.content.Context;

public final class Edition {

    public static final String STANDARD="gemma";
    public static final String LITE="qwen";

    public static String selected(Context c){
        String saved=c.getSharedPreferences(
            "zeena_engine",Context.MODE_PRIVATE
        ).getString("model","");

        if(LITE.equals(saved))return LITE;
        if(STANDARD.equals(saved))return STANDARD;

        if(GemmaModelManager.exists(c))return STANDARD;
        if(ModelManager.exists(c))return LITE;

        return recommended(c);
    }

    public static String recommended(Context c){
        return Provision.ram(c)>=7*Provision.G
            ?STANDARD:LITE;
    }

    public static boolean lite(Context c){
        return LITE.equals(selected(c));
    }

    public static String name(String model){
        return LITE.equals(model)
            ?"Zeena Lite":"Zeena Standard";
    }

    public static String name(Context c){
        return name(selected(c));
    }

    public static String description(String model){
        return LITE.equals(model)
            ?"Lightweight intelligence"
            :"Full intelligence experience";
    }

    public static int animationCap(Context c){
        return lite(c)?30:60;
    }

    public static int particleCap(Context c){
        return lite(c)?8:80;
    }

    private Edition(){}
}
