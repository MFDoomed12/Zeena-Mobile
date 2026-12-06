package com.mfdoomed.zeena;

import org.json.JSONArray;
import org.json.JSONObject;

public final class PromptBuilder {

    private PromptBuilder() {}

    private static String clean(String text) {
        return text
            .replace("<|im_start|>", "")
            .replace("<|im_end|>", "")
            .replace("<|endoftext|>", "");
    }

    private static void message(
        StringBuilder prompt,
        String role,
        String content
    ) {
        prompt.append("<|im_start|>")
              .append(role)
              .append("\n")
              .append(clean(content))
              .append("<|im_end|>\n");
    }

    public static String build(
        JSONArray history,
        String question,
        int historyLimit) {return build(history,question,historyLimit,"Be precise and concise. ");}
    public static String build(JSONArray history,String question,int historyLimit,String personality) {
        StringBuilder prompt = new StringBuilder();

        message(prompt, "system",
            "You are Zeena, a "
            + "helpful personal AI assistant "
            + "developed by MFdoomed. "
            + "Answer the exact question asked. "
            + "Be natural and accurate. " + personality
            + "Do not invent facts or capabilities. "
            + "Admit uncertainty when necessary. "
            + "Respect explicit user corrections. "
            + "Do not add unrelated calculations. "
            + "You run locally without internet access. "
            + "Current device date and time: "
            + Intelligence.awareness()
        );

        int start = Math.max(
            0, history.length() - historyLimit
        );

        for (int i = start; i < history.length(); i++) {
            JSONObject item = history.optJSONObject(i);

            if (item == null) continue;

            String role = item.optString("role");
            String content = item.optString("content");

            if (!role.equals("user")
                && !role.equals("assistant")) continue;

            int budget=historyLimit<=2?900:600;

            if(content.length()>budget){
                content=content.substring(0,budget/2)
                    +" ... "+
                    content.substring(
                        content.length()-budget/2
                    );
            }

            message(prompt, role, content);
        }

        message(prompt, "user", question + " /no_think");

        prompt.append("<|im_start|>assistant\n")
              .append("<think>\n\n</think>\n\n");

        return prompt.toString();
    }
}
