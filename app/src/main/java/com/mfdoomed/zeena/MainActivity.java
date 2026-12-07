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
    private AuroraView aurora;

    private FrameLayout awakening;
    private FrameLayout transitionOverlay;
    private LivingGlass awakeningOrb;
    private TextView awakeningStatus;
    private Button awakeningRetry;
    private Button awakeningContinue;
    private ProgressBar awakeningProgress;
    private Button provisionPause;
    private ScrollView setupPanel;
    private LinearLayout awakeningCentre;
    private volatile boolean provisioning,provisionCancelled;
    private android.content.SharedPreferences setupPrefs(){return getSharedPreferences("zeena_setup",MODE_PRIVATE);}
    private boolean shouldProvision(){return setupPrefs().contains("pending")||!EngineRouter.exists(this);}

    private boolean startupActive=false;
    private boolean focusMode=false;
    private boolean keyboardVisible=false;
    private boolean foreground=true;

    private int safeTop=0;
    private int safeBottom=0;
    private int safeLeft=0;
    private int safeRight=0;
    private int imeBottom=0;

    private final android.graphics.Rect visibleFrame =
        new android.graphics.Rect();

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
    private CrystalIcon mic;
    private Listen listen;
    private boolean recoveryScreen;
    private long requestEpoch;
    private void watchdog(String operation){
        final long epoch=++requestEpoch;
        writingHandler.postDelayed(()->{if(!isDestroyed()&&busy&&epoch==requestEpoch){String message=operation+" is taking longer than expected. If it remains stuck, force stop Zeena in Android app settings and reopen it.";status.setText(message);startupStage(message);if(foreground&&!startupActive)Toast.makeText(this,message,Toast.LENGTH_LONG).show();}},90000);
    }

    private final ExecutorService worker =
        Executors.newSingleThreadExecutor();

    private JSONArray history = new JSONArray();
    private boolean busy = false;
    private boolean scrollPending=false;
    private FluidWriter writing;
    private final android.os.Handler writingHandler=new android.os.Handler(android.os.Looper.getMainLooper());
    private final class FluidWriter implements Runnable {
        final TextView view;
        String target="";
        CharSequence formatted="";
        int shown=0;
        long last=0;
        double credit=0;
        boolean complete=false,scheduled=false,dirty=false;
        Runnable done;
        FluidWriter(TextView v){view=v;}
        void offer(String text){
            if(complete || writing!=this || isDestroyed())return;
            target=text;
            formatted=renderer.preview(text);dirty=true;
            shown=Math.min(shown,formatted.length());
            schedule();
        }
        void finish(String text,Runnable callback){offer(text);complete=true;done=callback;schedule();}
        void schedule(){if(!scheduled){scheduled=true;last=SystemClock.uptimeMillis();view.postOnAnimation(this);}}
        void cancel(){view.removeCallbacks(this);InkReveal.finish(view);scheduled=false;}
        public void run(){
            scheduled=false;
            if(writing!=this || isDestroyed())return;
            long now=SystemClock.uptimeMillis();
            int mode=appearance.writingSpeed();
            double rate=mode==1?90:mode==2?45:22;
            if(complete)rate=Math.max(rate,(formatted.length()-shown)/12.0);
            credit+=Math.min(100,Math.max(1,now-last))*rate/1000.0;last=now;
            int step=(int)credit;credit-=step;
            if(!foreground || !view.isShown() || mode==0 || Velocity.fps(MainActivity.this,appearance)==0)step=formatted.length();
            int end=shown;
            while(step-->0 && end<formatted.length())end+=Character.charCount(Character.codePointAt(formatted,end));
            if(end>shown || (dirty && end>0)){InkReveal.update(view,formatted.subSequence(0,end),appearance,shown==0);shown=end;dirty=false;followResponse();}
            if(complete && shown>=formatted.length()){
                InkReveal.finish(view);renderer.render(view,target);view.setTextIsSelectable(true);
                writing=null;if(done!=null)done.run();return;
            }
            if(shown<formatted.length()){scheduled=true;view.postOnAnimation(this);}
        }
    }
    private final int[] safeLocation=new int[2];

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

        GlassMotion.bind(b,appearance);
        b.setTextColor(Color.WHITE);
        b.setBackground(
            appearance.glass(dp(18),dp(1),false)
        );
        return b;
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        try {
            initialiseZeena(state);
        } catch (Exception | LinkageError error) {
            showGuardianRecovery(error);
        }
    }

    private void initialiseZeena(Bundle state) {
        appearance = new Appearance(this);
        appearance.safeMode(Guardian.recovering());
        renderer = new ResponseRenderer(this);
        configureWindow();

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.TRANSPARENT);
        root.setPadding(dp(14),dp(12),dp(14),dp(8));

        title = text("Zeena",23);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(
            Typeface.create("sans-serif-medium",
                Typeface.NORMAL));
        title.setTypeface(Typeface.create("serif",Typeface.ITALIC));
        title.setTextSize(34);title.setLetterSpacing(.035f);title.setTextColor(appearance.controlAccent());
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        settingsButton = iconButton("settings","Settings");
        settingsButton.setTextSize(23);
        settingsButton.setContentDescription("Settings");

        menuButton = iconButton("menu","Open conversations");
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
        // Technical diagnostics are retained in memory, not displayed in chat.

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

        scroll = new GlassMotion.FadeScroll(this);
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

        listen=new Listen(this,appearance,input,composer,()->busy || startupActive || settingsOpen || navigationOpen || !foreground,this::updateGraphics);
        mic=iconButton("mic","Speak to Zeena");
        mic.setOnClickListener(v->listen.open());
        LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(dp(44),dp(44));
        mp.rightMargin=dp(8);
        composer.addView(mic,mp);
        send = iconButton("send","Send message");
        send.setTextSize(24);
        send.setContentDescription("Send message");
        send.setBackground(
            appearance.glass(dp(24),dp(1),true)
        );

        composer.addView(send,
            new LinearLayout.LayoutParams(dp(48),dp(44)));

        root.addView(composer);
        GlassMotion.material(composer,appearance,26,false);
        input.addTextChangedListener(new android.text.TextWatcher() {
            int lastLines=1;
            public void beforeTextChanged(CharSequence s,int a,int c,int f) {}
            public void onTextChanged(CharSequence s,int a,int b,int c) {
                int lines=input.getLineCount();
                if(c>0 && !busy && !listen.recording() && lines>lastLines && lines>1)GlassMotion.pulse(composer,appearance);lastLines=lines;
            }
            public void afterTextChanged(android.text.Editable e) {}
        });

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
            "ZEENA MOBILE V"+installedVersion()+" | MFdoomed",10
        );
        footer.setGravity(Gravity.CENTER);
        footer.setTextColor(appearance.muted());
        footer.setPadding(0,dp(10),0,dp(4));
        root.addView(footer);

        stage = new FrameLayout(this);

        stage.setBackgroundColor(appearance.surface());

        aurora=new AuroraView(this,appearance);

        stage.addView(aurora,
            new FrameLayout.LayoutParams(-1,-1));

        stage.addView(root,
            new FrameLayout.LayoutParams(-1,-1));

        try {
            library = new ConversationLibrary(this);
        } catch (RuntimeException error) {
            showSecureRecovery();
            return;
        }


        root.setFocusableInTouchMode(true);

        setContentView(stage);

        root.requestFocus();

        installInsets();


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

        reconnect.setOnClickListener(
            v -> chooseEngine()
        );

        clear.setOnClickListener(v -> newConversation());

        send.setOnClickListener(v -> submit());

        showAwakening();
        if(Guardian.recovering()){
            status.setText("Guardian: interrupted operation detected");
            startupFailure("Guardian detected an interrupted operation. Graphics are simplified for this session. Retry intelligence or continue without an AI model.");
        }else if(shouldProvision())showProvision();else if(!Personality.configured(this))showIdentityWelcome();else checkEngine();
    }



    private void showGuardianRecovery(Throwable error) {

        recoveryScreen=true;
        Guardian.crash(this,error);
        String report="V"+installedVersion()+"\n"+Guardian.report(error);

        if(aurora != null) {
            aurora.state(false,false,false,false);
        }

        if(orb != null) orb.running(false);

        if(awakeningOrb != null)
            awakeningOrb.running(false);

        getWindow().setStatusBarColor(
            Color.rgb(10,11,13));

        getWindow().setNavigationBarColor(
            Color.rgb(10,11,13));

        if(android.os.Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(true);
        }

        getWindow().getDecorView()
            .setSystemUiVisibility(0);

        LinearLayout recovery =
            new LinearLayout(this);

        recovery.setOrientation(
            LinearLayout.VERTICAL);

        recovery.setPadding(
            dp(20),dp(24),dp(20),dp(20));

        recovery.setBackgroundColor(
            Color.rgb(10,11,13));

        TextView heading = new TextView(this);

        heading.setText("Zeena Guardian");
        heading.setTextSize(26);
        heading.setTextColor(Color.WHITE);

        recovery.addView(heading);

        TextView message = new TextView(this);

        message.setText(
            "Startup encountered an error. Your original data has not been reset.\nPlease copy the diagnostic report for MFdoomed.");

        message.setTextSize(15);
        message.setTextColor(Color.LTGRAY);
        message.setPadding(0,dp(16),0,dp(16));

        recovery.addView(message);

        Button copy = new Button(this);
        copy.setText("Copy diagnostic report");

        copy.setOnClickListener(v -> {

            android.content.ClipboardManager clipboard =
                (android.content.ClipboardManager)
                getSystemService(CLIPBOARD_SERVICE);

            clipboard.setPrimaryClip(
                android.content.ClipData.newPlainText(
                    "Zeena diagnostic",report));

            Toast.makeText(this,
                "Diagnostic copied",
                Toast.LENGTH_SHORT).show();
        });

        recovery.addView(copy);

        ScrollView reportScroll =
            new ScrollView(this);

        TextView details = new TextView(this);

        details.setText(report);
        details.setTextSize(12);
        details.setTextColor(Color.WHITE);
        details.setTextIsSelectable(true);

        details.setTypeface(
            Typeface.MONOSPACE);

        reportScroll.addView(details);

        recovery.addView(reportScroll,
            new LinearLayout.LayoutParams(-1,0,1));

        setContentView(recovery);
    }

    private CrystalIcon iconButton(
        String symbol,String description
    ) {

        CrystalIcon icon=new CrystalIcon(
            this,appearance,symbol);

        icon.setContentDescription(description);

        icon.setBackground(
            appearance.glass(dp(18),dp(1),false));

        GlassMotion.bind(icon,appearance);

        return icon;
    }

    private void configureWindow() {

        android.view.Window window=getWindow();

        // Initialise the decor view before configuring
        // edge-to-edge window behaviour.
        View decor=window.getDecorView();

        window.addFlags(
            android.view.WindowManager.LayoutParams
                .FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);

        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);

        if(android.os.Build.VERSION.SDK_INT>=29) {
            window.setStatusBarContrastEnforced(false);
            window.setNavigationBarContrastEnforced(false);
        }

        if(android.os.Build.VERSION.SDK_INT>=28) {

            android.view.WindowManager.LayoutParams attrs=
                window.getAttributes();

            attrs.layoutInDisplayCutoutMode=
                android.view.WindowManager.LayoutParams
                    .LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;

            window.setAttributes(attrs);
        }

        if(android.os.Build.VERSION.SDK_INT>=30) {

            window.setDecorFitsSystemWindows(false);

            // Configure system bar appearance only
            // after the decor view is attached.
            Runnable configureBars = () -> {

                if(isDestroyed()) return;

                android.view.WindowInsetsController controller =
                    decor.getWindowInsetsController();

                if(controller != null) {

                    controller.setSystemBarsAppearance(
                        0,
                        android.view.WindowInsetsController
                            .APPEARANCE_LIGHT_STATUS_BARS |
                        android.view.WindowInsetsController
                            .APPEARANCE_LIGHT_NAVIGATION_BARS
                    );
                }
            };

            if(decor.isAttachedToWindow()) {
                configureBars.run();
            } else {
                decor.addOnAttachStateChangeListener(
                    new View.OnAttachStateChangeListener() {

                        @Override
                        public void onViewAttachedToWindow(View v) {
                            v.removeOnAttachStateChangeListener(this);
                            v.post(configureBars);
                        }

                        @Override
                        public void onViewDetachedFromWindow(View v) {}
                    }
                );
            }

        } else {

            window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    private void installInsets() {

        stage.setOnApplyWindowInsetsListener((v,insets) -> {

            if(android.os.Build.VERSION.SDK_INT>=30) {

                android.graphics.Insets bars=
                    insets.getInsets(
                        android.view.WindowInsets.Type.systemBars() |
                        android.view.WindowInsets.Type.displayCutout());

                safeTop=bars.top;
                safeBottom=bars.bottom;
                safeLeft=bars.left;
                safeRight=bars.right;

                keyboardVisible=insets.isVisible(
                    android.view.WindowInsets.Type.ime());

                imeBottom=insets.getInsets(
                    android.view.WindowInsets.Type.ime()).bottom;

            } else {

                safeTop=insets.getStableInsetTop();
                safeBottom=insets.getStableInsetBottom();
                safeLeft=insets.getStableInsetLeft();
                safeRight=insets.getStableInsetRight();

                imeBottom=insets.getSystemWindowInsetBottom();

                keyboardVisible=
                    imeBottom-safeBottom>dp(100);
            }

            updateFocus();
            updateSafeArea();

            return insets;
        });

        if(android.os.Build.VERSION.SDK_INT>=30) {

            stage.setWindowInsetsAnimationCallback(
                new android.view.WindowInsetsAnimation.Callback(
                    android.view.WindowInsetsAnimation.Callback
                        .DISPATCH_MODE_CONTINUE_ON_SUBTREE
                ) {

                    @Override
                    public android.view.WindowInsets onProgress(
                        android.view.WindowInsets insets,
                        java.util.List<
                            android.view.WindowInsetsAnimation
                        > animations
                    ) {

                        imeBottom=insets.getInsets(
                            android.view.WindowInsets.Type.ime()
                        ).bottom;

                        updateSafeArea();

                        return insets;
                    }

                    @Override
                    public void onEnd(
                        android.view.WindowInsetsAnimation a
                    ) {
                        stage.requestApplyInsets();
                        followResponse();
                    }
                });
        }

        stage.getViewTreeObserver()
            .addOnGlobalLayoutListener(() -> {

                if(android.os.Build.VERSION.SDK_INT<30) {

                    stage.getWindowVisibleDisplayFrame(
                        visibleFrame);

                    int hidden=stage.getRootView().getHeight()
                        -visibleFrame.bottom;

                    keyboardVisible=hidden>dp(150);
                    imeBottom=keyboardVisible?hidden:0;

                    updateFocus();
                }

                updateSafeArea();
            });

        input.setOnFocusChangeListener(
            (v,focused) -> updateFocus());

        scroll.addOnLayoutChangeListener(
            (v,l,t,r,b,ol,ot,orr,ob) -> {

                if(b-t!=ob-ot && followStream &&
                    !settingsOpen && !navigationOpen) {

                    followResponse();
                }
            });

        stage.requestApplyInsets();
    }

    private void safePadding(
        View v,int l,int t,int r,int b
    ) {

        if(v==null) return;

        if(v.getPaddingLeft()!=l ||
            v.getPaddingTop()!=t ||
            v.getPaddingRight()!=r ||
            v.getPaddingBottom()!=b) {

            v.setPadding(l,t,r,b);
        }
    }

    private void updateSafeArea() {

        if(stage==null || root==null) return;

        int bottom=Math.max(safeBottom,imeBottom);

        // Account for windows already resized by Android.

        int[] location=safeLocation;
        stage.getLocationOnScreen(location);

        int alreadyExcluded=Math.max(0,
            stage.getRootView().getHeight()
            -location[1]-stage.getHeight());

        bottom=Math.max(0,bottom-alreadyExcluded);

        safePadding(root,
            dp(14)+safeLeft,
            dp(focusMode?4:12)+safeTop,
            dp(14)+safeRight,
            dp(focusMode?4:8)+bottom);

        safePadding(navigation,
            dp(20)+safeLeft,
            dp(18)+safeTop,
            dp(20)+safeRight,
            dp(16)+bottom);

        safePadding(awakening,
            dp(20)+safeLeft,
            safeTop,
            dp(20)+safeRight,
            safeBottom);
    }

    private void updateFocus() {

        if(input==null || orb==null) return;

        boolean next=keyboardVisible &&
            input.hasFocus() &&
            !settingsOpen &&
            !navigationOpen &&
            !startupActive;

        if(next==focusMode) return;

        focusMode=next;

        View[] items={menuButton,settingsButton,footer};
        for(View item:items) GlassMotion.visibility(item,!next,appearance);
        GlassMotion.visibility(orb,!next && !settingsOpen,appearance);

        updateSafeArea();
        updateGraphics();

        followResponse();
    }

    private void updateGraphics() {

        boolean listening=listen!=null && listen.recording();
        if(aurora!=null) {
            aurora.state(
                foreground,busy,
                focusMode || keyboardVisible || settingsOpen || navigationOpen || listening,
                startupActive);
        }

        if(orb!=null) {
            orb.running(
                foreground &&
                !busy && !listening &&
                !focusMode &&
                !settingsOpen &&
                !navigationOpen &&
                !startupActive);
        }

        if(awakeningOrb!=null) {
            awakeningOrb.initialising(busy);
            awakeningOrb.running(
                foreground && startupActive);
        }
    }

    private void showAwakening() {

        if(awakening!=null) return;

        startupActive=true;

        awakening=new FrameLayout(this);

        awakening.setClickable(true);
        awakening.setFocusableInTouchMode(true);

        LinearLayout centre=new LinearLayout(this);awakeningCentre=centre;

        centre.setOrientation(LinearLayout.VERTICAL);
        centre.setGravity(Gravity.CENTER);

        awakeningOrb=new LivingGlass(this,appearance);
        awakeningOrb.startupMode();
        awakeningOrb.thinking(false);
        if(aurora!=null) {
            aurora.startupOrb(awakeningOrb);
            awakeningOrb.addOnLayoutChangeListener((view,l,t,r,b,ol,ot,orr,ob)->{
                if(startupActive && aurora!=null) aurora.invalidate();
            });
        }

        centre.addView(awakeningOrb,
            new LinearLayout.LayoutParams(
                dp(166),dp(166)));

        TextView name=text("Zeena",40);
        name.setTypeface(Typeface.create("serif",Typeface.ITALIC));name.setTextColor(appearance.controlAccent());
        name.setLetterSpacing(.045f);
        name.setGravity(Gravity.CENTER);

        centre.addView(name);

        TextView subtitle=text(
            appearance.edition(),11);

        subtitle.setLetterSpacing(.17f);
        subtitle.setTextColor(appearance.muted());
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0,dp(10),0,dp(24));

        centre.addView(subtitle);

        awakeningProgress=new ProgressBar(
            this,null,
            android.R.attr.progressBarStyleHorizontal);

        awakeningProgress.setIndeterminate(true);

        awakeningProgress.setIndeterminateTintList(
            android.content.res.ColorStateList.valueOf(
                appearance.accent()));

        centre.addView(awakeningProgress,
            new LinearLayout.LayoutParams(
                dp(180),dp(4)));

        awakeningStatus=text(
            "Awakening Zeena...",13);

        awakeningStatus.setGravity(Gravity.CENTER);
        awakeningStatus.setPadding(
            dp(12),dp(18),dp(12),dp(18));

        centre.addView(awakeningStatus);

        provisionPause=button("Pause download");provisionPause.setVisibility(View.GONE);
        provisionPause.setOnClickListener(v->pauseProvision());
        centre.addView(provisionPause,new LinearLayout.LayoutParams(dp(220),dp(46)));
        awakeningRetry=button("Retry intelligence");
        awakeningRetry.setVisibility(View.GONE);

        awakeningRetry.setOnClickListener(v -> {

            awakeningRetry.setVisibility(View.GONE);
            awakeningContinue.setVisibility(View.GONE);
            awakeningProgress.setVisibility(View.VISIBLE);

            startupStage("Retrying intelligence...");
            if(shouldProvision())showProvision();else checkEngine();
        });

        centre.addView(awakeningRetry,
            new LinearLayout.LayoutParams(
                dp(220),dp(46)));

        awakeningContinue=button("Continue to Zeena");
        awakeningContinue.setVisibility(View.GONE);

        awakeningContinue.setOnClickListener(
            v -> dismissAwakening());

        centre.addView(awakeningContinue,
            new LinearLayout.LayoutParams(
                dp(220),dp(46)));

        awakening.addView(centre,
            new FrameLayout.LayoutParams(
                -1,-2,Gravity.CENTER));

        TextView version=text(
            "MFDOOMED  ·  V"+installedVersion(),10);

        version.setGravity(Gravity.CENTER);
        version.setTextColor(appearance.muted());
        version.setPadding(0,0,0,dp(16));

        awakening.addView(version,
            new FrameLayout.LayoutParams(
                -1,-2,Gravity.BOTTOM));

        root.setVisibility(View.INVISIBLE);

        stage.addView(awakening,
            new FrameLayout.LayoutParams(-1,-1));

        awakening.requestFocus();

        updateSafeArea();
        updateGraphics();

        if(GlassMotion.canAnimate(this,appearance)) {

            centre.setAlpha(0f);

            centre.animate().setStartDelay(0).alpha(1f)
                .setDuration(350).start();
        }
    }

    private void startupStage(String message) {

        if(startupActive && awakeningStatus!=null) {
            awakeningStatus.setText(message);
        }
    }

    private void startupFailure(String message) {

        if(!startupActive) return;

        startupStage(message);

        awakeningProgress.setVisibility(View.GONE);
        awakeningRetry.setVisibility(View.VISIBLE);
        awakeningContinue.setVisibility(View.VISIBLE);

        if(awakeningOrb!=null)
            awakeningOrb.thinking(false);
    }

    private void dismissAwakening() {

        if(awakening==null) return;

        hideProvisionPanel();
        FrameLayout old=awakening;
        LivingGlass oldOrb=awakeningOrb;

        awakening=null;
        awakeningCentre=null;provisionPause=null;
        awakeningOrb=null;
        startupActive=false;

        if(oldOrb!=null) oldOrb.running(false);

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


        root.setVisibility(View.VISIBLE);
        root.requestFocus();

        updateGraphics();
        updateSafeArea();

        if(GlassMotion.canAnimate(this,appearance) && Velocity.startupFps(this,appearance)>0 && foreground) {
            transitionOverlay=old;
            root.animate().cancel();
            root.setAlpha(0f);
            root.setTranslationY(dp(20));
            root.animate().alpha(1f).translationY(0f).setStartDelay(120).setDuration(1080)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(1.8f)).start();
            if(oldOrb!=null) {
                int[] from=new int[2],to=new int[2];
                oldOrb.getLocationInWindow(from);
                orb.getLocationInWindow(to);
                float scale=orb.getWidth()>0 && oldOrb.getWidth()>0?(float)orb.getWidth()/oldOrb.getWidth():.5f;
                oldOrb.animate().setStartDelay(0).translationX(to[0]+orb.getWidth()/2f-from[0]-oldOrb.getWidth()/2f)
                    .translationY(to[1]-root.getTranslationY()+orb.getHeight()/2f-from[1]-oldOrb.getHeight()/2f)
                    .scaleX(scale).scaleY(scale).setDuration(1200)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(1.8f)).start();
            }
            old.animate().setStartDelay(0).alpha(0f).setDuration(1200)
                .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                .withEndAction(()->finishStartupTransition(old)).start();
        } else {
            stage.removeView(old);
        }

        followResponse();
    }

    private void finishStartupTransition(FrameLayout old){
        if(transitionOverlay!=old)return;
        transitionOverlay=null;old.animate().cancel();stage.removeView(old);
        root.animate().cancel();root.setAlpha(1f);root.setTranslationY(0f);
    }

    private TextView bubble(String value, boolean user) {
        TextView t=text(value,15);
        if (!user) renderer.render(t, value);
        t.setTextIsSelectable(true);
        t.setPadding(dp(14),dp(10),dp(14),dp(10));
        t.setLineSpacing(dp(3),1f);
        t.setTag(user ? "user" : "assistant");
        t.setBackground(
            appearance.glass(dp(26),dp(1),user)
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
        GlassMotion.material(t,appearance,26,user);
        GlassMotion.bind(t,appearance);
        if(busy && root.isShown()) GlassMotion.enter(t,appearance);

        followResponse();

        return t;
    }


    private void toggleSettings() {
        if(listen!=null && listen.recording()){listen.cancel();return;}
        settingsOpen = !settingsOpen;
        updateFocus();
        updateGraphics();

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


        ((CrystalIcon)settingsButton).symbol(
            settingsOpen?"close":"settings"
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

        if(GlassMotion.canAnimate(this,appearance)) {
            View target=settingsOpen
                ? settingsScroll : scroll;

            target.animate().cancel();target.setAlpha(0f);
            target.animate().setStartDelay(0)
                .alpha(1f)
                .setDuration(240)
                .start();
        }
    }

    private void applyAppearance() {

        updateGraphics();

        if(aurora!=null) aurora.refreshAssets();
        if(transitionOverlay!=null && !GlassMotion.canAnimate(this,appearance))finishStartupTransition(transitionOverlay);
        title.setTextColor(appearance.controlAccent());
        input.setHighlightColor((appearance.controlAccent()&0xffffff)|0x66000000);
        menuButton.invalidate();
        settingsButton.invalidate();
        send.invalidate();
        mic.setBackground(appearance.glass(dp(22),dp(1),true));
        mic.invalidate();

        root.setBackgroundColor(Color.TRANSPARENT);

        input.setHintTextColor(appearance.muted());
        footer.setTextColor(appearance.muted());

        menuButton.setBackground(
            appearance.glass(dp(20),dp(1),false));

        getWindow().setStatusBarColor(Color.TRANSPARENT);

        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        settingsButton.setBackground(
            appearance.glass(dp(24),dp(1),settingsOpen)
        );

        reconnect.setBackground(
            appearance.glass(dp(18),dp(1),false)
        );

        clear.setBackground(
            appearance.glass(dp(18),dp(1),false)
        );

        GlassMotion.material(composer,appearance,26,false);

        send.setBackground(
            appearance.glass(dp(24),dp(1),true)
        );

        orb.invalidate();

        for(int i=0;i<chat.getChildCount();i++) {
            View child=chat.getChildAt(i);

            GlassMotion.material(child,appearance,26,
                "user".equals(child.getTag()));
        }


        if(breathing != null) breathing.cancel();

        if(!focusMode) orb.setAlpha(1f);
        orb.setScaleX(1f);
        orb.setScaleY(1f);
        updateGraphics();
        orb.invalidate();
    }

    @Override
    public void onBackPressed() {
        if(listen!=null && listen.recording()){listen.cancel();return;}

        if(startupActive) {
            if(provisioning){pauseProvision();return;}
            if(setupPanel!=null){deferProvision();return;}
            if(!busy) dismissAwakening();
            return;
        }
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
        foreground=false;

        if(recoveryScreen) {
            if(listen!=null)listen.cancel();
            super.onPause();
            return;
        }
        if(provisioning)pauseProvision();
        if(transitionOverlay!=null)finishStartupTransition(transitionOverlay);
        if(listen!=null)listen.cancel();
        updateGraphics();
        if(orb!=null) orb.running(false);
        if(breathing != null) breathing.cancel();
        super.onPause();
    }

    @Override
    protected void onResume() {
        foreground=true;

        if(recoveryScreen) {
            super.onResume();
            return;
        }

        updateGraphics();
        super.onResume();
        if(!recoveryScreen && appearance != null && orb != null) {
            applyAppearance();
        }
    }


    private boolean saveMemory() {
        try {
            library.save(history);
            return true;
        } catch(RuntimeException error) {
            showSaveWarning();
            return false;
        }
    }

    private void showSaveWarning() {
        if(isDestroyed() || isFinishing()) return;

        new android.app.AlertDialog.Builder(this)
            .setTitle("Conversation not saved")
            .setMessage(
                "Zeena could not securely save this conversation. "
                + "Keep the app open and retry. "
                + "Your latest messages may only exist in memory. "
                + "Error code: SNT-202")
            .setPositiveButton("Retry",(dialog,which)->saveMemory())
            .setNegativeButton("Close warning",null)
            .show();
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
        if(!followStream || navigationOpen || settingsOpen || scrollPending) return;
        scrollPending=true;
        scroll.postOnAnimation(() -> {
            scrollPending=false;
            if(!followStream || navigationOpen || settingsOpen || isDestroyed()) return;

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

        if(!saveMemory()) return;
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
        if(listen!=null && listen.recording()){listen.cancel();return;}

        if(navigationOpen) return;

        hideKeyboard();
        navigationOpen = true;
        updateFocus();
        updateGraphics();
        orb.running(false);

        navigation = new LinearLayout(this);
        navigation.setOrientation(LinearLayout.VERTICAL);
        navigation.setPadding(dp(20),dp(18),dp(20),dp(16));
        // Share the main Aurora renderer.
        navigation.setBackgroundColor(Color.TRANSPARENT);
        navigation.setClickable(true);

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);

        TextView name = text("Zeena",26);
        name.setTypeface(null,Typeface.BOLD);

        heading.addView(name,
            new LinearLayout.LayoutParams(0,dp(56),1));

        Button close = iconButton("close","Close conversations");
        close.setTextSize(26);

        heading.addView(close,
            new LinearLayout.LayoutParams(dp(52),dp(52)));

        close.setOnClickListener(v -> closeNavigation());
        LinearLayout.LayoutParams headingParams=
            new LinearLayout.LayoutParams(-1,-2);

        headingParams.bottomMargin=dp(14);

        navigation.addView(heading,headingParams);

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

        LinearLayout.LayoutParams modelParams=
            new LinearLayout.LayoutParams(-1,dp(50));

        modelParams.bottomMargin=dp(12);

        navigation.addView(models,modelParams);

        Button preferences = button("Settings & appearance");

        preferences.setOnClickListener(v -> {
            closeNavigation();
            if(!settingsOpen) toggleSettings();
        });

        LinearLayout.LayoutParams preferenceParams=
            new LinearLayout.LayoutParams(-1,dp(50));

        preferenceParams.bottomMargin=dp(4);

        navigation.addView(
            preferences,preferenceParams);

        TextView version = text(
            "ZEENA MOBILE V"+installedVersion(),11);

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

        updateSafeArea();
        root.animate().cancel();root.setAlpha(1f);root.setTranslationY(0f);
        root.setVisibility(View.INVISIBLE);

        stage.addView(navigation,
            new FrameLayout.LayoutParams(-1,-1));

        root.setImportantForAccessibility(
            View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);

        if(GlassMotion.canAnimate(this,appearance)) {

            navigation.setAlpha(0f);
            navigation.setTranslationX(-dp(24));

            navigation.animate().setStartDelay(0)
                .alpha(1f)
                .translationX(0)
                .setDuration(300)
                .setInterpolator(
                    new android.view.animation
                        .DecelerateInterpolator(1.8f))
                .start();
        }
    }

    private void closeNavigation() {

        if(!navigationOpen) return;

        navigationOpen=false;
        hideKeyboard();

        LinearLayout old=navigation;
        navigation=null;

        updateFocus();
        updateGraphics();

        root.setImportantForAccessibility(
            View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);

        if(old==null) {
            root.setVisibility(View.VISIBLE);
            return;
        }

        old.animate().cancel();
        old.setClickable(false);

        if(GlassMotion.canAnimate(this,appearance)) {

            old.animate().setStartDelay(0)
                .alpha(0f)
                .translationX(-dp(24))
                .setDuration(220)
                .withEndAction(() -> {

                    stage.removeView(old);

                    if(navigationOpen||startupActive) return;

                    root.setVisibility(View.VISIBLE);
                    root.setAlpha(0f);

                    root.animate().setStartDelay(0)
                        .alpha(1f)
                        .setDuration(200)
                        .start();

                    followResponse();
                })
                .start();

        } else {

            stage.removeView(old);
            root.setVisibility(View.VISIBLE);
            followResponse();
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

                if(!saveMemory()) return;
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

        GlassMotion.dialog(this,appearance)
            .setTitle(name)
            .setItems(new String[]{"Rename","Delete"},
                (dialog,which) -> {

                    if(which==0) {

                        EditText field=new EditText(this);
                        field.setText(name);
                        field.setSingleLine(true);

                        GlassMotion.dialog(this,appearance)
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

                        GlassMotion.dialog(this,appearance)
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
        if (busy || (listen!=null&&listen.active())) return;

        String[] labels = {
            "Zeena Standard",
            "Zeena Lite"
        };

        GlassMotion.dialog(this,appearance)
            .setTitle("Choose your Zeena edition")
            .setItems(labels, (dialog, which) -> {
                EngineRouter.select(
                    this, which == 0 ? Edition.STANDARD : Edition.LITE
                );

                engineReady = false;
                settings.rebuild();

                if (EngineRouter.exists(this)) {
                    checkEngine();
                } else {
                    showProvision();
                }
            })
            .setNeutralButton(
                "Advanced: import model",
                (dialog, which) -> selectModel()
            )
            .setNegativeButton("Cancel", null)
            .show();
    }

    public void copyGuardianReport(){
        android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        if(clipboard!=null){clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Zeena Guardian",Guardian.diagnostics(this)));Toast.makeText(this,"Guardian report copied",Toast.LENGTH_SHORT).show();}
    }
    public void restoreGraphics(){if(!busy&&appearance.safeMode()){appearance.safeMode(false);applyAppearance();settings.rebuild();}}
    public void pickSpeechModel(){if(!busy&&listen!=null)listen.pick();}
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==605&&listen!=null){if(results.length>0&&results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED)listen.open();else listen.toast("Microphone permission denied. Text chat is still available.");}
    }
    private String importTarget="gemma";
    private void selectModel() {
        if (busy || (listen!=null&&listen.active())) return;
        GlassMotion.dialog(this,appearance).setTitle("Import model").setItems(new String[]{"Gemma 4 E2B","Qwen3 1.7B"},(d,i)->openModelPicker(i==0?"gemma":"qwen")).show();
    }
    private void openModelPicker(String target) {
        importTarget=target;

        Intent intent = new Intent(
            Intent.ACTION_OPEN_DOCUMENT
        );

        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");

        try {
            startActivityForResult(intent, PICK_MODEL);
        } catch (Exception e) {
            status.setText("Unable to open file picker");Toast.makeText(this,"Unable to open file picker",Toast.LENGTH_LONG).show();
        }
    }

    public void pickArtworkPack(){
        if(busy||startupActive||(listen!=null&&listen.active())){Toast.makeText(this,"Finish the current operation first",Toast.LENGTH_SHORT).show();return;}
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.setType("*/*");intent.addCategory(Intent.CATEGORY_OPENABLE);
        try{startActivityForResult(intent,606);}catch(Exception e){Toast.makeText(this,"File picker unavailable",Toast.LENGTH_SHORT).show();}
    }
    private void importArtworkPack(Uri uri){
        if(busy||startupActive||(listen!=null&&listen.active()))return;
        busy=true;send.setEnabled(false);reconnect.setEnabled(false);clear.setEnabled(false);updateGraphics();
        Toast.makeText(this,"Validating artwork pack…",Toast.LENGTH_SHORT).show();
        worker.execute(()->{
            ArtworkPack.Result result=null;String error=null;
            try{result=ArtworkPack.install(getApplicationContext(),uri);}catch(Exception e){error=e.getMessage();}
            final ArtworkPack.Result installed=result;final String failure=error;
            runOnUiThread(()->{if(isDestroyed())return;finishRequest();aurora.refreshAssets();settings.rebuild();
                Toast.makeText(this,installed!=null?"Artwork installed: "+installed.installed+" character pairs; "+installed.skipped+" existing pairs preserved.":(failure==null?"Artwork import failed":failure),Toast.LENGTH_LONG).show();});
        });
    }
    private int outlineTarget=0;
    public void pickOutline(){pickPortrait(false);}
    public void pickEyes(){pickPortrait(true);}
    private void pickPortrait(boolean eyes){
        if(busy||(listen!=null&&listen.active()))return;
        outlineTarget=appearance.demon();
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.setType("image/png");intent.addCategory(Intent.CATEGORY_OPENABLE);
        try{startActivityForResult(intent,eyes?603:602);}catch(Exception e){android.widget.Toast.makeText(this,"File picker unavailable",0).show();}
    }
    private String installedVersion(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception e){return "unknown";}}
    @Override
    protected void onActivityResult(
        int requestCode, int resultCode, Intent data
    ) {
        super.onActivityResult(
            requestCode, resultCode, data
        );
        if(requestCode==606){if(resultCode==RESULT_OK&&data!=null&&data.getData()!=null)importArtworkPack(data.getData());return;}
        if(requestCode==604){if(!busy&&resultCode==RESULT_OK && data!=null && data.getData()!=null && listen!=null)listen.importModel(data.getData());return;}

        if(requestCode==602||requestCode==603){
            if(resultCode==RESULT_OK && data!=null && data.getData()!=null){
                final Uri chosen=data.getData(); final int target=outlineTarget;
                new Thread(()->{try{HashiraOutline.importPng(this,chosen,target,requestCode==603);runOnUiThread(()->{if(!isDestroyed()){aurora.refreshAssets();android.widget.Toast.makeText(this,requestCode==603?"Eyes imported":"Outline imported",0).show();}});}catch(Exception e){runOnUiThread(()->android.widget.Toast.makeText(this,"Outline import failed: "+e.getMessage(),1).show());}}).start();
            }return;
        }
        if (requestCode != PICK_MODEL
            || resultCode != RESULT_OK
            || data == null
            || data.getData() == null
            || busy || (listen!=null&&listen.active())) return;

        Uri uri = data.getData();

        busy = true;
        engineReady = false;

        send.setEnabled(false);
        reconnect.setEnabled(false);
        clear.setEnabled(false);

        status.setText("Importing AI model... 0%");
        updateGraphics();

        watchdog("Model import");
        worker.execute(() -> {
            try {
                EngineRouter.importModel(
                    getApplicationContext(),
                    uri, importTarget,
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


    public String performanceStatus(){return status==null?"Not initialised":status.getText().toString();}
    public void setupModels(){if(busy||listen==null||listen.active())return;showProvision();}
    private void showIdentityWelcome(){
        if(isDestroyed()||busy||setupPanel!=null)return;
        awakeningCentre.setVisibility(View.GONE);
        setupPanel=new ScrollView(this);setupPanel.setFillViewport(true);
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(dp(16),dp(24),dp(16),dp(16));setupPanel.addView(form,new ScrollView.LayoutParams(-1,-2));
        TextView heading=new TextView(this);heading.setText("Welcome to Project Identity");heading.setTextSize(24);heading.setTextColor(Color.WHITE);form.addView(heading);
        IdentityView identity=new IdentityView(this,appearance);form.addView(identity);
        Button next=new Button(this);next.setText("Continue to Zeena");next.setAllCaps(false);next.setTextColor(Color.WHITE);next.setBackground(appearance.glass(dp(24),dp(1),true));form.addView(next,new LinearLayout.LayoutParams(-1,dp(52)));
        next.setOnClickListener(v->{identity.save();hideProvisionPanel();checkEngine();});
        FrameLayout.LayoutParams panelParams=new FrameLayout.LayoutParams(-1,-1);panelParams.bottomMargin=dp(36);awakening.addView(setupPanel,panelParams);updateSafeArea();updateGraphics();
    }
    private void hideProvisionPanel(){
        if(setupPanel!=null){if(awakening!=null)awakening.removeView(setupPanel);setupPanel=null;}
        if(awakeningCentre!=null)awakeningCentre.setVisibility(View.VISIBLE);
    }
    private void deferProvision(){
        hideProvisionPanel();
        setupPrefs().edit().remove("pending").apply();
        if(engineReady||!Guardian.recovering()){dismissAwakening();}
        else startupFailure("Setup deferred. Retry intelligence or continue to Zeena.");
    }
    private void showProvision(){
        if(busy||isDestroyed()||setupPanel!=null)return;
        if(!startupActive){
            if(transitionOverlay!=null)finishStartupTransition(transitionOverlay);
            if(settingsOpen)toggleSettings();
            hideKeyboard();chat.removeAllViews();showAwakening();
        }
        long ram=Provision.ram(this);boolean compatible=Provision.arm()&&ram>=3*Provision.G;
        if(!compatible){startupFailure("Automatic setup requires ARM64 and at least 3 GiB usable physical RAM. This device does not meet the preliminary requirements.");return;}
        String recommended=Edition.recommended(this);
        String selected=EngineRouter.selected(this);
        String pending=setupPrefs().getString("pending","");
        String initial=Edition.STANDARD.equals(pending)
        || Edition.LITE.equals(pending)
        ?pending:selected;
        String[] names={
        "Zeena Standard\nFull intelligence · 2.59 GB",
        "Zeena Lite\nLightweight intelligence · 1.28 GB"
    };
        final int[] choice={initial.equals("gemma")?0:1};
        awakeningCentre.setVisibility(View.GONE);
        setupPanel=new ScrollView(this);setupPanel.setFillViewport(true);setupPanel.setClipToPadding(false);
        setupPanel.setVerticalScrollBarEnabled(false);
        LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setGravity(Gravity.CENTER_HORIZONTAL|Gravity.CENTER_VERTICAL);form.setPadding(dp(6),dp(24),dp(6),dp(16));
        setupPanel.addView(form,new ScrollView.LayoutParams(-1,-2));
        TextView signature=text("Zeena",48);signature.setTypeface(Typeface.create("serif",Typeface.ITALIC));signature.setLetterSpacing(.045f);signature.setTextColor(appearance.controlAccent());signature.setGravity(Gravity.CENTER);form.addView(signature,new LinearLayout.LayoutParams(-1,-2));
        TextView heading=text("Welcome to Zeena",25);heading.setGravity(Gravity.CENTER);heading.setPadding(0,dp(8),0,dp(5));form.addView(heading);
        TextView introduction=text("Your personal intelligence. Your device. Your privacy.",14);introduction.setGravity(Gravity.CENTER);introduction.setTextColor(appearance.muted());introduction.setPadding(0,0,0,dp(20));form.addView(introduction);
        LinearLayout glass=new LinearLayout(this);glass.setOrientation(1);glass.setPadding(dp(16),dp(16),dp(16),dp(16));GlassMotion.material(glass,appearance,26,false);
        form.addView(glass,new LinearLayout.LayoutParams(-1,-2));
        TextView compatibility=text(String.format(java.util.Locale.UK,"Device check · ARM64\n%.1f GiB physical RAM · %.1f GiB free storage",ram/(double)Provision.G,getFilesDir().getUsableSpace()/(double)Provision.G),14);compatibility.append("\nRecommended edition: "+Edition.name(recommended));
    compatibility.setTextColor(appearance.controlAccent());
    glass.addView(compatibility);
        TextView modelHeading=text("Choose your Zeena edition",18);modelHeading.setPadding(0,dp(18),0,dp(8));glass.addView(modelHeading);
        RadioGroup group=new RadioGroup(this);for(int i=0;i<2;i++){RadioButton radio=new RadioButton(this);radio.setId(700+i);radio.setText(names[i]+((i==0&&recommended.equals("gemma"))||(i==1&&recommended.equals("qwen"))?"\nRecommended for this device":""));radio.setTextColor(Color.WHITE);radio.setButtonTintList(android.content.res.ColorStateList.valueOf(appearance.controlAccent()));radio.setMinHeight(dp(54));group.addView(radio,new RadioGroup.LayoutParams(-1,-2));}group.check(700+choice[0]);glass.addView(group);
        IdentityView identity=new IdentityView(this,appearance);glass.addView(identity,new LinearLayout.LayoutParams(-1,-2));
        CheckBox voice=new CheckBox(this);voice.setText("Offline voice recognition · 32 MB");voice.setTextColor(Color.WHITE);voice.setChecked(setupPrefs().getBoolean("voice",true));voice.setButtonTintList(android.content.res.ColorStateList.valueOf(appearance.controlAccent()));glass.addView(voice);
        TextView estimate=text("",13);estimate.setTextColor(appearance.muted());estimate.setPadding(0,dp(10),0,dp(10));glass.addView(estimate);
        TextView privacy=text("Models are downloaded over HTTPS from Hugging Face. Wi-Fi is recommended. No conversation or audio data is included in these requests. Chat and voice recognition run locally after setup.\n\nThe downloaded models are verified before activation. Device compatibility is confirmed by the Guardian self-test.",13);privacy.setTextColor(appearance.muted());glass.addView(privacy);
        Button install=button("Install Zeena");install.setBackground(appearance.glass(dp(24),dp(1),true));LinearLayout.LayoutParams installParams=new LinearLayout.LayoutParams(-1,dp(52));installParams.topMargin=dp(16);form.addView(install,installParams);
        Button later=button("Not now");LinearLayout.LayoutParams laterParams=new LinearLayout.LayoutParams(-1,dp(46));laterParams.topMargin=dp(8);form.addView(later,laterParams);
        Runnable refreshEstimate=()->{
            Provision.Spec model=Provision.language(this,choice[0]==0?"gemma":"qwen");long remaining=Provision.remaining(model)+(voice.isChecked()?Provision.remaining(Provision.speech(this)):0);
            boolean space=remaining==0||getFilesDir().getUsableSpace()>=remaining+536870912L;
            estimate.setText(String.format(java.util.Locale.UK,"Estimated remaining download: %.2f GB%s%s",remaining/1000000000.0,choice[0]==0&&ram<7*Provision.G?"\nZeena Standard may be too demanding for this device. Lite is recommended.":"",space?"":"\nFree more internal storage before installing."));
            install.setText("Install "+Edition.name(
        choice[0]==0?Edition.STANDARD:Edition.LITE));
        install.setEnabled(space);
        install.setAlpha(space?1f:.55f);
        };
        group.setOnCheckedChangeListener((g,id)->{if(id==700||id==701){choice[0]=id-700;refreshEstimate.run();}});voice.setOnCheckedChangeListener((v,checked)->refreshEstimate.run());refreshEstimate.run();
        install.setOnClickListener(v->{identity.save();startProvision(choice[0]==0?"gemma":"qwen",voice.isChecked());});later.setOnClickListener(v->{identity.save();deferProvision();});
        FrameLayout.LayoutParams panelParams=new FrameLayout.LayoutParams(-1,-1);panelParams.bottomMargin=dp(36);awakening.addView(setupPanel,panelParams);
        setupPanel.requestFocus();updateSafeArea();updateGraphics();
        if(GlassMotion.canAnimate(this,appearance)){setupPanel.setAlpha(0f);setupPanel.setTranslationY(dp(12));setupPanel.animate().alpha(1f).translationY(0f).setDuration(380).start();}
    }
    private void pauseProvision(){if(!provisioning)return;provisionCancelled=true;if(provisionPause!=null){provisionPause.setEnabled(false);provisionPause.setText("Pausing…");}startupStage("Pausing safely. Partial downloads will be retained.");}
    private void startProvision(String model,boolean voice){
        if(busy||isDestroyed()||!startupActive)return;
        boolean fresh=!GemmaModelManager.exists(this)&&!ModelManager.exists(this);
        if(!setupPrefs().edit().putString("pending",model).putBoolean("voice",voice).commit()){Toast.makeText(this,"Cannot save setup state. Check storage.",Toast.LENGTH_LONG).show();return;}
        if(fresh){appearance.performance(Provision.ram(this)>=7*Provision.G?1:0);applyAppearance();}
        hideProvisionPanel();
        awakeningRetry.setVisibility(View.GONE);awakeningContinue.setVisibility(View.GONE);awakeningProgress.setVisibility(View.VISIBLE);awakeningProgress.setIndeterminate(true);
        provisionPause.setText("Pause download");provisionPause.setEnabled(true);provisionPause.setVisibility(View.VISIBLE);
        provisioning=true;provisionCancelled=false;getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        busy=true;engineReady=false;send.setEnabled(false);clear.setEnabled(false);reconnect.setEnabled(false);updateGraphics();
        startupStage("Preparing verified model installation…");
        worker.execute(()->{long ticket=0;String error=null;try{
            Guardian.checkDevice(getApplicationContext());
    ticket=Guardian.begin(getApplicationContext(),"model setup");
            EngineRouter.stop();
            Provision.Progress progress=(m,p)->runOnUiThread(()->{if(!isDestroyed()&&provisioning&&!provisionCancelled){startupStage(m);status.setText(m);awakeningProgress.setIndeterminate(p<0);if(p>=0)awakeningProgress.setProgress(p);}});
            final long[] lastCheck={0};
    final String[] safetyFailure={null};

    java.util.function.BooleanSupplier pauseCheck=()->{
        long now=android.os.SystemClock.elapsedRealtime();
        if(now-lastCheck[0]>=2000){
            lastCheck[0]=now;
            try{
                Guardian.checkDevice(getApplicationContext());
            }catch(IOException e){
                safetyFailure[0]=e.getMessage();
            }
        }
        return provisionCancelled||safetyFailure[0]!=null;
    };

    try{
        Provision.install(
            Provision.language(getApplicationContext(),model),
            progress,pauseCheck);

        if(voice)Provision.install(
            Provision.speech(getApplicationContext()),
            progress,pauseCheck);

        Provision.ensureRunning(pauseCheck);
    }catch(Provision.Paused e){
        if(safetyFailure[0]!=null)
            throw new IOException(safetyFailure[0],e);
        throw e;
    }

    Guardian.checkDevice(getApplicationContext());
            Provision.ensureRunning(()->provisionCancelled);
            if(!getSharedPreferences("zeena_engine",MODE_PRIVATE).edit().putString("model",model).commit())throw new IOException("Cannot save selected intelligence");
            if(!setupPrefs().edit().remove("pending").commit())throw new IOException("Cannot finalise setup state");
        }catch(Exception|LinkageError e){error=provisionCancelled?"Download paused. Your partial files are retained.":e.getMessage()==null?e.getClass().getSimpleName():e.getMessage();}finally{Guardian.end(getApplicationContext(),ticket);}
        final String failure=error;runOnUiThread(()->{if(isDestroyed())return;provisioning=false;getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);provisionPause.setVisibility(View.GONE);awakeningProgress.setIndeterminate(true);finishRequest();if(failure==null){awakeningRetry.setText("Retry intelligence");awakeningRetry.setOnClickListener(v->{awakeningRetry.setVisibility(View.GONE);awakeningContinue.setVisibility(View.GONE);awakeningProgress.setVisibility(View.VISIBLE);checkEngine();});checkEngine();}else{startupFailure("Setup could not finish. Retry to resume.\n"+failure);awakeningRetry.setText("Resume setup");awakeningRetry.setOnClickListener(v->showProvision());status.setText("Setup incomplete");}});});
    }

    private void checkEngine() {

        if(busy || (listen!=null&&listen.active())) return;

        startupStage("Checking local AI model...");

        if(!EngineRouter.exists(this)) {

            engineReady=false;

            status.setText(
                "Offline setup - Import AI model");

            reconnect.setText("Import model");

            startupFailure(
                "No local model found.\nContinue to import a model.");

            finishRequest();
            return;
        }

        busy=true;
        engineReady=false;

        send.setEnabled(false);
        reconnect.setEnabled(false);
        clear.setEnabled(false);

        status.setText(
            "Starting "+EngineRouter.name(this)+"...");

        startupStage(
            "Initialising "+EngineRouter.name(this)+"...");

        updateGraphics();

        watchdog("AI initialisation");
        worker.execute(() -> {

            long started=SystemClock.elapsedRealtime();
            long ticket=0;
            try {
                ticket=Guardian.begin(getApplicationContext(),"AI initialisation");

                EngineRouter.start(
                    getApplicationContext());

                runOnUiThread(() -> {

                    if(isDestroyed()) return;

                    status.setText(
                        "Running AI self-test...");

                    startupStage(
                        "Running intelligence self-test...");
                });

                String test=EngineRouter.selfTest(getApplicationContext());

                boolean passed=test!=null &&
                    test.trim().equalsIgnoreCase(
                        "ZEENA READY");

                double seconds=
                    (SystemClock.elapsedRealtime()-started)
                    /1000.0;

                String backend=EngineRouter.backend();
                Guardian.end(getApplicationContext(),ticket);
                if(passed)Guardian.recovered(getApplicationContext());

                runOnUiThread(() -> {

                    if(isDestroyed()) return;

                    engineReady=passed;

                    if(passed) {

                        reconnect.setText("AI model");

                        status.setText(String.format(
                            java.util.Locale.UK,
                            backend+" | Ready %.2fs",
                            seconds));

                        startupStage("Zeena is ready");

                        finishRequest();
                        dismissAwakening();

                    } else {

                        reconnect.setText("Retry engine");

                        status.setText("AI self-test failed");

                        bubble(
                            "Engine loaded, but self-test failed: "
                            +String.valueOf(test),false);

                        startupFailure(
                            "Intelligence self-test failed.\n"
                            +"Retry or continue to recovery.");

                        finishRequest();
                    }
                });

            } catch(Exception | LinkageError e) {
                Guardian.end(getApplicationContext(),ticket);

                runOnUiThread(() -> {

                    if(isDestroyed()) return;

                    engineReady=false;

                    reconnect.setText("Retry engine");

                    status.setText("Engine startup failed");

                    bubble(
                        e.getClass().getSimpleName()
                        +": "+e.getMessage(),false);

                    startupFailure(
                        "Startup failed: "
                        +e.getClass().getSimpleName()
                        +"\n"+String.valueOf(e.getMessage()));

                    finishRequest();
                });
            }
        });
    }

    private void submit() {
        String value=input.getText().toString().trim();
        if(value.isEmpty()||busy||(listen!=null && listen.active()))return;
        if(value.length()>16000){Toast.makeText(this,"Message too long; split it into smaller requests.",Toast.LENGTH_LONG).show();return;}

        if (!engineReady
            && !NexusRouter.canUseDesktop(this)
            && Intelligence.answer(this, value) == null) {
            status.setText("Import or initialise the AI model first");
            Toast.makeText(this,"Set up intelligence in Settings first.",Toast.LENGTH_LONG).show();
            return;
        }

        busy=true;
        GlassMotion.inference(true);
        if(aurora!=null)aurora.responding(false);
        send.setEnabled(false);
        reconnect.setEnabled(false);
        clear.setEnabled(false);

        input.setText("");
        bubble(value,true);
        TextView reply=bubble("Thinking...",false);

        followStream=true;
        reply.setTextIsSelectable(false);
        final FluidWriter writer=new FluidWriter(reply);
        writing=writer;

        reply.setWidth((int)(
            getResources().getDisplayMetrics().widthPixels
            * 0.90
        ));

        followResponse();

        status.setText("Generating response...");
        orb.thinking(true);
        updateGraphics();
        long start=SystemClock.elapsedRealtime();
        final java.util.concurrent.atomic.AtomicLong firstToken=new java.util.concurrent.atomic.AtomicLong(0);

        String nativeAnswer =
            Intelligence.answer(this,value);

        if(nativeAnswer != null) {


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

            if(aurora!=null)aurora.responding(true);
            writer.finish(nativeAnswer,this::finishRequest);
            return;
        }

        final String responsePersonality=Personality.selected(this);
        watchdog("AI response");
        worker.execute(() -> {
            long ticket=0;
            try {
                ticket=Guardian.begin(getApplicationContext(),"AI response");
                NexusRouter.Result routed =
                    NexusRouter.respond(
                        getApplicationContext(), history, value, partial -> {
                        firstToken.compareAndSet(0,SystemClock.elapsedRealtime());
                        runOnUiThread(() -> {
                            if (isDestroyed()) return;
                            if(aurora!=null)aurora.responding(true);
                    writer.offer(partial);
                            });
                        },
                        progress -> runOnUiThread(() -> {
                            if (!isDestroyed()) {
                                status.setText(progress);

                                if (firstToken.get() == 0) {
                                    reply.setText(progress);
                                }

                                updateGraphics();
                            }
                        })
                    );

                String answer = routed.answer;

                if (answer == null
                    || answer.trim().isEmpty()) {
                    throw new IllegalStateException(
                        "Empty AI response"
                    );
                }

                Guardian.end(getApplicationContext(),ticket);
                double seconds=
                    (SystemClock.elapsedRealtime()-start)
                    /1000.0;

                runOnUiThread(() -> {
                    if(isDestroyed())return;



                    try {
                        history.put(new JSONObject()
                            .put("role","user")
                            .put("content",value));

                        history.put(new JSONObject()
                            .put("role","assistant")
                            .put("content",answer).put("personality",responsePersonality));

                        saveMemory();
                    } catch(Exception ignored) {}

                    status.setText(String.format(
                        java.util.Locale.UK,
                        routed.backend + " | Response %.2fs | First update %s",seconds,
                        firstToken.get()==0?"n/a":String.format(java.util.Locale.UK,"%.2fs",(firstToken.get()-start)/1000.0)
                    ));

                    if(aurora!=null)aurora.responding(true);
                    writer.finish(answer,this::finishRequest);
                });

            } catch(Exception | LinkageError e) {
                Guardian.end(getApplicationContext(),ticket);
                runOnUiThread(() -> {
                    if(isDestroyed())return;

                    writer.cancel();writing=null;
                    InkReveal.finish(reply);
                    reply.setTextIsSelectable(true);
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
        Velocity.localInference(false);
        requestEpoch++;
        if(orb!=null) orb.thinking(false);
        busy=false;
        if(aurora!=null)aurora.responding(false);
        GlassMotion.inference(false);
        updateGraphics();
        send.setEnabled(true);
        reconnect.setEnabled(true);
        clear.setEnabled(true);

        followResponse();
    }

    @Override
    protected void onDestroy() {
        if(provisioning)provisionCancelled=true;
        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        GlassMotion.inference(false);
        if(transitionOverlay!=null)finishStartupTransition(transitionOverlay);
        if(listen!=null)listen.cancel();
        if(writing!=null){writing.cancel();writing=null;}
        writingHandler.removeCallbacksAndMessages(null);
        worker.shutdown();
        super.onDestroy();
    }

    private void showSecureRecovery() {
        recoveryScreen=true;

        android.widget.LinearLayout panel =
            new android.widget.LinearLayout(this);

        panel.setOrientation(
            android.widget.LinearLayout.VERTICAL);
        panel.setGravity(android.view.Gravity.CENTER);
        panel.setPadding(dp(28),dp(28),dp(28),dp(28));
        panel.setBackgroundColor(0xFF100D19);

        android.widget.TextView brand =
            new android.widget.TextView(this);

        brand.setText("Zeena");
        brand.setTextSize(44);
        brand.setTextColor(0xFFC5A3FF);
        brand.setGravity(android.view.Gravity.CENTER);
        brand.setTypeface(android.graphics.Typeface.create(
            "serif",android.graphics.Typeface.ITALIC));

        panel.addView(brand);

        android.widget.TextView heading =
            new android.widget.TextView(this);

        heading.setText("Project Phoenix");
        heading.setTextSize(24);
        heading.setTextColor(0xFFFFFFFF);
        heading.setGravity(android.view.Gravity.CENTER);
        heading.setPadding(0,dp(16),0,dp(12));

        panel.addView(heading);

        android.widget.TextView message =
            new android.widget.TextView(this);

        message.setText(
            "Your conversation storage could not be opened.\n\n"
            + "Zeena has stopped startup to protect your data. "
            + "No automatic reset has been performed.\n\n"
            + "Please retry. If the problem persists, "
            + "consult MFdoomed.\n\n"
            + "Error code: SNT-201");

        message.setTextSize(15);
        message.setTextColor(0xFFD6CDE5);
        message.setGravity(android.view.Gravity.CENTER);
        message.setPadding(0,0,0,dp(24));

        panel.addView(message);

        android.widget.Button retry =
            new android.widget.Button(this);

        retry.setText("Retry secure startup");
        retry.setOnClickListener(v -> recreate());

        panel.addView(retry);

        android.widget.Button report =
            new android.widget.Button(this);

        report.setText("Copy recovery code");

        report.setOnClickListener(v -> {
            android.content.ClipboardManager clipboard =
                (android.content.ClipboardManager)
                getSystemService(CLIPBOARD_SERVICE);

            if(clipboard != null) {
                clipboard.setPrimaryClip(
                    android.content.ClipData.newPlainText(
                        "Zeena Phoenix",
                        "Zeena Mobile | SNT-201 | "
                        + "Secure conversation storage unavailable"));

                android.widget.Toast.makeText(
                    this,"Recovery code copied",
                    android.widget.Toast.LENGTH_SHORT).show();
            }
        });

        panel.addView(report);

        android.widget.Button close =
            new android.widget.Button(this);

        close.setText("Close Zeena");
        close.setOnClickListener(v -> finish());

        panel.addView(close);

        android.widget.ScrollView scroll =
            new android.widget.ScrollView(this);

        scroll.setFillViewport(true);
        scroll.addView(panel);

        setContentView(scroll);
    }

}
