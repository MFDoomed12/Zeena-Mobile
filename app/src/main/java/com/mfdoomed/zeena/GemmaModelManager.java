package com.mfdoomed.zeena;

import android.content.Context;
import android.net.Uri;
import java.io.*;
import java.security.MessageDigest;

public final class GemmaModelManager {

    public static final String MODEL_NAME =
        "gemma-4-E2B-it.litertlm";

    public static final long EXPECTED_SIZE =
        2588147712L;

    public static final String EXPECTED_HASH =
        "181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c";

    public interface Progress {
        void update(int percent);
    }

    public static File modelFile(Context context) {
        return new File(
            new File(context.getFilesDir(), "models"),
            MODEL_NAME
        );
    }

    public static boolean exists(Context context) {
        File file = modelFile(context);

        return file.isFile()
            && file.length() == EXPECTED_SIZE;
    }

    public static synchronized void importModel(
        Context context,
        Uri uri,
        Progress progress
    ) throws Exception {

        File target = modelFile(context);
        File directory = target.getParentFile();

        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException(
                "Cannot create model directory"
            );
        }

        File partial = new File(
            directory, MODEL_NAME + ".partial"
        );

        if (partial.exists() && !partial.delete()) {
            throw new IOException(
                "Cannot remove incomplete import"
            );
        }

        if (directory.getUsableSpace()
            < EXPECTED_SIZE + 536870912L) {
            throw new IOException(
                "Insufficient storage for Gemma"
            );
        }

        MessageDigest digest =
            MessageDigest.getInstance("SHA-256");

        long total = 0;
        int lastPercent = -1;

        try {

            try (
                InputStream input = context
                    .getContentResolver()
                    .openInputStream(uri);

                FileOutputStream output =
                    new FileOutputStream(partial)
            ) {

                if (input == null) {
                    throw new IOException(
                        "Cannot open selected model"
                    );
                }

                byte[] buffer = new byte[1024 * 1024];
                int count;

                while ((count = input.read(buffer)) != -1) {

                    total += count;

                    if (total > EXPECTED_SIZE) {
                        throw new IOException(
                            "Incorrect Gemma model size"
                        );
                    }

                    output.write(buffer, 0, count);
                    digest.update(buffer, 0, count);

                    int percent = (int)(
                        total * 100L / EXPECTED_SIZE
                    );

                    if (percent != lastPercent) {
                        lastPercent = percent;

                        if (progress != null) {
                            progress.update(
                                Math.min(percent, 99)
                            );
                        }
                    }
                }

                output.getFD().sync();
            }

            if (total != EXPECTED_SIZE) {
                throw new IOException(
                    "Incomplete or incorrect model"
                );
            }

            StringBuilder hash = new StringBuilder();

            for (byte value : digest.digest()) {
                hash.append(String.format(
                    java.util.Locale.ROOT,
                    "%02x",
                    value & 0xff
                ));
            }

            if (!EXPECTED_HASH.equals(hash.toString())) {
                throw new SecurityException(
                    "Gemma integrity verification failed"
                );
            }

            Guardian.invalidate(target);
            if (!partial.renameTo(target)) {
                throw new IOException(
                    "Cannot finalise model import"
                );
            }

            if (progress != null) {
                progress.update(100);
            }

        } finally {
            if (partial.exists()) {
                partial.delete();
            }
        }
    }
}
