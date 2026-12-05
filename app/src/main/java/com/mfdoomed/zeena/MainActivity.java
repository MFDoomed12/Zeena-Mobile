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
    private ResponseRenderer renderer;


    private FrameLayout stage;
    private LinearLayout navigation;
    private LinearLayout navigationList;
    private Button menuButton;
    private TextView footer;
    private ConversationLibrary library;
    private boolean navigationOpen = false;
    private boolean followStream = true;
    private boolean scrollingByCode = false;
    private float swipeStart = 0f;


    private LinearLayout root, chat;
    private Appearance appearance;
    private CrystalSettings settings;
    private ScrollView settingsScroll;
    private LinearLayout composer;
    private LivingGlass orb;
    private TextView title;
    private Button settingsButton;
    private android.animation.ObjectAnimator breathing;
    private boolean settingsOpen = false;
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
        t.setTypeface(
            Typeface.create("sans-serif",Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        t.setTextColor(Color.WHITE);
        return t;
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setTypeface(
            Typeface.create("sans-serif-medium",
                Typeface.NORMAL));

        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(10),0,dp(10),0);
        b.setStateListAnimator(null);

        b.setOnTouchListener((v,event) -> {

            if(!appearance.motion()) return false;

            int action=event.getActionMasked();

            if(action==android.view.MotionEvent.ACTION_DOWN) {

                v.animate().scaleX(0.96f)
                    .scaleY(0.96f)
                    .setDuration(90).start();

            } else if(
                action==android.view.MotionEvent.ACTION_UP ||
                action==android.view.MotionEvent.ACTION_CANCEL
            ) {

                v.animate().scaleX(1f)
                    .scaleY(1f)
                    .setDuration(180).start();
            }

            return false;
        });
        b.setTextColor(Color.WHITE);
        b.setBackground(
            appearance.glass(dp(18),dp(1),false)
        );
        return b;
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        appearance = new Appearance(this);
        renderer = new ResponseRenderer(this);

        getWindow().setStatusBarColor(appearance.surface());
        getWindow().setNavigationBarColor(appearance.surface());

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(new AtmosphericGlass(appearance));
        root.setPadding(dp(14),dp(12),dp(14),dp(8));

        title = text("Zeena",23);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(
            Typeface.create("sans-serif-medium",
                Typeface.NORMAL));
        title.setTextColor(Color.WHITE);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        settingsButton = button("⚙︎");
        settingsButton.setTextSize(23);
        settingsButton.setContentDescription("Settings");

        menuButton = button("☰");
        menuButton.setTextSize(23);
        menuButton.setContentDescription("Open conversations");

        header.addView(menuButton,
            new LinearLayout.LayoutParams(dp(48),dp(48)));

        menuButton.setOnClickListener(v -> openNavigation());

        header.addView(title,
            new LinearLayout.LayoutParams(0,dp(48),1));

        header.addView(settingsButton,
            new LinearLayout.LayoutParams(dp(48),dp(48)));

        root.addView(header);

        status = text("Checking AI engine...",12);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0,dp(8),0,dp(10));
        root.addView(status);

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER);

        reconnect = button("AI model");
        clear = button("+ New chat");

        toolbar.addView(reconnect,
            new LinearLayout.LayoutParams(0,dp(44),1));

        toolbar.addView(clear,
            new LinearLayout.LayoutParams(0,dp(44),1));

        root.addView(toolbar);
        toolbar.setVisibility(View.GONE);

        orb = new LivingGlass(this,appearance);

        orb.invalidate();
        orb.setElevation(0);

        LinearLayout.LayoutParams op =
            new LinearLayout.LayoutParams(dp(82),dp(82));
        op.gravity = Gravity.CENTER;
        op.setMargins(0,dp(2),0,dp(5));
        root.addView(orb,op);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        chat = new LinearLayout(this);
        chat.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(chat);

        root.addView(scroll,
            new LinearLayout.LayoutParams(-1,0,1));

        composer = new LinearLayout(this);
        composer.setGravity(Gravity.CENTER_VERTICAL);
        composer.setPadding(dp(8),dp(5),dp(5),dp(5));
        composer.setBackground(
            appearance.glass(dp(26),dp(1),false)
        );

        input = new EditText(this);
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(appearance.muted());
        input.setHint("Message Zeena...");
        input.setTextSize(16);
        input.setBackgroundColor(Color.TRANSPARENT);
        input.setMaxLines(4);

        composer.addView(input,
            new LinearLayout.LayoutParams(0,-2,1));

        send = button("↑");
        send.setTextSize(24);
        send.setContentDescription("Send message");
        send.setBackground(
            appearance.glass(dp(24),dp(1),true)
        );

        composer.addView(send,
            new LinearLayout.LayoutParams(dp(48),dp(44)));

        root.addView(composer);

        settings = new CrystalSettings(
            this, appearance, this::applyAppearance
        );

        settingsScroll = new ScrollView(this);
        settingsScroll.setFillViewport(true);
        settingsScroll.addView(settings);
        settingsScroll.setVisibility(View.GONE);

        root.addView(settingsScroll,
            new LinearLayout.LayoutParams(-1,0,1));

        settingsButton.setOnClickListener(
            v -> toggleSettings()
        );

        footer = text(
            "ZEENA MOBILE V0.8 ALPHA 4 | MFdoomed",10
        );
        footer.setGravity(Gravity.CENTER);
        footer.setTextColor(appearance.muted());
        footer.setPadding(0,dp(10),0,dp(4));
        root.addView(footer);

        stage = new FrameLayout(this);

        stage.addView(root,
            new FrameLayout.LayoutParams(-1,-1));

        library = new ConversationLibrary(this);

        setContentView(stage);

        scroll.setOnTouchListener((v,event) -> {

            if(event.getAction() ==
                android.view.MotionEvent.ACTION_MOVE) {

                followStream = false;

            } else if(event.getAction() ==
                android.view.MotionEvent.ACTION_UP) {

                scroll.postDelayed(() -> {
                    followStream = nearBottom();
                },180);
            }

            return false;
        });
        applyAppearance();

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


        reconnect.setOnClickListener(
            v -> chooseEngine()
        );

        clear.setOnClickListener(v -> newConversation());

        send.setOnClickListener(v -> submit());

        checkEngine();
    }

    private TextView bubble(String value, boolean user) {
        TextView t=text(value,15);
        if (!user) renderer.render(t, value);
        t.setTextIsSelectable(true);
        t.setPadding(dp(14),dp(10),dp(14),dp(10));
        t.setLineSpacing(dp(3),1f);
        t.setTag(user ? "user" : "assistant");
        t.setBackground(
            appearance.glass(dp(20),dp(1),user)
        );
        t.setMaxWidth((int)(
            getResources().getDisplayMetrics().widthPixels
            * 0.90
        ));

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-2,-2);

        p.gravity=user?Gravity.END:Gravity.START;
        p.setMargins(0,dp(5),0,dp(5));
        chat.addView(t,p);

        followResponse();

        return t;
    }


    private void toggleSettings() {
        settingsOpen = !settingsOpen;

        scroll.setVisibility(
            settingsOpen ? View.GONE : View.VISIBLE
        );

        composer.setVisibility(
            settingsOpen ? View.GONE : View.VISIBLE
        );

        orb.setVisibility(
            settingsOpen ? View.GONE : View.VISIBLE
        );

        settingsScroll.setVisibility(
            settingsOpen ? View.VISIBLE : View.GONE
        );

        settingsButton.setText(
            settingsOpen ? "×" : "⚙︎"
        );

        settingsButton.setContentDescription(
            settingsOpen ? "Close settings" : "Settings"
        );

        if(settingsOpen) {
            settings.rebuild();

            android.view.inputmethod.InputMethodManager im =
                (android.view.inputmethod.InputMethodManager)
                getSystemService(INPUT_METHOD_SERVICE);

            im.hideSoftInputFromWindow(
                input.getWindowToken(),0
            );
        }

        applyAppearance();

        if(appearance.motion()) {
            View target=settingsOpen
                ? settingsScroll : scroll;

            target.setAlpha(0f);
            target.animate()
                .alpha(1f)
                .setDuration(240)
                .start();
        }
    }

    private void applyAppearance() {

        root.setBackground(new AtmosphericGlass(appearance));

        input.setHintTextColor(appearance.muted());
        footer.setTextColor(appearance.muted());

        menuButton.setBackground(
            appearance.glass(dp(20),dp(1),false));

        getWindow().setStatusBarColor(appearance.surface());

        getWindow().setNavigationBarColor(appearance.surface());

        settingsButton.setBackground(
            appearance.glass(dp(24),dp(1),settingsOpen)
        );

        reconnect.setBackground(
            appearance.glass(dp(18),dp(1),false)
        );

        clear.setBackground(
            appearance.glass(dp(18),dp(1),false)
        );

        composer.setBackground(
            appearance.glass(dp(26),dp(1),false)
        );

        send.setBackground(
            appearance.glass(dp(24),dp(1),true)
        );

        orb.invalidate();

        for(int i=0;i<chat.getChildCount();i++) {
            View child=chat.getChildAt(i);

            child.setBackground(
                appearance.glass(
                    dp(20),dp(1),
                    "user".equals(child.getTag())
                )
            );
        }


        if(breathing != null) breathing.cancel();

        orb.setAlpha(1f);
        orb.setScaleX(1f);
        orb.setScaleY(1f);
        orb.running(!settingsOpen);
        orb.invalidate();
    }

    @Override
    public void onBackPressed() {
        if(navigationOpen) {
            closeNavigation();
            return;
        }
        if(settingsOpen) {
            toggleSettings();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {
        if(orb!=null) orb.running(false);
        if(breathing != null) breathing.cancel();
        super.onPause();
    }

    @Override
    protected void onResume() {
        if(orb!=null) orb.running(true);
        super.onResume();
        if(appearance != null && orb != null) {
            applyAppearance();
        }
    }


    private void saveMemory() {
        library.save(history);
    }

    private void restoreMemory() {
        history = library.history();
    }

    private boolean nearBottom() {
        return chat.getHeight() -
            scroll.getHeight() -
            scroll.getScrollY() < dp(100);
    }

    private void followResponse() {
        if(!followStream || navigationOpen) return;

        scroll.post(() -> {
            if(!followStream || isDestroyed()) return;

            scroll.scrollTo(0,Math.max(0,
                chat.getHeight()-scroll.getHeight()));
        });
    }

    private void showConversation() {

        restoreMemory();
        chat.removeAllViews();
        followStream = true;

        if(history.length()==0) {
            bubble("Hey! What shall we do today?",false);
        }

        for(int i=0;i<history.length();i++) {
            JSONObject m=history.optJSONObject(i);

            if(m!=null) {
                bubble(m.optString("content"),
                    m.optString("role").equals("user"));
            }
        }

        followResponse();
    }

    private void newConversation() {
        if(busy) return;

        saveMemory();
        library.create();
        showConversation();
        closeNavigation();
    }

    private void hideKeyboard() {
        android.view.inputmethod.InputMethodManager im =
            (android.view.inputmethod.InputMethodManager)
            getSystemService(INPUT_METHOD_SERVICE);

        View focus = getCurrentFocus();

        if(focus!=null) {
            im.hideSoftInputFromWindow(
                focus.getWindowToken(),0);
        }
    }

    private void openNavigation() {

        if(navigationOpen) return;

        hideKeyboard();
        navigationOpen = true;
        orb.running(false);

        navigation = new LinearLayout(this);
        navigation.setOrientation(LinearLayout.VERTICAL);
        navigation.setPadding(dp(20),dp(18),dp(20),dp(16));
        navigation.setBackground(new AtmosphericGlass(appearance));
        navigation.setClickable(true);

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);

        TextView name = text("Zeena",26);
        name.setTypeface(null,Typeface.BOLD);

        heading.addView(name,
            new LinearLayout.LayoutParams(0,dp(56),1));

        Button close = button("×");
        close.setTextSize(26);

        heading.addView(close,
            new LinearLayout.LayoutParams(dp(52),dp(52)));

        close.setOnClickListener(v -> closeNavigation());
        navigation.addView(heading);

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(16);
        search.setTextColor(Color.WHITE);
        search.setHintTextColor(appearance.muted());
        search.setHint("Search conversations");
        search.setPadding(dp(18),dp(12),dp(18),dp(12));
        search.setBackground(
            appearance.glass(dp(22),dp(1),false));

        navigation.addView(search,
            new LinearLayout.LayoutParams(-1,dp(48)));

        Button fresh = button("+ New chat");
        fresh.setBackground(
            appearance.glass(dp(22),dp(1),true));

        LinearLayout.LayoutParams fp =
            new LinearLayout.LayoutParams(-1,dp(48));

        fp.topMargin=dp(12);
        navigation.addView(fresh,fp);
        fresh.setEnabled(!busy);
        fresh.setOnClickListener(v -> newConversation());

        TextView recent = text("Conversations",14);
        recent.setTextColor(appearance.muted());
        recent.setPadding(0,dp(24),0,dp(12));
        navigation.addView(recent);

        ScrollView listScroll = new ScrollView(this);

        navigationList = new LinearLayout(this);
        navigationList.setOrientation(LinearLayout.VERTICAL);

        listScroll.addView(navigationList);

        navigation.addView(listScroll,
            new LinearLayout.LayoutParams(-1,0,1));

        populateNavigation("");

        search.addTextChangedListener(
            new android.text.TextWatcher() {

                public void beforeTextChanged(
                    CharSequence s,int start,int count,int after) {}

                public void onTextChanged(
                    CharSequence s,int start,int before,int count) {

                    populateNavigation(s.toString());
                }

                public void afterTextChanged(
                    android.text.Editable e) {}
            }
        );

        Button models = button("Intelligence  ·  "
            + EngineRouter.name(this));

        models.setEnabled(!busy);

        models.setOnClickListener(v -> {
            closeNavigation();
            chooseEngine();
        });

        navigation.addView(models,
            new LinearLayout.LayoutParams(-1,dp(50)));

        Button preferences = button("Settings & appearance");

        preferences.setOnClickListener(v -> {
            closeNavigation();
            if(!settingsOpen) toggleSettings();
        });

        navigation.addView(preferences,
            new LinearLayout.LayoutParams(-1,dp(50)));

        TextView version = text(
            "ZEENA MOBILE V0.8 ALPHA 4",11);

        version.setTextColor(appearance.muted());
        version.setGravity(Gravity.CENTER);
        version.setPadding(0,dp(16),0,0);

        navigation.addView(version);

        navigation.setOnTouchListener((v,event) -> {

            if(event.getAction() ==
                android.view.MotionEvent.ACTION_DOWN) {

                swipeStart=event.getX();
                return true;
            }

            if(event.getAction() ==
                android.view.MotionEvent.ACTION_UP) {

                if(event.getX()-swipeStart < -dp(80)) {
                    closeNavigation();
                }

                return true;
            }

            return true;
        });

        stage.addView(navigation,
            new FrameLayout.LayoutParams(-1,-1));

        root.setImportantForAccessibility(
            View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);

        if(appearance.motion()) {

            navigation.setTranslationX(
                -getResources().getDisplayMetrics().widthPixels);

            navigation.animate()
                .translationX(0)
                .setDuration(320)
                .setInterpolator(
                    new android.view.animation.DecelerateInterpolator(1.8f))
                .start();
        }
    }

    private void closeNavigation() {

        if(!navigationOpen) return;

        navigationOpen=false;
        orb.running(!settingsOpen);
        hideKeyboard();

        LinearLayout old=navigation;
        navigation=null;

        root.setImportantForAccessibility(
            View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);

        if(appearance.motion()) {

            old.animate()
                .translationX(
                    -getResources().getDisplayMetrics().widthPixels)
                .setDuration(260)
                .withEndAction(() -> stage.removeView(old))
                .start();

        } else {
            stage.removeView(old);
        }
    }

    private void populateNavigation(String query) {

        navigationList.removeAllViews();

        JSONObject all=library.all();

        java.util.ArrayList<String> ids =
            new java.util.ArrayList<>();

        java.util.Iterator<String> keys=all.keys();

        while(keys.hasNext()) ids.add(keys.next());

        ids.sort((a,b) -> Long.compare(
            all.optJSONObject(b).optLong("updated"),
            all.optJSONObject(a).optLong("updated")
        ));

        for(String id:ids) {

            JSONObject item=all.optJSONObject(id);

            String name=item.optString(
                "title","Conversation");

            if(!name.toLowerCase(java.util.Locale.ROOT)
                .contains(query.toLowerCase(java.util.Locale.ROOT))) {
                continue;
            }

            LinearLayout row=new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);

            row.setBackground(
                appearance.glass(dp(18),dp(1),
                    id.equals(library.active())));

            Button entry=button(name);
            entry.setBackgroundColor(Color.TRANSPARENT);
            entry.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
            entry.setPadding(dp(14),0,dp(6),0);
            entry.setEnabled(!busy);

            row.addView(entry,
                new LinearLayout.LayoutParams(0,dp(48),1));

            entry.setOnClickListener(v -> {

                if(busy) return;

                saveMemory();
                library.open(id);
                showConversation();
                closeNavigation();
            });

            Button more=button("⋯");
            more.setEnabled(!busy);
            more.setBackgroundColor(Color.TRANSPARENT);

            row.addView(more,
                new LinearLayout.LayoutParams(dp(48),dp(48)));

            more.setOnClickListener(v ->
                conversationOptions(id,name));

            LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1,-2);

            lp.bottomMargin=dp(8);

            navigationList.addView(row,lp);
        }
    }

    private void conversationOptions(String id,String name) {

        if(busy) return;

        new android.app.AlertDialog.Builder(this)
            .setTitle(name)
            .setItems(new String[]{"Rename","Delete"},
                (dialog,which) -> {

                    if(which==0) {

                        EditText field=new EditText(this);
                        field.setText(name);
                        field.setSingleLine(true);

                        new android.app.AlertDialog.Builder(this)
                            .setTitle("Rename conversation")
                            .setView(field)
                            .setPositiveButton("Save",(d,w) -> {
                                library.rename(id,
                                    field.getText().toString());

                                populateNavigation("");
                            })
                            .setNegativeButton("Cancel",null)
                            .show();

                    } else {

                        new android.app.AlertDialog.Builder(this)
                            .setTitle("Delete conversation?")
                            .setMessage("This cannot be undone.")
                            .setPositiveButton("Delete",(d,w) -> {

                                boolean wasActive =
                                    id.equals(library.active());

                                library.delete(id);

                                if(wasActive) showConversation();

                                populateNavigation("");
                            })
                            .setNegativeButton("Cancel",null)
                            .show();
                    }
                })
            .show();
    }

    public void chooseEngine() {
        if (busy) return;

        String[] labels = {
            "Gemma 4 E2B",
            "Qwen3 1.7B"
        };

        new android.app.AlertDialog.Builder(this)
            .setTitle("Zeena Intelligence")
            .setItems(labels, (dialog, which) -> {
                EngineRouter.select(
                    this, which == 0 ? "gemma" : "qwen"
                );

                engineReady = false;
                settings.rebuild();

                if (EngineRouter.exists(this)) {
                    checkEngine();
                } else {
                    selectModel();
                }
            })
            .setNeutralButton(
                "Import selected model",
                (dialog, which) -> selectModel()
            )
            .setNegativeButton("Cancel", null)
            .show();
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
                EngineRouter.importModel(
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

        if (!EngineRouter.exists(this)) {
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

        status.setText("Starting " + EngineRouter.name(this) + "...");

        worker.execute(() -> {
            long started =
                SystemClock.elapsedRealtime();

            try {
                EngineRouter.start(
                    getApplicationContext()
                );

                runOnUiThread(() -> {
                    if (!isDestroyed()) {
                        status.setText(
                            "Running AI self-test..."
                        );
                    }
                });

                String test = EngineRouter.selfTest();

                double seconds =
                    (SystemClock.elapsedRealtime()
                    - started) / 1000.0;

                runOnUiThread(() -> {
                    if (isDestroyed()) return;

                    engineReady =
                        test.trim().equalsIgnoreCase(
                            "ZEENA READY"
                        );

                    reconnect.setText("AI model");

                    status.setText(String.format(
                        java.util.Locale.UK,
                        EngineRouter.backend() + " | Ready %.2fs",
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

        followStream=true;
        reply.setTextIsSelectable(false);

        reply.setWidth((int)(
            getResources().getDisplayMetrics().widthPixels
            * 0.90
        ));

        followResponse();

        status.setText("Generating response...");
        orb.thinking(true);
        long start=SystemClock.elapsedRealtime();

        String nativeAnswer =
            Intelligence.answer(this,value);

        if(nativeAnswer != null) {
            renderer.render(reply, nativeAnswer);
            reply.setTextIsSelectable(true);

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
                    EngineRouter.respond(
                        history, value, partial -> {
                        runOnUiThread(() -> {
                            if (isDestroyed()) return;
                            reply.setText(
                                    ResponseRenderer.prepare(partial)
                                );
                            followResponse();
                        });
                    }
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

                    renderer.render(reply, answer);
                    reply.setTextIsSelectable(true);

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
                        EngineRouter.backend() + " | Response %.2fs",seconds
                    ));

                    finishRequest();
                });

            } catch(Exception | LinkageError e) {
                runOnUiThread(() -> {
                    if(isDestroyed())return;

                    reply.setText(
                        "I couldn't complete that response.\n"
                        +e.getClass().getSimpleName()
                        +": "+e.getMessage()
                    );

                    status.setText("AI inference error");
                    finishRequest();
                });
            }
        });
    }

    private void finishRequest() {
        if(orb!=null) orb.thinking(false);
        busy=false;
        send.setEnabled(true);
        reconnect.setEnabled(true);
        clear.setEnabled(true);

        followResponse();
    }

    @Override
    protected void onDestroy() {
        worker.shutdown();
        super.onDestroy();
    }
}
