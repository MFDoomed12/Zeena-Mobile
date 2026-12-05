package com.mfdoomed.zeena

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig

object GemmaEngine {

    private var engine: Engine? = null
    private var activeBackend = "None"

    @JvmStatic
    @Synchronized
    fun isReady(): Boolean {
        return engine != null
    }

    @JvmStatic
    @Synchronized
    fun backendName(): String {
        return activeBackend
    }

    @JvmStatic
    @Synchronized
    fun load(context: Context, path: String) {

        unload()

        var failure: Throwable? = null

        for (useGpu in listOf(true, false)) {

            var candidate: Engine? = null

            try {
                val config = EngineConfig(
                    modelPath = path,
                    backend = if (useGpu)
                        Backend.GPU()
                    else
                        Backend.CPU(),
                    cacheDir = context.cacheDir.absolutePath
                )

                val created = Engine(config)
                candidate = created
                created.initialize()

                engine = created
                activeBackend = if (useGpu)
                    "GPU"
                else
                    "CPU"

                return

            } catch (error: Exception) {
                failure = error

                try {
                    candidate?.close()
                } catch (_: Exception) {
                }

            } catch (error: LinkageError) {
                failure = error

                try {
                    candidate?.close()
                } catch (_: Exception) {
                }
            }
        }

        throw IllegalStateException(
            "Gemma initialization failed",
            failure
        )
    }

    @JvmStatic
    @Synchronized
    fun generate(prompt: String): String {

        val current = engine
            ?: throw IllegalStateException(
                "Gemma is not loaded"
            )

        current.createConversation().use { conversation ->

            val response = conversation.sendMessage(prompt)
                .toString()
                .trim()

            check(response.isNotEmpty()) {
                "Gemma returned an empty response"
            }

            return response
        }
    }

    @JvmStatic
    @Synchronized
    fun selfTest(): String {
        return generate(
            "Reply with exactly: ZEENA READY"
        )
    }

    @JvmStatic
    @Synchronized
    fun unload() {

        val previous = engine

        engine = null
        activeBackend = "None"

        previous?.close()
    }
}
