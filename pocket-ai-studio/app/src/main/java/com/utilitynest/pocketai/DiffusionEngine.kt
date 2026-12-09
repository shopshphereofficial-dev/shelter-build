package com.utilitynest.pocketai

interface DiffusionProgressListener {
    fun onProgress(progress: String?): Boolean
}

object DiffusionEngine {
    init { System.loadLibrary("mnnllmapp") }

    private external fun initNative(configPath: String, extraConfig: String): Long
    private external fun submitDiffusionNative(
        instanceId: Long,
        input: String,
        outputPath: String,
        iterNum: Int,
        randomSeed: Int,
        progressListener: DiffusionProgressListener
    ): HashMap<String, Any>?
    private external fun releaseNative(instanceId: Long)

    fun generate(
        modelDirectory: String,
        prompt: String,
        negativePrompt: String,
        outputPath: String,
        steps: Int,
        seed: Int,
        onProgress: (String) -> Unit
    ) {
        val ptr = initNative(modelDirectory, """{"diffusion_memory_mode":"0"}""")
        check(ptr != 0L) { "MNN diffusion could not initialise the model." }
        try {
            val fullPrompt = if (negativePrompt.isBlank()) prompt else "$prompt ### $negativePrompt"
            val result = submitDiffusionNative(ptr, fullPrompt, outputPath, steps, seed,
                object : DiffusionProgressListener {
                    override fun onProgress(progress: String?): Boolean {
                        if (!progress.isNullOrBlank()) onProgress.invoke(progress)
                        return false
                    }
                })
            check(result?.get("error") != true) {
                result?.get("message")?.toString() ?: "MNN image generation failed."
            }
        } finally {
            releaseNative(ptr)
        }
    }
}
