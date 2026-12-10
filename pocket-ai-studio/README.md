# Pocket AI Studio

Independent Android app for local, offline-first AI. Package: `com.utilitynest.pocketai`.

## Version 0.3.1
- Kotlin + Jetpack Compose dark/neon interface.
- On-device GGUF chat using the llama.cpp Android AAR.
- Qwen2.5-0.5B-Instruct Q4_0 downloader with SHA-256 verification.
- Text-to-image generation using MNN Diffusion and Stable Diffusion 1.5.
- OpenCL backend selected for Adreno-class Android GPUs.
- Image model downloads to app-private storage; after download, generation is designed to run offline.
- Native JNI errors are converted to visible app errors; required model files and output image are checked before reporting success.
- Generated images can be saved to the Pictures gallery.
- No account, analytics, cloud inference or conversation upload.

## Image model
The app downloads the MNN-converted Stable Diffusion 1.5 package from `LlamaPal/Stable-Diffusion-1.5-MNN` on Hugging Face (approximately 1.2 GB). It includes the MNN graphs, external weight files and tokenizer. The model package declares Apache-2.0; the underlying Stable Diffusion 1.5 weights are subject to CreativeML OpenRAIL-M terms. Review the upstream model card and licence before redistribution or commercial deployment.

The native runtime is built from Alibaba MNN with `MNN_BUILD_DIFFUSION=ON`, `MNN_BUILD_LLM=ON`, and OpenCL enabled. Native source and JNI integration are isolated to this app module. MNN is Apache-2.0.

## Build
GitHub Actions checks out MNN, builds its arm64 Android runtime, then builds the APK with JDK 17, Android SDK 36 and NDK 27.2.12479018. The image pipeline currently targets arm64-v8a only.

## Device limitations
- Stable Diffusion 1.5 output is fixed at 512×512.
- The first image-model download is approximately 1.2 GB and requires additional free space for temporary files.
- Image generation can be slow and thermally demanding on Snapdragon 888; the actual iQOO 9 runtime must be tested. OpenCL support depends on the device driver.
- No NPU acceleration is claimed.
- Negative prompts, image-to-image and video generation are not implemented.
- This is a debug APK, not a Play Store release.

## Other components
- Chat runtime: `dev.ffmpegkit-maintained:llama-android:0.1.1` (MIT wrapper / llama.cpp MIT).
- Chat model: Qwen2.5-0.5B-Instruct Q4_0 (Apache-2.0).
- Image runtime: Alibaba MNN (Apache-2.0).
- Image model: Stable Diffusion 1.5 (CreativeML OpenRAIL-M model terms; MNN conversion package declares Apache-2.0).
