package com.mfdoomed.zeena

import android.content.Context
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.MessageCallback
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import java.util.function.Consumer
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig

object GemmaEngine {

    private var engine: Engine? = null
    private var activeBackend = "None"
    private var appContext: Context? = null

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

        appContext = context.applicationContext

        for (useGpu in listOf(false)) {

            var candidate: Engine? = null

            try {
                val config = EngineConfig(
                    modelPath = path,
                    backend = if (useGpu)
                        Backend.GPU()
                    else
                        Backend.CPU(),
                    maxNumTokens = 2048,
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
    fun generateStreaming(
        prompt: String,
        update: Consumer<String>
    ): String {

        val current = engine
            ?: throw IllegalStateException(
                "Gemma is not loaded"
            )

        current.createConversation().use { conversation ->

            val done = CountDownLatch(1)
            val failure = AtomicReference<Throwable?>(null)
            val output = StringBuilder()
            var lastUpdate = 0L
            var cumulative = false

            conversation.sendMessageAsync(
                prompt,
                object : MessageCallback {

                    override fun onMessage(message: Message) {
                        synchronized(output) {
                            val chunk = message.toString()
                            val previous = output

                            if (previous.isNotEmpty() &&
                                chunk.length > previous.length &&
                                chunk.length >= previous.length && (0 until previous.length).all { chunk[it] == previous[it] }) {
                                cumulative = true
                            }

                            if (cumulative &&
                                chunk.length >= previous.length && (0 until previous.length).all { chunk[it] == previous[it] }) {
                                output.setLength(0)
                                output.append(chunk)
                            } else {
                                output.append(chunk)
                            }
                            val now = android.os.SystemClock.elapsedRealtime()

                            if (now - lastUpdate >= 150L) {
                                lastUpdate = now
                                update.accept(output.toString())
                            }
                        }
                    }

                    override fun onDone() {
                        done.countDown()
                    }

                    override fun onError(throwable: Throwable) {
                        failure.set(throwable)
                        done.countDown()
                    }
                }
            )

            val context = appContext
                ?: throw IllegalStateException(
                    "Gemma context unavailable"
                )

            GuardianLive(
                context,
                120000L,
                Runnable {
                    if (done.count != 0L) {
                        conversation.cancelProcess()
                    }
                }
            ).use { guardian ->

                while (!done.await(1L, TimeUnit.SECONDS)) {
                    // Wait for native cancellation acknowledgement.
                }

                guardian.check()
            }

            failure.get()?.let {
                throw IllegalStateException(
                    "Gemma streaming failed", it
                )
            }

            val answer = synchronized(output) {
                output.toString().trim()
            }

            check(answer.isNotEmpty()) {
                "Gemma returned an empty response"
            }

            return answer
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
