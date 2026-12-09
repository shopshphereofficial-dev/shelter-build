# Pocket AI Studio

Original Android app for local, offline-first AI.

## 0.2.0 milestone
- Kotlin + Jetpack Compose interface.
- On-device GGUF chat integration using the llama.cpp Android AAR.
- Model downloader for Qwen2.5-0.5B-Instruct Q4_0 (429 MB).
- SHA-256 verification before loading the downloaded model.
- Model stored in app-private external files storage.
- No account, analytics, cloud inference or conversation upload.

## Build and licensing
The app uses dev.ffmpegkit-maintained:llama-android:0.1.1 (MIT wrapper; llama.cpp is MIT and the AAR bundles third-party notices). The starter model is fetched from the official Qwen Hugging Face repository, which declares Apache-2.0. Model weights are not bundled in this APK.

## Device notes
The starter model is a 0.5B Q4_0 GGUF. It is a small smoke-test model, not a flagship-quality assistant. This AAR uses CPU/NEON; no Adreno Vulkan acceleration is claimed. Test speed and thermals on the target phone.

## Not implemented
Image generation and video generation are not included in 0.2.0. They require a separate mobile diffusion/video pipeline and their own model licence review.

Package: com.utilitynest.pocketai
