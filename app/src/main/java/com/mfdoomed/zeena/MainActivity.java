package com.mfdoomed.zeena;

import android.app.Activity;
import android.os.Bundle;
import android.os.SystemClock;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

public class MainActivity extends Activity {

    private static final String BASE =
        "http://127.0.0.1:8080";

    private static final int BG =
        Color.rgb(16,11,29);
    private static final int PURPLE =
        Color.rgb(168,85,247);
    private static final int PANEL =
        Color.rgb(44,32,63);

    private LinearLayout root, chat;
    private ScrollView scroll;
    private TextView status;
    private EditText input;
    private Button send, reconnect, clear;

    private final ExecutorService worker =
        Executors.newSingleThreadExecutor();

    private JSONArray history = new JSONArray();
    private boolean busy = false;

    private int dp(float n) {
        return (int)(n *
            getResources().getDisplayMetrics().density);
    }

    private GradientDrawable shape(
        int color, float radius
    ) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView text(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        return t;
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackground(shape(PANEL,18));
        return b;
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(14),dp(12),dp(14),dp(8));

        TextView title = text("Z E E N A",27);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null,Typeface.BOLD);
        title.setTextColor(Color.rgb(225,195,255));
        root.addView(title);

        status = text("Checking AI engine...",12);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0,dp(8),0,dp(10));
        root.addView(status);

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER);

        reconnect = button("Reconnect");
        clear = button("+ New chat");

        toolbar.addView(reconnect,
            new LinearLayout.LayoutParams(0,dp(44),1));

        toolbar.addView(clear,
            new LinearLayout.LayoutParams(0,dp(44),1));

        root.addView(toolbar);

        View orb = new View(this);
        GradientDrawable glow = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{
                Color.rgb(235,200,255),
                PURPLE,
                Color.rgb(76,29,149)
            }
        );
        glow.setShape(GradientDrawable.OVAL);
        orb.setBackground(glow);
        orb.setElevation(dp(8));

        LinearLayout.LayoutParams op =
            new LinearLayout.LayoutParams(dp(62),dp(62));
        op.gravity = Gravity.CENTER;
        op.setMargins(0,dp(18),0,dp(18));
        root.addView(orb,op);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        chat = new LinearLayout(this);
        chat.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(chat);

        root.addView(scroll,
            new LinearLayout.LayoutParams(-1,0,1));

        LinearLayout composer = new LinearLayout(this);
        composer.setGravity(Gravity.CENTER_VERTICAL);
        composer.setPadding(dp(8),dp(5),dp(5),dp(5));
        composer.setBackground(shape(PANEL,26));

        input = new EditText(this);
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.rgb(170,150,190));
        input.setHint("Talk to Zeena...");
        input.setTextSize(16);
        input.setBackgroundColor(Color.TRANSPARENT);
        input.setMaxLines(4);

        composer.addView(input,
            new LinearLayout.LayoutParams(0,-2,1));

        send = button("Send");
        send.setBackground(shape(PURPLE,24));

        composer.addView(send,
            new LinearLayout.LayoutParams(dp(70),dp(48)));

        root.addView(composer);

        TextView footer = text(
            "ZEENA MOBILE V0.5 | MFdoomed",10
        );
        footer.setGravity(Gravity.CENTER);
        footer.setTextColor(Color.rgb(170,150,190));
        footer.setPadding(0,dp(10),0,dp(4));
        root.addView(footer);

        setContentView(root);

        restoreMemory();

        bubble(
            "Hey! I'm Zeena. What shall we do today?",
            false
        );

        for(int i=0;i<history.length();i++) {
            JSONObject m=history.optJSONObject(i);
            if(m!=null) {
                bubble(m.optString("content"),
                    m.optString("role").equals("user"));
            }
        }

        reconnect.setOnClickListener(v -> checkEngine());

        clear.setOnClickListener(v -> {
            if(busy)return;
            history=new JSONArray();
            saveMemory();
            chat.removeAllViews();
            bubble("Ready for a fresh conversation!",false);
        });

        send.setOnClickListener(v -> submit());

        checkEngine();
    }

    private TextView bubble(String value, boolean user) {
        TextView t=text(value,16);
        t.setPadding(dp(15),dp(12),dp(15),dp(12));
        t.setBackground(shape(
            user ? Color.rgb(99,52,154) : PANEL,20
        ));
        t.setMaxWidth((int)(
            getResources().getDisplayMetrics().widthPixels
            * 0.82
        ));

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-2,-2);

        p.gravity=user?Gravity.END:Gravity.START;
        p.setMargins(0,dp(5),0,dp(5));
        chat.addView(t,p);

        scroll.post(() ->
            scroll.fullScroll(View.FOCUS_DOWN));

        return t;
    }

    private void saveMemory() {
        getSharedPreferences("zeena",MODE_PRIVATE)
            .edit()
            .putString("history",history.toString())
            .apply();
    }

    private void restoreMemory() {
        try {
            history=new JSONArray(
                getSharedPreferences("zeena",MODE_PRIVATE)
                .getString("history","[]")
            );
        } catch(Exception e) {
            history=new JSONArray();
        }
    }

    private String request(String path, JSONObject body)
        throws Exception {

        HttpURLConnection c=(HttpURLConnection)
            new URL(BASE+path).openConnection(
                Proxy.NO_PROXY
            );

        try {
            c.setConnectTimeout(5000);
            c.setReadTimeout(
                body == null ? 5000 : 90000
            );
            c.setUseCaches(false);

            if(body!=null) {
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setRequestProperty(
                    "Content-Type","application/json"
                );

                try(OutputStream out=c.getOutputStream()) {
                    out.write(body.toString().getBytes(
                        StandardCharsets.UTF_8
                    ));
                }
            }

            int code=c.getResponseCode();

            if(code!=200)
                throw new IOException("HTTP "+code);

            try(InputStream in=c.getInputStream();
                ByteArrayOutputStream out=
                    new ByteArrayOutputStream()) {

                byte[] buf=new byte[4096];
                int n;

                while((n=in.read(buf))!=-1)
                    out.write(buf,0,n);

                return out.toString("UTF-8");
            }

        } finally {
            c.disconnect();
        }
    }

    private void checkEngine() {
        if(busy)return;

        reconnect.setEnabled(false);
        status.setText("Checking AI engine...");

        worker.execute(() -> {
            String result;
            try {
                JSONObject health=new JSONObject(
                    request("/health",null)
                );
                result="ok".equals(health.optString("status"))
                    ?"Local AI - Ready"
                    :"Engine not ready";
            } catch(Exception e) {
                result="Engine offline - Start Termux";
            }

            final String message=result;

            runOnUiThread(() -> {
                if(isDestroyed())return;
                if(!busy)status.setText(message);
                reconnect.setEnabled(!busy);
            });
        });
    }

    private void submit() {
        String value=input.getText().toString().trim();
        if(value.isEmpty()||busy)return;

        busy=true;
        send.setEnabled(false);
        reconnect.setEnabled(false);
        clear.setEnabled(false);

        input.setText("");
        bubble(value,true);
        TextView reply=bubble("Thinking...",false);

        status.setText("Generating response...");
        long start=SystemClock.elapsedRealtime();

        String nativeAnswer =
            Intelligence.answer(this,value);

        if(nativeAnswer != null) {
            reply.setText(nativeAnswer);

            try {
                history.put(new JSONObject()
                    .put("role","user")
                    .put("content",value));

                history.put(new JSONObject()
                    .put("role","assistant")
                    .put("content",nativeAnswer));

                saveMemory();
            } catch(Exception ignored) {}

            double seconds =
                (SystemClock.elapsedRealtime()-start)
                /1000.0;

            status.setText(String.format(
                java.util.Locale.UK,
                "Native answer | %.3fs",seconds
            ));

            finishRequest();
            return;
        }

        worker.execute(() -> {
            try {
                JSONArray messages=new JSONArray();

                messages.put(new JSONObject()
                    .put("role","system")
                    .put("content",
                        "You are Zeena, a warm, confident, "
                        +"helpful personal AI assistant "
                        +"developed by MFdoomed. "
                        +"Answer the exact question asked. "
                        +"Be natural, accurate and concise. "
                        +"Do not invent facts or capabilities. "
                        +"Admit uncertainty when necessary. "
                        +"Respect explicit user corrections. "
                        +"Do not add unrelated calculations. "
                        +"You have no live internet access. "
                        +"Current device date and time: "
                        +Intelligence.awareness()
                    ));

                int from=Math.max(0,history.length()-4);

                for(int i=from;i<history.length();i++)
                    messages.put(history.getJSONObject(i));

                messages.put(new JSONObject()
                    .put("role","user")
                    .put("content",value+" /no_think"));

                JSONObject body=new JSONObject()
                    .put("messages",messages)
                    .put("temperature",0.45)
                    .put("max_tokens",128)
                    .put("stream",false)
                    .put("chat_template_kwargs",
                        new JSONObject()
                        .put("enable_thinking",false));

                JSONObject response=new JSONObject(
                    request("/v1/chat/completions",body)
                );

                String answer=response
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content");

                if(answer == null
                    || answer.trim().isEmpty()
                    || answer.trim().equals("null"))
                    throw new IOException("Empty response");

                double seconds=
                    (SystemClock.elapsedRealtime()-start)
                    /1000.0;

                runOnUiThread(() -> {
                    if(isDestroyed())return;

                    reply.setText(answer);

                    try {
                        history.put(new JSONObject()
                            .put("role","user")
                            .put("content",value));

                        history.put(new JSONObject()
                            .put("role","assistant")
                            .put("content",answer));

                        saveMemory();
                    } catch(Exception ignored) {}

                    status.setText(String.format(
                        java.util.Locale.UK,
                        "Ready | Response %.2fs",seconds
                    ));

                    finishRequest();
                });

            } catch(Exception e) {
                runOnUiThread(() -> {
                    if(isDestroyed())return;

                    reply.setText(
                        "I couldn't complete that response.\n"
                        +e.getClass().getSimpleName()
                        +": "+e.getMessage()
                    );

                    status.setText("Connection error");
                    finishRequest();
                });
            }
        });
    }

    private void finishRequest() {
        busy=false;
        send.setEnabled(true);
        reconnect.setEnabled(true);
        clear.setEnabled(true);

        scroll.post(() ->
            scroll.fullScroll(View.FOCUS_DOWN));
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
