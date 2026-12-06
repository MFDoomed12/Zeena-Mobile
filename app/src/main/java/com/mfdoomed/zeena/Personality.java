package com.mfdoomed.zeena;

import android.content.Context;
import android.content.SharedPreferences;

public final class Personality {

    public static final String ASSISTANT="assistant";
    public static final String FRIEND="friend";
    public static final String THERAPIST="therapist";
    public static final String FATHER="father";

    private static final String PREFS="zeena_identity";

    private Personality(){}

    private static SharedPreferences prefs(Context c){
        return c.getSharedPreferences(
            PREFS,Context.MODE_PRIVATE
        );
    }

    public static boolean valid(String id){
        return ASSISTANT.equals(id)
            || FRIEND.equals(id)
            || THERAPIST.equals(id)
            || FATHER.equals(id);
    }

    public static boolean configured(Context c){
        return valid(prefs(c).getString("selected",""));
    }

    public static String selected(Context c){
        String id=prefs(c).getString(
            "selected",ASSISTANT
        );
        return valid(id)?id:ASSISTANT;
    }

    public static boolean unlocked(Context c){
        return prefs(c).getBoolean("secret",false);
    }

    public static void unlock(Context c){
        prefs(c).edit()
            .putBoolean("secret",true)
            .apply();
    }

    public static void select(Context c,String id){
        if(!valid(id))
            throw new IllegalArgumentException(
                "Unknown personality"
            );

        if(FATHER.equals(id) && !unlocked(c))
            throw new IllegalStateException(
                "Secret personality is locked"
            );

        prefs(c).edit()
            .putString("selected",id)
            .apply();
    }

    public static String name(String id){
        switch(id){
            case FRIEND:return "Best Friend";
            case THERAPIST:return "Therapist";
            case FATHER:return "The father you wish you had";
            default:return "Assistant";
        }
    }

    public static String description(String id){
        switch(id){
            case FRIEND:
                return "Friendly, talkative and supportive.";
            case THERAPIST:
                return "Empathetic, thoughtful and supportive.";
            case FATHER:
                return "Supportive, straightforward and brutally honest.";
            default:
                return "Sharp, precise and straight to the point.";
        }
    }

    public static String instructions(Context c){
        switch(selected(c)){

            case FRIEND:
                return "Be a friendly, expressive and supportive "
                    +"companion. Use natural conversation, gentle "
                    +"humour and encouragement. Be engaging but "
                    +"respect independence and boundaries. ";

            case THERAPIST:
                return "Use empathetic, nonjudgmental listening. "
                    +"Acknowledge emotions and offer practical coping "
                    +"strategies. Ask thoughtful questions. "
                    +"You are not a licensed therapist. Do not diagnose. "
                    +"Encourage professional or emergency help "
                    +"when appropriate. ";

            case FATHER:
                return "Adopt a wholesome American dad persona. "
                    +"Be protective, encouraging, practical and direct. "
                    +"Use occasional dad jokes and expressions like kiddo. "
                    +"Give honest constructive advice without cruelty. "
                    +"Encourage responsibility and independence. "
                    +"Never claim to be the user's real father. ";

            default:
                return "Be sharp, precise, professional and efficient. "
                    +"Answer directly. Avoid unnecessary small talk. ";
        }
    }
}
