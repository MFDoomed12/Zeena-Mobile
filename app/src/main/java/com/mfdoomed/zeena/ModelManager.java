package com.mfdoomed.zeena;

import android.content.Context;
import android.net.Uri;
import java.io.*;
import java.security.MessageDigest;

public final class ModelManager {

    private static final String MODEL_NAME =
        "Qwen3-1.7B-Q4_K_M.gguf";

    private static final long EXPECTED_SIZE =
        1282439264L;

    private static final String EXPECTED_HASH =
        "d2387ca2dbfee2ffabce7120d3770dadca0b293052bc2f0e138fdc940d9bc7b5";

    public interface Progress {
        void update(int percent);
    }

    private ModelManager() {}

    public static File modelFile(Context context) {
        return new File(
            new File(context.getFilesDir(), "models"),
            MODEL_NAME
        );
    }

    static void verifyInstalled(Context context)throws IOException {Guardian.verifyOnce(modelFile(context),EXPECTED_HASH,EXPECTED_SIZE);}

    public static boolean exists(Context context) {
        File file = modelFile(context);

        return file.isFile()
            && file.length() == EXPECTED_SIZE;
    }

    public static synchronized File importModel(
        Context context,
        Uri uri,
        Progress progress
    ) throws Exception {

        File target = modelFile(context);
        File directory = target.getParentFile();

        if (!directory.isDirectory()
            && !directory.mkdirs()) {
            throw new IOException(
                "Cannot create model directory"
            );
        }

        File temporary = new File(
            directory, MODEL_NAME + ".partial"
        );

        if (temporary.exists()
            && !temporary.delete()) {
            throw new IOException(
                "Cannot remove incomplete import"
            );
        }

        if (directory.getUsableSpace()
            < EXPECTED_SIZE + 134217728L) {
            throw new IOException(
                "Insufficient storage for AI model"
            );
        }

        MessageDigest digest =
            MessageDigest.getInstance("SHA-256");

        long copied = 0;
        int previous = -1;

        try {
            try (
                InputStream raw = context
                    .getContentResolver()
                    .openInputStream(uri);

                FileOutputStream output =
                    new FileOutputStream(temporary)
            ) {
                if (raw == null) {
                    throw new IOException(
                        "Cannot open selected model"
                    );
                }

                BufferedInputStream input =
                    new BufferedInputStream(raw);

                byte[] buffer = new byte[1048576];
                int count;

                while ((count = input.read(buffer)) != -1) {

                    copied += count;

                    if (copied > EXPECTED_SIZE) {
                        throw new IOException(
                            "Incorrect model size"
                        );
                    }

                    digest.update(buffer, 0, count);
                    output.write(buffer, 0, count);

                    int percent = (int)(
                        copied * 100L / EXPECTED_SIZE
                    );

                    if (progress != null
                        && percent != previous) {

                        previous = percent;
                        progress.update(percent);
                    }
                }

                output.getFD().sync();
            }

            if (copied != EXPECTED_SIZE) {
                throw new IOException(
                    "Incomplete or incorrect model"
                );
            }

            StringBuilder hash = new StringBuilder();

            for (byte b : digest.digest()) {
                hash.append(String.format(
                    java.util.Locale.ROOT,
                    "%02x", b & 255
                ));
            }

            if (!EXPECTED_HASH.equals(hash.toString())) {
                throw new IOException(
                    "Model integrity verification failed"
                );
            }

            Guardian.invalidate(target);
            if (!temporary.renameTo(target)) {
                throw new IOException(
                    "Cannot finalise model import"
                );
            }

            return target;

        } finally {
            if (temporary.exists()) {
                temporary.delete();
            }
        }
    }
}
