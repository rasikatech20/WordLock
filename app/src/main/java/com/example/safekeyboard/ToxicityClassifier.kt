
package com.example.safekeyboard
import ai.onnxruntime.OnnxTensor
import java.nio.LongBuffer
import kotlin.math.exp
import org.json.JSONArray
import android.content.Context
import android.util.Log
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File

class ToxicityClassifier(context: Context) {

    private val appContext = context.applicationContext
    //loads tokenizer
    private val tokenizer = WordPieceTokenizer(appContext)
    //loads 7 categories
    private val labels: List<String> =
        appContext.assets.open("label_order.json")
            .bufferedReader()
            .use {
                val json = JSONArray(it.readText())
                (0 until json.length()).map { index ->
                    json.getString(index)
                }
            }
    // ONNX Runtime environment
    private val environment = OrtEnvironment.getEnvironment()

    // Holds our loaded AI model
    private var session: OrtSession? = null

    private var sessionOptions: OrtSession.SessionOptions? = null

    fun loadModel() {

        // Avoid loading the model more than once
        if (session != null) return

        Log.d("WORDLOCK", "Loading AI model...")

        // Location inside the app's private storage
        val modelFile = File(
            appContext.filesDir,
            "model_int8.onnx"
        )

        // Copy model from assets if it isn't already stored
        if (!modelFile.exists() || modelFile.length() == 0L) {

            appContext.assets.open("model_int8.onnx").use { input ->

                modelFile.outputStream().use { output ->
                    input.copyTo(output)
                }

            }
        }

        // Create ONNX Runtime session
        val options = OrtSession.SessionOptions()

        try {

            val loadedSession = environment.createSession(
                modelFile.absolutePath,
                options
            )

            sessionOptions = options
            session = loadedSession

            Log.d("WORDLOCK", "AI model loaded successfully!")

            Log.d(
                "WORDLOCK",
                "Inputs: ${loadedSession.inputNames}"
            )

            Log.d(
                "WORDLOCK",
                "Outputs: ${loadedSession.outputNames}"
            )

        } catch (e: Exception) {

            options.close()
            throw e

        }
    }

    fun predict(text: String): Map<String, Float> {

        val currentSession = session
            ?: error("Model not loaded. Call loadModel() first.")

        // Convert sentence into numerical tokens
        val encoded = tokenizer.encode(text)

        val shape = longArrayOf(1, 128)

        // Create ONNX input tensors
        val inputIdsTensor = OnnxTensor.createTensor(
            environment,
            LongBuffer.wrap(encoded.inputIds),
            shape
        )

        val attentionMaskTensor = OnnxTensor.createTensor(
            environment,
            LongBuffer.wrap(encoded.attentionMask),
            shape
        )

        try {

            val inputs = mapOf(
                "input_ids" to inputIdsTensor,
                "attention_mask" to attentionMaskTensor
            )

            // Run the AI model
            currentSession.run(inputs).use { result ->

                val logits = result
                    .get("logits")
                    .get()
                    .value as Array<FloatArray>

                // Convert logits into probabilities
                val probabilities = logits[0].map { value ->

                    (1.0 / (1.0 + exp(-value.toDouble()))).toFloat()

                }

                // Return category and corresponding score
                return labels.zip(probabilities).toMap()
            }

        } finally {

            inputIdsTensor.close()
            attentionMaskTensor.close()

        }
    }

    fun close() {
        session?.close()
        session = null

        sessionOptions?.close()
        sessionOptions = null
    }
}
