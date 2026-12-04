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
import android.content.Intent;
import android.net.Uri;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

public class MainActivity extends Activity {

    private static final int PICK_MODEL = 601;
    private boolean engineReady = false;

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

        reconnect = button("Import model");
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
            "ZEENA MOBILE V0.6 ALPHA 3 | MFdoomed",10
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

        reconnect.setOnClickListener(v -> {
            if (busy) return;
            if (ModelManager.exists(this)) {
                checkEngine();
            } else {
                selectModel();
            }
        });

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

    private void selectModel() {
        if (busy) return;

        Intent intent = new Intent(
            Intent.ACTION_OPEN_DOCUMENT
        );

        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");

        try {
            startActivityForResult(intent, PICK_MODEL);
        } catch (Exception e) {
            status.setText("Unable to open file picker");
        }
    }

    @Override
    protected void onActivityResult(
        int requestCode, int resultCode, Intent data
    ) {
        super.onActivityResult(
            requestCode, resultCode, data
        );

        if (requestCode != PICK_MODEL
            || resultCode != RESULT_OK
            || data == null
            || data.getData() == null
            || busy) return;

        Uri uri = data.getData();

        busy = true;
        engineReady = false;

        send.setEnabled(false);
        reconnect.setEnabled(false);
        clear.setEnabled(false);

        status.setText("Importing AI model... 0%");

        worker.execute(() -> {
            try {
                ModelManager.importModel(
                    getApplicationContext(),
                    uri,
                    percent -> runOnUiThread(() -> {
                        if (!isDestroyed()) {
                            status.setText(
                                "Importing AI model... "
                                + percent + "%"
                            );
                        }
                    })
                );

                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    busy = false;
                    checkEngine();
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (isDestroyed()) return;

                    status.setText("Model import failed");

                    bubble(
                        "Import error: " + e.getMessage(),
                        false
                    );

                    finishRequest();
                });
            }
        });
    }

    private void checkEngine() {
        if (busy) return;

        if (!ModelManager.exists(this)) {
            engineReady = false;

            status.setText(
                "Offline setup - Import AI model"
            );

            reconnect.setText("Import model");
            finishRequest();
            return;
        }

        busy = true;
        engineReady = false;

        send.setEnabled(false);
        reconnect.setEnabled(false);
        clear.setEnabled(false);

        status.setText("Starting native AI engine...");

        worker.execute(() -> {
            long started =
                SystemClock.elapsedRealtime();

            try {
                StandaloneEngine.start(
                    getApplicationContext()
                );

                runOnUiThread(() -> {
                    if (!isDestroyed()) {
                        status.setText(
                            "Running AI self-test..."
                        );
                    }
                });

                String test = StandaloneEngine.selfTest();

                double seconds =
                    (SystemClock.elapsedRealtime()
                    - started) / 1000.0;

                runOnUiThread(() -> {
                    if (isDestroyed()) return;

                    engineReady = true;

                    reconnect.setText("Engine test");

                    status.setText(String.format(
                        java.util.Locale.UK,
                        "Standalone AI - Ready | %.2fs",
                        seconds
                    ));

                    if (!test.trim().equalsIgnoreCase(
                            "ZEENA READY")) {
                        bubble(
                            "Engine loaded. Self-test "
                            + "returned: " + test,
                            false
                        );
                    }

                    finishRequest();
                });

            } catch (Exception | LinkageError e) {
                runOnUiThread(() -> {
                    if (isDestroyed()) return;

                    engineReady = false;
                    reconnect.setText("Retry engine");
                    status.setText("Engine startup failed");

                    bubble(
                        e.getClass().getSimpleName()
                        + ": " + e.getMessage(),
                        false
                    );

                    finishRequest();
                });
            }
        });
    }

    private void submit() {
        String value=input.getText().toString().trim();
        if(value.isEmpty()||busy)return;

        if (!engineReady
            && Intelligence.answer(this, value) == null) {
            status.setText(
                "Import or initialise the AI model first"
            );
            return;
        }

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
                String answer =
                    StandaloneEngine.respond(
                        history, value
                    );

                if (answer == null
                    || answer.trim().isEmpty()) {
                    throw new IllegalStateException(
                        "Empty AI response"
                    );
                }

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
                        "Standalone AI | Response %.2fs",seconds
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

                    status.setText("Native inference error");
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
        worker.shutdown();
        super.onDestroy();
    }
}
