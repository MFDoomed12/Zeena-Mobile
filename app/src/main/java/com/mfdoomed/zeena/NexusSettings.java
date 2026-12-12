package com.mfdoomed.zeena;

import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowManager;
import android.widget.*;
import android.text.InputType;

public final class NexusSettings extends LinearLayout {

    private final Appearance appearance;
    private final TextView status;
    private final TextView unityPresence;
    private boolean presencePending = false;
    private int presenceGeneration = 0;

    private static final java.util.concurrent.ExecutorService
        PRESENCE_WORKER = java.util.concurrent.Executors
            .newSingleThreadExecutor();

    private final Runnable presencePoll = new Runnable() {
        @Override public void run() {
            if (!isAttachedToWindow()) return;

            if (isShown()) pollUnityPresence();

            ui.postDelayed(this, 5000L);
        }
    };

    private final Button pair;
    private final Button scanQr;
    private boolean lastPaired = false;
    private boolean pairingAttempted = false;
    private TextView pairingSummary;

    private static final java.util.concurrent.atomic.AtomicBoolean
        UNITY_AUTO_TEST = new java.util.concurrent.atomic.AtomicBoolean(false);

    private static final java.util.concurrent.ExecutorService
        UNITY_TEST_WORKER =
            java.util.concurrent.Executors.newSingleThreadExecutor();

    private final Button check;
    private final Button forget;
    private final Button testAI;
    private final TextView aiResult;

    private static final java.util.concurrent.ExecutorService
        WORKER = java.util.concurrent.Executors
            .newSingleThreadExecutor();

    private final Handler ui =
        new Handler(Looper.getMainLooper());

    private int dp(float n) {
        return Math.round(n * getResources()
            .getDisplayMetrics().density);
    }

    private TextView label(String text, int size) {
        TextView view = new TextView(getContext());
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(Color.WHITE);
        view.setPadding(0, dp(8), 0, dp(8));
        addView(view);
        return view;
    }

    private Button button(String text) {
        Button b = new Button(getContext());
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackground(
            appearance.glass(dp(24), dp(1), false)
        );

        LayoutParams lp = new LayoutParams(-1, -2);
        lp.bottomMargin = dp(10);
        addView(b, lp);
        return b;
    }

    public NexusSettings(
        Context context, Appearance appearance
    ) {
        super(context);
        this.appearance = appearance;

        setOrientation(VERTICAL);

        label("Project Unity", 25);


        status = label("Checking pairing state...", 16);
        unityPresence = label("Unity connection inactive", 13);

        pairingSummary = label("",16);

        scanQr = button("Scan desktop QR code");
        pair = button("Pair manually");
        check = button("Test connection");
        testAI = button("Test desktop intelligence");
        forget = button("Forget desktop");

        pair.setOnClickListener(v -> {
            pairingAttempted = true;
            pairingDialog();
        });

        scanQr.setOnClickListener(v -> {
            pairingAttempted = true;
            getContext().startActivity(
                new android.content.Intent(
                    getContext(),
                    UnityQrPairActivity.class
                )
            );
        });
        check.setOnClickListener(v -> testConnection());
        forget.setOnClickListener(v -> forgetDesktop());
        testAI.setOnClickListener(v -> testIntelligence());

        aiResult = label("", 13);
        aiResult.setTextIsSelectable(true);

        label("Intelligence routing", 18);
        label(
            "Choose where Zeena processes AI requests.",
            13
        );

        RadioGroup routing = new RadioGroup(context);
        routing.setOrientation(VERTICAL);

        String[] modes = {
            NexusRouter.AUTO,
            NexusRouter.DESKTOP,
            NexusRouter.LOCAL
        };

        String[] titles = {
            "Adaptive - intelligent device routing",
            "Desktop - PC intelligence only",
            "Standalone - mobile intelligence only"
        };

        for (int i = 0; i < modes.length; i++) {
            RadioButton option = new RadioButton(context);
            option.setId(android.view.View.generateViewId());
            option.setText(titles[i]);
            option.setTextColor(Color.WHITE);
            option.setPadding(0, dp(8), 0, dp(8));
            option.setTag(modes[i]);
            routing.addView(option);

            if (modes[i].equals(NexusRouter.mode(context))) {
                routing.check(option.getId());
            }
        }

        addView(routing);

        routing.setOnCheckedChangeListener((group, id) -> {
            android.view.View selected = group.findViewById(id);
            if (selected != null) {
                NexusRouter.select(
                    context, (String) selected.getTag()
                );
            }
        });

        label(
            "Automatic and Desktop modes send AI requests "
            + "to your paired PC over encrypted HTTPS. "
            + "Instant device answers remain local.",
            12
        );

        label(
            "Encrypted HTTPS\n"
            + "Certificate pinning\n"
            + "Android Keystore credentials\n"
            + "Local network only", 13
        );

        label(
            "Remote computer control and memory "
            + "synchronisation are disabled.", 12
        );

        // PROJECT_UNITY_REFINEMENT_V116

        status.setVisibility(GONE);
        unityPresence.setVisibility(GONE);
        aiResult.setVisibility(GONE);

        check.setVisibility(GONE);
        testAI.setVisibility(GONE);

        // Remove explanatory writing below routing.
        int routingIndex = indexOfChild(routing);

        if (routingIndex >= 0) {
            for (int i = getChildCount()-1;
                 i > routingIndex; i--) {

                android.view.View child = getChildAt(i);

                if (child instanceof TextView
                    && !(child instanceof Button)) {

                    child.setVisibility(GONE);
                }
            }
        }

        label(
            "Everything continues to stay local between your owned Devices",
            13
        );

        refreshState();
    }


    // PROJECT_UNITY_PRESENCE_UI_V020

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        ui.removeCallbacks(presencePoll);
        ui.post(presencePoll);
    }

    @Override
    protected void onDetachedFromWindow() {
        presenceGeneration++;
        ui.removeCallbacks(presencePoll);
        super.onDetachedFromWindow();
    }

    private void pollUnityPresence() {

        if (presencePending) return;

        if (!NexusVault.paired(getContext())) {
            unityPresence.setText("No desktop paired");
            return;
        }

        if (!check.isEnabled()) return;

        presencePending = true;

        final int generation = presenceGeneration;
        final Context app =
            getContext().getApplicationContext();

        PRESENCE_WORKER.execute(() -> {

            String report;

            try {
                NexusPairing.health(app);

                report = UnityPresence.describe(
                    unityReadAndTest(app)
                );

            } catch (Exception e) {
                report = "Desktop unavailable or "
                    + "identity verification failed";
            }

            final String result = report;

            ui.post(() -> {
                presencePending = false;

                if (isAttachedToWindow()
                    && generation == presenceGeneration
                    && NexusVault.paired(getContext())
                    && check.isEnabled()) {

                    unityPresence.setText(result);
                }
            });
        });
    }


    @Override
    public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);

        if (focused && pairingSummary != null) {
            updateUnityPairingSummary();
        }

        if (focused && scanQr != null
            && lastPaired != NexusVault.paired(getContext())) {
            refreshState();
            pollUnityPresence();
        }
    }


    private void updateUnityPairingSummary() {

        if (pairingSummary == null) return;

        if (NexusVault.paired(getContext())) {

            pairingSummary.setVisibility(VISIBLE);
            pairingSummary.setText("Pairing successful");

        } else if (pairingAttempted) {

            pairingSummary.setVisibility(VISIBLE);
            pairingSummary.setText("Pairing failed");

        } else {

            pairingSummary.setText("");
            pairingSummary.setVisibility(GONE);
        }
    }

    private static org.json.JSONObject unityReadAndTest(
        android.content.Context context
    ) throws Exception {

        // Preserve the existing certificate-pinned
        // authenticated presence request.

        org.json.JSONObject presence =
            UnityPresence.read(context);

        try {

            maybeTestUnityIntelligence(context,presence);

        } catch (Exception error) {

            android.util.Log.w(
                "ZeenaUnity",
                "Automatic intelligence check unavailable"
            );
        }

        return presence;
    }

    private static void maybeTestUnityIntelligence(
        android.content.Context context,
        org.json.JSONObject presence
    ) {

        final android.content.Context app =
            context.getApplicationContext();

        // Standalone must never send an AI request
        // to the desktop.

        String mode = NexusRouter.mode(app);

        if (!"automatic".equals(mode)
            && !"desktop".equals(mode)) return;

        if (!NexusVault.paired(app)) return;

        if (!"online".equalsIgnoreCase(
                presence.optString("status"))) return;

        if (presence.optBoolean("gateway_busy",false))
            return;

        org.json.JSONObject routing =
            presence.optJSONObject("routing");

        if (routing != null
            && "mobile".equals(
                routing.optString("recommendation")))
            return;

        // Only one automatic intelligence test per
        // process. Never generate on every poll.

        if (!UNITY_AUTO_TEST.compareAndSet(false,true))
            return;

        UNITY_TEST_WORKER.execute(() -> {

            try {

                String currentMode =
                    NexusRouter.mode(app);

                if (!NexusVault.paired(app)
                    || (!"automatic".equals(currentMode)
                    && !"desktop".equals(currentMode))) {

                    UNITY_AUTO_TEST.set(false);
                    return;
                }

                // Recheck identity before inference.

                NexusPairing.health(app);

                // Synthetic test, no personal chat content.

                org.json.JSONObject result =
                    NexusIntelligence.respond(
                        app,
                        "Reply with exactly the word UNITY."
                    );

                String answer =
                    result.optString("answer","").trim();

                if (answer.isEmpty()) {
                    throw new IllegalStateException(
                        "Empty intelligence response"
                    );
                }

                android.util.Log.i(
                    "ZeenaUnity",
                    "Automatic desktop intelligence test passed"
                );

            } catch (Exception error) {

                // Do not expose credentials or chat content.
                // Do not repeatedly wake the desktop model.

                android.util.Log.w(
                    "ZeenaUnity",
                    "Automatic intelligence test failed: "
                    + error.getClass().getSimpleName()
                );
            }
        });
    }

    private void refreshState() {
        boolean paired = NexusVault.paired(getContext());

        status.setText(
            paired
                ? "Desktop paired - connection unverified"
                : "No desktop paired"
        );

        if (lastPaired && !paired) {
            pairingAttempted = false;
        }

        lastPaired = paired;
        updateUnityPairingSummary();
        scanQr.setEnabled(!paired);
        pair.setEnabled(!paired);
        check.setEnabled(paired);
        testAI.setEnabled(paired);
        forget.setEnabled(paired);
    }

    private void busy(String message) {
        presenceGeneration++;
        unityPresence.setText("Connection operation in progress");
        status.setText(message);
        scanQr.setEnabled(false);
        pair.setEnabled(false);
        check.setEnabled(false);
        testAI.setEnabled(false);
        forget.setEnabled(false);
    }

    private void pairingDialog() {

        EditText input = new EditText(getContext());

        input.setHint("Private pairing payload");
        input.setTextColor(Color.WHITE);
        input.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_PASSWORD |
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        );

        input.setImportantForAutofill(
            IMPORTANT_FOR_AUTOFILL_NO
        );

        input.setFilters(
            new android.text.InputFilter[] {
                new android.text.InputFilter.LengthFilter(4096)
            }
        );

        android.app.AlertDialog dialog =
            GlassMotion.dialog(getContext(), appearance)
            .setTitle("Pair Zeena Desktop")
            .setMessage(
                "Enter the private pairing payload "
                + "generated by your own desktop."
            )
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Pair", (d, w) -> {

                String payload =
                    input.getText().toString().trim();

                input.setText("");

                busy("Pairing securely...");

                Context app = getContext()
                    .getApplicationContext();

                WORKER.execute(() -> {
                    try {
                        NexusPairing.pair(app, payload);

                        ui.post(() -> {
                            refreshState();
                            status.setText(
                                "Desktop paired and verified"
                            );
                        });

                    } catch (Exception e) {
                        ui.post(() -> {
                            refreshState();
                            status.setText(
                                "Pairing failed. Check the "
                                + "desktop and pairing expiry."
                            );
                        });
                    }
                });
            })
            .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_SECURE
            );
        }

        dialog.show();
    }

    private void testConnection() {

        busy("Verifying desktop connection...");

        Context app = getContext()
            .getApplicationContext();

        WORKER.execute(() -> {
            try {
                NexusPairing.health(app);

                ui.post(() -> {
                    refreshState();
                    status.setText(
                        "Desktop online - identity verified"
                    );
                });

            } catch (Exception e) {
                ui.post(() -> {
                    refreshState();
                    status.setText(
                        "Desktop unavailable or "
                        + "verification failed"
                    );
                });
            }
        });
    }

    private void testIntelligence() {
        busy("Testing desktop intelligence...");
        aiResult.setText("");

        Context app = getContext()
            .getApplicationContext();

        WORKER.execute(() -> {
            long started =
                android.os.SystemClock.elapsedRealtime();

            try {
                NexusPairing.health(app);

                org.json.JSONObject result =
                    NexusIntelligence.respond(
                        app,
                        "What is 25 multiplied by 12? "
                        + "Answer briefly."
                    );

                double seconds =
                    (android.os.SystemClock.elapsedRealtime()
                    - started) / 1000.0;

                String answer = result.getString("answer");
                String model = result.optString(
                    "model", "Unknown"
                );
                String mode = result.optString(
                    "mode", "Unknown"
                );

                String report = String.format(
                    java.util.Locale.UK,
                    "Model: %s\nMode: %s\n"
                    + "Total time: %.2fs\n\n%s",
                    model, mode, seconds, answer
                );

                ui.post(() -> {
                    refreshState();
                    status.setText(
                        "Desktop intelligence responded"
                    );
                    aiResult.setText(report);
                });

            } catch (Exception e) {
                ui.post(() -> {
                    refreshState();
                    status.setText(
                        "Desktop intelligence test failed"
                    );
                    aiResult.setText(
                        "Check desktop availability, "
                        + "pairing and intelligence service."
                    );
                });
            }
        });
    }

    private void forgetDesktop() {

        GlassMotion.dialog(getContext(), appearance)
            .setTitle("Forget desktop?")
            .setMessage(
                "This removes credentials from this phone. "
                + "Revoke the device separately on your PC."
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Forget", (d, w) -> {

                busy("Removing local credentials...");

                Context app = getContext()
                    .getApplicationContext();

                WORKER.execute(() -> {
                    try {
                        NexusPairing.disconnect(app);
                        ui.post(this::refreshState);

                    } catch (Exception e) {
                        ui.post(() -> {
                            refreshState();
                            status.setText(
                                "Credential cleanup failed"
                            );
                        });
                    }
                });
            })
            .show();
    }
}
