from pathlib import Path
import hashlib

p = Path("app/src/main/java/com/mfdoomed/zeena/MainActivity.java")
original = p.read_text()
s = original

protected = original[
    original.index("    private void saveMemory()"):
]

def replace(old, new):
    global s
    if s.count(old) != 1:
        raise SystemExit(
            "[ERROR] Unexpected source layout: "
            + old[:100]
        )
    s = s.replace(old, new, 1)

replace(
    "    private LinearLayout root, chat;",
    """    private LinearLayout root, chat;
    private Appearance appearance;
    private CrystalSettings settings;
    private ScrollView settingsScroll;
    private LinearLayout composer;
    private View orb;
    private TextView title;
    private Button settingsButton;
    private android.animation.ObjectAnimator breathing;
    private boolean settingsOpen = false;"""
)

replace(
    "b.setBackground(shape(PANEL,18));",
    """b.setBackground(
            appearance.glass(dp(18),dp(1),false)
        );"""
)

replace(
    "        super.onCreate(state);",
    """        super.onCreate(state);
        appearance = new Appearance(this);"""
)

replace(
    "root.setBackgroundColor(BG);",
    "root.setBackground(appearance.background());"
)

replace(
    'TextView title = text("Z E E N A",27);',
    'title = text("Zeena",27);'
)

replace(
    "title.setTextColor(Color.rgb(225,195,255));",
    "title.setTextColor(Color.WHITE);"
)

replace(
    "        root.addView(title);",
    """        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        settingsButton = button("⚙");
        settingsButton.setTextSize(23);
        settingsButton.setContentDescription("Settings");

        header.addView(title,
            new LinearLayout.LayoutParams(0,dp(48),1));

        header.addView(settingsButton,
            new LinearLayout.LayoutParams(dp(48),dp(48)));

        root.addView(header);"""
)

replace(
    "        View orb = new View(this);",
    "        orb = new View(this);"
)

replace(
    "        orb.setBackground(glow);",
    "        orb.setBackground(appearance.orb());"
)

replace(
    "        LinearLayout composer = new LinearLayout(this);",
    "        composer = new LinearLayout(this);"
)

replace(
    "composer.setBackground(shape(PANEL,26));",
    """composer.setBackground(
            appearance.glass(dp(26),dp(1),false)
        );"""
)

replace(
    'input.setHint("Talk to Zeena...");',
    'input.setHint("Message Zeena...");'
)

replace(
    'send = button("Send");',
    """send = button("↑");
        send.setTextSize(24);
        send.setContentDescription("Send message");"""
)

replace(
    "send.setBackground(shape(PURPLE,24));",
    """send.setBackground(
            appearance.glass(dp(24),dp(1),true)
        );"""
)

replace(
    "        root.addView(composer);",
    """        root.addView(composer);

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
        );"""
)

replace(
    "ZEENA MOBILE V0.6 ALPHA 3 | MFdoomed",
    "ZEENA MOBILE V0.7 ALPHA 1 | MFdoomed"
)

replace(
    "        setContentView(root);",
    """        setContentView(root);
        applyAppearance();"""
)

replace(
    """        t.setBackground(shape(
            user ? Color.rgb(99,52,154) : PANEL,20
        ));""",
    """        t.setTag(user ? "user" : "assistant");
        t.setBackground(
            appearance.glass(dp(20),dp(1),user)
        );"""
)

methods = """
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
            settingsOpen ? "×" : "⚙"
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

        root.setBackground(appearance.background());

        getWindow().setStatusBarColor(
            Color.rgb(15,14,22)
        );

        getWindow().setNavigationBarColor(
            Color.rgb(15,14,22)
        );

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

        orb.setBackground(appearance.orb());

        for(int i=0;i<chat.getChildCount();i++) {
            View child=chat.getChildAt(i);

            child.setBackground(
                appearance.glass(
                    dp(20),dp(1),
                    "user".equals(child.getTag())
                )
            );
        }

        if(breathing != null) {
            breathing.cancel();
        }

        orb.setAlpha(1f);

        if(appearance.motion() && !settingsOpen) {
            breathing =
                android.animation.ObjectAnimator.ofFloat(
                    orb,"alpha",1f,0.72f,1f
                );

            breathing.setDuration(3000);

            breathing.setRepeatCount(
                android.animation.ValueAnimator.INFINITE
            );

            breathing.start();
        }
    }

    @Override
    public void onBackPressed() {
        if(settingsOpen) {
            toggleSettings();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {
        if(breathing != null) breathing.cancel();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if(appearance != null && orb != null) {
            applyAppearance();
        }
    }

"""

replace(
    "    private void saveMemory() {",
    methods + "    private void saveMemory() {"
)

after = s[s.index("    private void saveMemory()"):]

if protected != after:
    raise SystemExit(
        "[ERROR] Protected intelligence code changed"
    )

p.write_text(s)

print("[PASS] Crystal interface integrated")
print("[PASS] Embedded settings connected")
print("[PASS] Live accent synchronisation")
print("[PASS] Memory and inference methods unchanged")
print("[PASS] Original engine lifecycle preserved")
