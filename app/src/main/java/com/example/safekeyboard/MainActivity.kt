
package com.example.safekeyboard

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private val executor = Executors.newSingleThreadExecutor()

    private var classifier: ToxicityClassifier? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }

        val input = EditText(this).apply {
            hint = "Enter a sentence to test"
            minLines = 2
        }

        val button = Button(this).apply {
            text = "Analyze Text"
        }

        val result = TextView(this).apply {
            text = "WORDLOCK AI results will appear here."
            textSize = 16f
            setPadding(0, 24, 0, 0)
        }

        layout.addView(input)
        layout.addView(button)
        layout.addView(result)

        setContentView(layout)

        button.setOnClickListener {

            val message = input.text.toString().trim()

            if (message.isEmpty()) {
                result.text = "Please enter some text."
                return@setOnClickListener
            }

            button.isEnabled = false
            result.text = "Analyzing..."

            executor.execute {

                try {

                    if (classifier == null) {
                        classifier = ToxicityClassifier(this)
                        classifier!!.loadModel()
                    }

                    val scores = classifier!!.predict(message)

                    runOnUiThread {

                        result.text = scores.entries.joinToString(
                            separator = "\n"
                        ) { (label, score) ->
                            "$label: ${"%.4f".format(score)}"
                        }

                        button.isEnabled = true
                    }

                } catch (e: Exception) {

                    runOnUiThread {
                        result.text = "Error: ${e.message}"
                        button.isEnabled = true
                    }

                }
            }
        }
    }

    override fun onDestroy() {
        executor.execute {
            classifier?.close()
            classifier = null
        }

        executor.shutdown()
        super.onDestroy()
    }
}
