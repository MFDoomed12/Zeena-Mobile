package com.mfdoomed.zeena;

import android.os.Bundle;
import android.view.WindowManager;
import com.journeyapps.barcodescanner.CaptureActivity;

public final class UnityCaptureActivity
    extends CaptureActivity {

    @Override
    protected void onResume() {

        try {

            super.onResume();

        } catch (LinkageError | RuntimeException error) {

            android.util.Log.e(
                "ZeenaUnity",
                "Scanner initialisation failed",
                error
            );

            android.widget.Toast.makeText(
                this,
                "QR scanner unavailable. Try manual pairing.",
                android.widget.Toast.LENGTH_LONG
            ).show();

            setResult(RESULT_CANCELED);
            finish();
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        getWindow().addFlags(
            WindowManager.LayoutParams.FLAG_SECURE
        );
        super.onCreate(state);
    }
}
