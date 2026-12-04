package com.mfdoomed.zeena;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.webkit.*;
import android.widget.*;

public class MainActivity extends Activity {

    private static final String URL = "http://127.0.0.1:8080/";
    private static final int BG = Color.rgb(16, 11, 29);

    private WebView web;
    private FrameLayout root;
    private LinearLayout panel;
    private TextView status;
    private ProgressBar progress;
    private Button retry;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private boolean loaded = false;
    private int attempts = 0;

    private final Runnable timeout = () -> {
        if (!loaded) {
            connectionFailed("Connection timed out");
        }
    };

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        root = new FrameLayout(this);
        root.setBackgroundColor(BG);

        createWebView();
        createLoadingPanel();

        setContentView(root);
        connect();
    }

    private void createWebView() {
        web = new WebView(this);
        web.setBackgroundColor(BG);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage message) {
                android.util.Log.d("ZeenaWeb", message.message());
                if (message.messageLevel() ==
                    ConsoleMessage.MessageLevel.ERROR) {
                    if (!loaded) {
                        status.setText("Interface error: " +
                            message.message());
                    }
                }
                return true;
            }
        });

        web.setWebViewClient(new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(
                WebView view, WebResourceRequest request) {
                android.net.Uri uri = request.getUrl();
                return !("http".equals(uri.getScheme())
                    && "127.0.0.1".equals(uri.getHost())
                    && uri.getPort() == 8080);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (!URL.equals(url)) return;

                view.evaluateJavascript(
                    "document.body && document.body.innerText.trim().length > 0",
                    result -> {
                        if ("true".equals(result)) {
                            loaded = true;
                            handler.removeCallbacksAndMessages(null);
                            panel.setVisibility(View.GONE);
                        } else if (!loaded) {
                            status.setText("Waiting for interface...");
                        }
                    }
                );
            }

            @Override
            public void onReceivedError(
                WebView view,
                WebResourceRequest request,
                WebResourceError error) {

                if (request.isForMainFrame()) {
                    connectionFailed(error.getDescription().toString());
                }
            }

            @Override
            public boolean onRenderProcessGone(
                WebView view, RenderProcessGoneDetail detail) {

                handler.removeCallbacksAndMessages(null);
                root.removeView(view);
                view.destroy();

                createWebView();
                panel.bringToFront();
                loaded = false;
                panel.setVisibility(View.VISIBLE);
                status.setText("Graphics engine recovered. Tap reconnect.");
                progress.setVisibility(View.GONE);
                retry.setVisibility(View.VISIBLE);
                return true;
            }
        });

        root.addView(web, 0, new FrameLayout.LayoutParams(-1, -1));
    }

    private void createLoadingPanel() {
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(40, 40, 40, 40);
        panel.setBackgroundColor(BG);

        TextView title = new TextView(this);
        title.setText("Z E E N A");
        title.setTextSize(32);
        title.setTextColor(Color.rgb(210, 170, 255));
        title.setGravity(Gravity.CENTER);
        panel.addView(title);

        progress = new ProgressBar(this);
        panel.addView(progress);

        status = new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setTextSize(16);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 30, 0, 30);
        panel.addView(status);

        retry = new Button(this);
        retry.setText("Reconnect");
        retry.setVisibility(View.GONE);
        retry.setOnClickListener(v -> {
            attempts = 0;
            connect();
        });
        panel.addView(retry);

        TextView version = new TextView(this);
        version.setText("Mobile V0.3.1");
        version.setTextColor(Color.GRAY);
        panel.addView(version);

        root.addView(panel, new FrameLayout.LayoutParams(-1, -1));
    }

    private void connect() {
        handler.removeCallbacksAndMessages(null);
        loaded = false;
        attempts++;

        panel.setVisibility(View.VISIBLE);
        progress.setVisibility(View.VISIBLE);
        retry.setVisibility(View.GONE);

        status.setText("Connecting to AI engine...\nAttempt " + attempts);

        web.stopLoading();
        web.loadUrl(URL);

        handler.postDelayed(timeout, 15000);
    }

    private void connectionFailed(String reason) {
        handler.removeCallbacksAndMessages(null);
        loaded = false;
        web.stopLoading();

        panel.setVisibility(View.VISIBLE);

        if (attempts < 3) {
            status.setText(reason + "\nRetrying...");
            handler.postDelayed(this::connect, 2000);
        } else {
            progress.setVisibility(View.GONE);
            retry.setVisibility(View.VISIBLE);
            status.setText(reason +
                "\n\nCheck that Zeena's Termux engine is running.");
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (web != null) {
            root.removeView(web);
            web.destroy();
        }
        super.onDestroy();
    }
}
