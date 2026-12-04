from pathlib import Path

p = Path(
    "app/src/main/java/com/mfdoomed/zeena/MainActivity.java"
)

original = p.read_text()
s = original

def patch(old, new):
    global s
    if s.count(old) != 1:
        raise RuntimeError(
            "Unexpected source: " + old[:80]
        )
    s = s.replace(old, new, 1)

patch(
    "ZEENA MOBILE V0.4 | MFdoomed",
    "ZEENA MOBILE V0.5 | MFdoomed"
)

patch(
    "long start=SystemClock.elapsedRealtime();",
    """long start=SystemClock.elapsedRealtime();

        String nativeAnswer =
            Intelligence.answer(this,value);

        if(nativeAnswer != null) {
            reply.setText(nativeAnswer);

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
        }"""
)

patch(
    '+"Be accurate and concise."',
    '''+"Answer the exact question asked. "
                        +"Be natural, accurate and concise. "
                        +"Do not invent facts or capabilities. "
                        +"Admit uncertainty when necessary. "
                        +"Respect explicit user corrections. "
                        +"Do not add unrelated calculations. "
                        +"You have no live internet access. "
                        +"Current device date and time: "
                        +Intelligence.awareness()'''
)

patch(
    '.put("temperature",0.6)',
    '.put("temperature",0.45)'
)

patch(
    'c.setReadTimeout(90000);',
    '''c.setReadTimeout(
                body == null ? 5000 : 90000
            );'''
)

patch(
    'if(answer.trim().isEmpty())',
    '''if(answer == null
                    || answer.trim().isEmpty()
                    || answer.trim().equals("null"))'''
)

backup = Path.home() / "ZeenaBackups"
backup.mkdir(exist_ok=True)

(backup / "MainActivity-v04.java").write_text(original)

p.write_text(s)

print("[PASS] V0.4 source backed up")
print("[PASS] Native intelligence routing integrated")
print("[PASS] Device clock awareness integrated")
print("[PASS] Accuracy instructions improved")
print("[PASS] Health check timeout improved")
print("[PASS] Empty response validation integrated")
print("[PASS] V0.5 source patch applied")
