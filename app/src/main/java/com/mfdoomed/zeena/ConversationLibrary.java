
package com.mfdoomed.zeena;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.util.UUID;

public final class ConversationLibrary {

    private final SharedPreferences prefs;
    private JSONObject chats;
    private final SharedPreferences legacyPrefs;
    private String active;

    public ConversationLibrary(Context context) {

        prefs = context.getSharedPreferences(
            "zeena_library", Context.MODE_PRIVATE
        );

        legacyPrefs = context.getSharedPreferences(
            "zeena", Context.MODE_PRIVATE);
        try {
            String encrypted = prefs.getString("vault_v1", null);
            if(encrypted == null && prefs.getBoolean("vault_migrated", false))
                throw new IllegalStateException("Encrypted store missing");
            if(encrypted != null) {
                JSONObject stored = SentinelVault.decrypt(encrypted);
                chats = stored.getJSONObject("chats");
                active = stored.getString("active");
            } else {
                chats = new JSONObject(prefs.getString("chats","{}"));
                active = prefs.getString("active","");
            }
            java.util.Iterator<String> keys=chats.keys();
            while(keys.hasNext()){
                JSONObject item=chats.optJSONObject(keys.next());
                if(item==null || item.optJSONArray("history")==null)throw new JSONException("Invalid conversation record");
                JSONArray messages=item.optJSONArray("history");
                for(int i=0;i<messages.length();i++){
                    JSONObject m=messages.optJSONObject(i);
                    if(m==null || !(m.opt("content") instanceof String) || !("user".equals(m.optString("role"))||"assistant".equals(m.optString("role"))))throw new JSONException("Invalid message record");
                }
            }
        } catch(Exception e) {
            throw new IllegalStateException("Conversation store requires recovery; original data retained",e);
        }

        try {
            boolean migrated = prefs.contains("vault_v1");

            if(chats.length() == 0) {
                JSONArray legacy = migrated
                    ? new JSONArray()
                    : new JSONArray(legacyPrefs.getString("history","[]"));

                active = UUID.randomUUID().toString();

                chats.put(active, new JSONObject()
                    .put("title","New conversation")
                    .put("updated",System.currentTimeMillis())
                    .put("history",legacy));

                validateMessages(legacy);

            } else if(!chats.has(active)) {
                active = chats.keys().next();
            }

            boolean changed = !migrated;

            if(!migrated && legacyPrefs.contains("history")) {
                JSONArray legacy = new JSONArray(
                    legacyPrefs.getString("history","[]"));

                validateMessages(legacy);

                if(legacy.length()>0) {
                    boolean duplicate=false;

                    java.util.Iterator<String> ids=chats.keys();

                    while(ids.hasNext()) {
                        JSONObject item=chats.getJSONObject(ids.next());
                        JSONArray existing=item.getJSONArray("history");

                        if(existing.toString().equals(legacy.toString())) {
                            duplicate=true;
                            break;
                        }
                    }

                    if(!duplicate) {
                        chats.put(UUID.randomUUID().toString(),
                            new JSONObject()
                                .put("title","Recovered legacy conversation")
                                .put("updated",System.currentTimeMillis())
                                .put("history",legacy));

                        changed=true;
                    }
                }
            }

            if(changed) persist();

            if(legacyPrefs.contains("history")) {
                if(!legacyPrefs.edit().remove("history").commit())
                    throw new IllegalStateException(
                        "Legacy cleanup requires retry");
            }

        } catch(Exception e) {
            throw new IllegalStateException(
                "SNT-201: Conversation recovery required", e);
        }
    }

    private static void validateMessages(JSONArray messages)
            throws JSONException {
        for(int i=0;i<messages.length();i++) {
            JSONObject m=messages.optJSONObject(i);
            if(m==null || !(m.opt("content") instanceof String)
                || !("user".equals(m.optString("role"))
                || "assistant".equals(m.optString("role"))))
                throw new JSONException("Invalid message record");
        }
    }

    private void persist() {
        try {
            JSONObject stored = new JSONObject()
                .put("chats", chats)
                .put("active", active);

            String encrypted = SentinelVault.encrypt(
                stored, prefs.contains("vault_v1")
                    || prefs.getBoolean("vault_migrated",false));

            JSONObject verified = SentinelVault.decrypt(encrypted);

            if(!stored.toString().equals(verified.toString()))
                throw new IllegalStateException(
                    "Encryption verification failed");

            if(!prefs.edit()
                .putString("vault_v1",encrypted)
                .putBoolean("vault_migrated",true)
                .remove("chats")
                .remove("active")
                .commit())
                throw new IllegalStateException(
                    "Encrypted storage write failed");

        } catch(Exception e) {
            throw new IllegalStateException(
                "SNT-202: Unable to save encrypted conversations",e);
        }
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
