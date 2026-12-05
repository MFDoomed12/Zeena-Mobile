
package com.mfdoomed.zeena;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.util.UUID;

public final class ConversationLibrary {

    private final SharedPreferences prefs;
    private JSONObject chats;
    private String active;

    public ConversationLibrary(Context context) {

        prefs = context.getSharedPreferences(
            "zeena_library", Context.MODE_PRIVATE
        );

        try {
            chats = new JSONObject(
                prefs.getString("chats","{}")
            );
        } catch(Exception e) {
            chats = new JSONObject();
        }

        active = prefs.getString("active","");

        if(chats.length() == 0) {

            JSONArray legacy;

            try {
                legacy = new JSONArray(
                    context.getSharedPreferences(
                        "zeena", Context.MODE_PRIVATE
                    ).getString("history","[]")
                );
            } catch(Exception e) {
                legacy = new JSONArray();
            }

            create();

            if(legacy.length() > 0) {
                save(legacy);
            }

        } else if(!chats.has(active)) {
            active = chats.keys().next();
            persist();
        }
    }

    private void persist() {
        prefs.edit()
            .putString("chats",chats.toString())
            .putString("active",active)
            .apply();
    }

    public String active() {
        return active;
    }

    public JSONObject all() {
        return chats;
    }

    public JSONArray history() {
        JSONObject item = chats.optJSONObject(active);

        if(item == null) return new JSONArray();

        JSONArray h = item.optJSONArray("history");
        return h == null ? new JSONArray() : h;
    }

    public void create() {
        try {
            active = UUID.randomUUID().toString();

            chats.put(active,new JSONObject()
                .put("title","New conversation")
                .put("updated",System.currentTimeMillis())
                .put("history",new JSONArray()));

            persist();
        } catch(JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    public void save(JSONArray history) {
        try {
            JSONObject item = chats.getJSONObject(active);

            item.put("history",history);
            item.put("updated",System.currentTimeMillis());

            if(item.optString("title")
                .equals("New conversation")) {

                for(int i=0;i<history.length();i++) {

                    JSONObject m = history.optJSONObject(i);

                    if(m != null &&
                        m.optString("role").equals("user")) {

                        String title = m.optString("content")
                            .replaceAll("\\s+"," ").trim();

                        if(title.length()>45) {
                            title=title.substring(0,45)+"...";
                        }

                        if(!title.isEmpty()) {
                            item.put("title",title);
                        }

                        break;
                    }
                }
            }

            persist();

        } catch(JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    public void open(String id) {
        if(chats.has(id)) {
            active=id;
            persist();
        }
    }

    public void rename(String id,String title) {
        try {
            JSONObject item=chats.optJSONObject(id);

            if(item!=null && !title.trim().isEmpty()) {
                item.put("title",title.trim());
                persist();
            }
        } catch(JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    public void delete(String id) {

        chats.remove(id);

        if(chats.length()==0) {
            create();
        } else if(id.equals(active)) {
            active=chats.keys().next();
        }

        persist();
    }
}
