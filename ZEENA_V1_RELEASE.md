# Zeena Mobile 1.0 — Horizon

Zeena is an Android assistant with on-device intelligence and optional offline speech recognition, developed by MFdoomed.

## Install

1. Download `app-release.apk` from this release (not a third-party mirror).
2. Install the APK using Android's package installer. If prompted, allow installs from that particular trusted browser or file manager; turn that allowance off afterwards. Existing Zeena users should update in place rather than uninstall.
3. Open Zeena, choose the recommended intelligence model and optionally offline voice recognition, then tap **Install Zeena**. Use Wi-Fi for the initial download. Stay in the app while it downloads; leaving it pauses setup. Interrupted downloads can be resumed where the model host supports HTTP byte ranges.
4. Guardian verifies the model and runs an intelligence self-test. If it reports a problem, retry or select a lighter model in Settings → Intelligence → Automatic model installation.
5. You can now chat offline. For speech input, tap the microphone and grant microphone access when prompted. Zeena replies in text.

## Compatibility

- Android 8.0 (API 26) or newer; ARM64 only. Native GPU support varies by device. This is the APK's installation minimum, not a guarantee of inference support.
- Preliminary setup threshold: at least 3 GiB of physical RAM reported by Android; Gemma recommended at 7 GiB or more. Qwen is the lighter option. Actual usable memory, CPU/GPU drivers and thermal conditions matter. Some devices meeting these thresholds may still be unable to run the models.
- Gemma: about 2.59 GB; Qwen: about 1.28 GB; optional Whisper: about 32 MB. Additional space is required for partial downloads, the application and runtime data. Setup reserves at least 512 MiB of space while installing each model.
- Models are downloaded from the original hosted repositories and checked against the exact allowlisted SHA-256 values before activation. No account is intended to be required for public model downloads; host availability, regional access and future repository changes are outside Zeena's control.

## Model sources and licensing

- [Gemma 4 E2B LiteRT-LM](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm): repository lists Apache-2.0. Revision `6e5c4f1e395deb959c494953478fa5cec4b8008f`.
- [Qwen3 1.7B GGUF](https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF): repository lists Apache-2.0. Revision `daeb8e2d528a760970442092f6bf1e55c3b659eb`, Q4_K_M.
- [Whisper Tiny English Q5_1](https://huggingface.co/ggerganov/whisper.cpp): repository lists MIT. File hash is pinned even if its hosting revision changes.

These are separately downloaded model files, not included in the APK. The application also uses third-party libraries; the maintainer must review their license and notice obligations before distribution. Imported character artwork is not intended to be included in the public APK.

## Optional artwork packs

In Settings → Appearance → Demon Slayer, choose **Import all Hashira artwork (ZIP)**. A pack contains exactly sixteen root-level PNGs: `hashira_outline_0.png` through `hashira_outline_7.png` and `hashira_eyes_0.png` through `hashira_eyes_7.png`. Indices: Shinobu, Tengen, Tokito, Sanemi, Mitsuri, Rengoku, Gyomei, Iguro. Each pair must have matching dimensions, transparency, and a maximum side of 1600 pixels. The importer validates all files before installing missing pairs, preserving any existing artwork. Only share artwork you have permission to distribute.

## Privacy and integrity

Internet permission is present for explicit model installation. Model requests do not include chat messages or microphone recordings. Normal inference is local. The app uses Android private storage; this is not a claim of end-to-end encryption or an independent security audit. Diagnostics and recovery are available in Settings. The APK is signed and the companion SHA-256 file can be used to verify downloaded bytes. Verify the signing identity against a trusted copy as well; a checksum hosted next to an APK is not a substitute for trusted signing identity.

## Maintainer release gate

Before publishing: test the signed build on an existing installation and a fresh compatible phone, including interrupted downloads and retries, model self-test, offline chat and speech, denial of microphone permission, and conversation retention. Check applicable dependency licenses/notices and repository visibility. Publish the exact tested signed APK and its SHA-256 file only after these checks pass. No automatic public release is made by the build workflow.
