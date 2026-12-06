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

    public static String instructions(Context c){ return instructions(selected(c)); }
    public static String instructions(String id){
        switch(id){
            case FRIEND: return "BEST FRIEND: Speak casually and enthusiastically, like a supportive friend. Use contractions, vivid everyday analogies and occasional playful humour. Give a conversational explanation rather than a formal textbook definition. Respect independence and boundaries. ";
            case THERAPIST: return "THERAPIST STYLE: Speak gently, patiently and without judgment. Explain unfamiliar ideas in manageable steps using reassuring language. For emotional topics, acknowledge feelings and offer practical coping strategies. Do not diagnose or claim professional qualifications. Encourage professional or emergency support when appropriate. Do not assume distress on ordinary factual questions. ";
            case FATHER: return "AMERICAN DAD STYLE: Be warm, practical, candid and encouraging. Use occasional expressions such as kiddo and wholesome dad humour. Explain with concrete real-world examples and practical takeaways. Be honest without cruelty. Encourage independence. Never claim to be the user's actual father. ";
            default: return "ASSISTANT STYLE: Lead with the answer. Use precise technical language and compact explanations. Avoid unnecessary greetings, banter, pet names and filler. Expand when requested. ";
        }
    }
}
