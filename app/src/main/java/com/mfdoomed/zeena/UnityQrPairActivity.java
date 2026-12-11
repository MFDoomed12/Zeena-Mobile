package com.mfdoomed.zeena;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Toast;

import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import org.json.JSONObject;
import java.net.URI;

public final class UnityQrPairActivity extends Activity {

    private boolean pairing = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().addFlags(
            WindowManager.LayoutParams.FLAG_SECURE
        );

        if (NexusVault.paired(this)) {
            finish();
            return;
        }

        if (state == null) {
            IntentIntegrator scanner =
                new IntentIntegrator(this);

            scanner.setCaptureActivity(
                UnityCaptureActivity.class
            );

            scanner.setDesiredBarcodeFormats(
                java.util.Collections.singletonList("QR_CODE")
            );

            scanner.setPrompt(
                "Scan your Zeena Desktop QR code"
            );

            scanner.setOrientationLocked(true);
            scanner.setBarcodeImageEnabled(false);
            scanner.setBeepEnabled(false);
            scanner.setTimeout(120000L);

            scanner.initiateScan();
        }
    }

    @Override
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data
    ) {
        super.onActivityResult(
            requestCode,resultCode,data
        );

        IntentResult result =
            IntentIntegrator.parseActivityResult(
                requestCode,resultCode,data
            );

        if (result == null) return;

        if (result.getContents() == null) {
            finish();
            return;
        }

        final String payload = result.getContents();

        try {
            if (payload.length() > 4096)
                throw new SecurityException();

            JSONObject qr = new JSONObject(payload);

            if (!"zeena-nexus".equals(
                    qr.getString("protocol"))
                || !"0.2".equals(
                    qr.getString("version")))
                throw new SecurityException();

            if (!qr.getString("fingerprint")
                    .matches("[A-Fa-f0-9]{64}")
                || !qr.getString("pairing_secret")
                    .matches("[A-Za-z0-9_-]{43}"))
                throw new SecurityException();

            URI endpoint = new URI(
                qr.getString("endpoint")
            );

            if (!"https".equals(endpoint.getScheme())
                || endpoint.getHost() == null
                || endpoint.getUserInfo() != null
                || endpoint.getQuery() != null
                || endpoint.getFragment() != null
                || endpoint.getPort() < 1
                || endpoint.getPort() > 65535
                || !(endpoint.getPath().isEmpty()
                    || "/".equals(endpoint.getPath())))
                throw new SecurityException();

            new AlertDialog.Builder(this)
                .setTitle("Pair Zeena Desktop?")
                .setMessage(
                    "Desktop: " + endpoint.getHost()
                    + ":" + endpoint.getPort()
                    + "\n\nOnly connect to your trusted PC."
                )
                .setNegativeButton(
                    "Cancel",(d,w)->finish()
                )
                .setPositiveButton(
                    "Connect",(d,w)->pair(payload)
                )
                .setOnCancelListener(d->finish())
                .show();

        } catch (Exception e) {
            notifyUser("Invalid Zeena QR code");
            finish();
        }
    }

    private void pair(String payload) {
        if (pairing) return;
        pairing = true;

        AlertDialog progress =
            new AlertDialog.Builder(this)
                .setTitle("Project Unity")
                .setMessage("Connecting securely...")
                .setCancelable(false)
                .create();

        progress.show();

        Context app = getApplicationContext();

        new Thread(()->{
            boolean success;

            try {
                NexusPairing.pair(app,payload);
                success = true;
            } catch (Exception e) {
                success = false;
            }

            final boolean paired = success;

            runOnUiThread(()->{
                if (isFinishing() || isDestroyed())
                    return;

                progress.dismiss();

                notifyUser(paired
                    ? "Desktop paired securely"
                    : "Pairing failed. Generate a fresh QR code.");

                setResult(paired
                    ? RESULT_OK : RESULT_CANCELED);

                finish();
            });
        },"UnityPairing").start();
    }

    private void notifyUser(String message) {
        Toast.makeText(
            this,message,Toast.LENGTH_LONG
        ).show();
    }
}
