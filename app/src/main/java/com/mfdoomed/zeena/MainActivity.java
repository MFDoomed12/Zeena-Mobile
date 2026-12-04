package com.mfdoomed.zeena;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceError;
import android.webkit.WebSettings;
import android.view.View;

public class MainActivity extends Activity {

    private WebView web;
    private static final String URL =
        "http://127.0.0.1:8080/";

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().setStatusBarColor(
            Color.parseColor("#100B1D"));
        getWindow().setNavigationBarColor(
            Color.parseColor("#100B1D"));

        web = new WebView(this);
        web.setBackgroundColor(
            Color.parseColor("#100B1D"));

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setCacheMode(
            WebSettings.LOAD_NO_CACHE);

        web.setWebViewClient(new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(
                WebView view,
                WebResourceRequest request) {

                return !request.getUrl()
                    .toString().startsWith(URL);
            }

            @Override
            public void onReceivedError(
                WebView view,
                WebResourceRequest request,
                WebResourceError error) {

                if (request.isForMainFrame()) {
                    showOffline();
                }
            }
        });

        setContentView(web);
        web.loadUrl(URL);
    }

    private void showOffline() {
        String html =
            "<html><meta name='viewport' " +
            "content='width=device-width,initial-scale=1'>" +
            "<body style='background:#100b1d;" +
            "color:#eee5ff;font-family:sans-serif;" +
            "text-align:center;padding:35px'>" +
            "<h1 style='letter-spacing:8px'>ZEENA</h1>" +
            "<div style='font-size:70px;color:#a855f7'>" +
            "&#9679;</div>" +
            "<h2>Waiting for my AI engine</h2>" +
            "<p>Start Zeena's server in Termux, " +
            "then tap reconnect.</p>" +
            "<a style='display:inline-block;" +
            "padding:16px;background:#7135ad;" +
            "color:white;border-radius:20px;" +
            "text-decoration:none' href='" + URL +
            "'>Reconnect</a>" +
            "<p>Zeena Mobile V0.3</p>" +
            "</body></html>";

        web.loadDataWithBaseURL(
            URL, html, "text/html", "UTF-8", null);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
