
package com.example.safekeyboard

import android.inputmethodservice.InputMethodService
import android.util.Log
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.widget.Button
import android.widget.LinearLayout
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.TextView
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors
import kotlin.math.max

class KeyboardService : InputMethodService() {

    private val typedText = StringBuilder()

    // AI components
    private val aiExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private var classifier: ToxicityClassifier? = null
    private var isModelReady = false
    private var statusView: TextView? = null

    private var isAnalyzing = false

    private val replacementMessage =
        "This kind of language is not allowed."

    // Initial demonstration threshold.
    // These values must be calibrated with test data.
    private val toxicityThreshold = 0.50f
    private val severeToxicityThreshold = 0.50f
    private val insultThreshold = 0.50f
    private val threatThreshold = 0.50f
    private val identityAttackThreshold = 0.50f
    private val obsceneThreshold = 0.50f
    private val sexualExplicitThreshold = 0.50f

    override fun onCreate() {
        super.onCreate()

        Log.d("WORDLOCK", "Keyboard service created")

        aiExecutor.execute {
            try {
                val ai = ToxicityClassifier(this)
                ai.loadModel()

                classifier = ai
                isModelReady = true

                Log.d("WORDLOCK", "AI is ready!")

                mainHandler.post {
                    updateStatus("PROTECTED")
                }

            } catch (e: Exception) {
                Log.e("WORDLOCK", "Model loading failed", e)

                mainHandler.post {
                    updateStatus("AI ERROR")
                }
            }
        }
    }

    override fun onEvaluateInputViewShown(): Boolean {
        super.onEvaluateInputViewShown()
        return true
    }

    override fun onStartInputView(
        info: EditorInfo?,
        restarting: Boolean
    ) {
        super.onStartInputView(info, restarting)

        typedText.clear()

        Log.d("WORDLOCK", "Keyboard view started")
    }

    private fun getCurrentText(): String {
        val connection = currentInputConnection ?: return ""

        val extractedText = connection.getExtractedText(
            ExtractedTextRequest(),
            0
        )

        return extractedText?.text?.toString() ?: ""
    }

    private fun getActionKeyLabel(): String {
        val action = currentInputEditorInfo?.imeOptions
            ?.and(EditorInfo.IME_MASK_ACTION)
            ?: EditorInfo.IME_ACTION_NONE

        return when (action) {
            EditorInfo.IME_ACTION_SEARCH -> "🔍"
            EditorInfo.IME_ACTION_SEND -> "SEND"
            EditorInfo.IME_ACTION_GO -> "GO"
            EditorInfo.IME_ACTION_NEXT -> "NEXT"
            EditorInfo.IME_ACTION_DONE -> "DONE"
            else -> "ENTER"
        }
    }

    // Called when the user presses the action key
    private fun handleActionKey() {

        val action = currentInputEditorInfo?.imeOptions
            ?.and(EditorInfo.IME_MASK_ACTION)
            ?: EditorInfo.IME_ACTION_NONE

        // Only moderate message-submission actions.
        // Search, Next and Enter retain their normal behaviour.
        val supportedActions = setOf(
            EditorInfo.IME_ACTION_SEND,
            EditorInfo.IME_ACTION_SEARCH,
            EditorInfo.IME_ACTION_GO,
            EditorInfo.IME_ACTION_DONE
        )

        if (action !in supportedActions) {
            performEditorAction(action)
            return
        }

        if (isAnalyzing) return

        val connection = currentInputConnection ?: return

        val message = getCurrentText().trim()

        if (message.isEmpty()) {
            performEditorAction(action)
            return
        }

        if (!isModelReady || classifier == null) {
            updateStatus("AI NOT READY")
            return
        }

        isAnalyzing = true
        updateStatus("ANALYZING...")

        aiExecutor.execute {

            try {
                val scores = classifier!!.predict(message)

                val flagged = isMessageFlagged(scores)

                mainHandler.post {

                    isAnalyzing = false

                    val activeConnection = currentInputConnection

                    // Make sure we are still in the same input field.
                    if (activeConnection !== connection) {
                        return@post
                    }

                    // Make sure the user hasn't changed the message.
                    if (getCurrentText().trim() != message) {
                        updateStatus("TEXT CHANGED")
                        return@post
                    }

                    if (flagged) {

                        replaceEntireMessage(
                            connection,
                            message,
                            replacementMessage
                        )

                        updateStatus("MESSAGE REPLACED")

                        Log.d(
                            "WORDLOCK",
                            "Flagged message replaced"
                        )

                    } else {

                        updateStatus("PROTECTED")

                        Log.d(
                            "WORDLOCK",
                            "Message passed moderation"
                        )

                        performEditorAction(action)
                    }
                }

            } catch (e: Exception) {

                Log.e("WORDLOCK", "Prediction failed", e)

                mainHandler.post {
                    isAnalyzing = false
                    updateStatus("AI ERROR")
                }
            }
        }
    }

    private fun isMessageFlagged(
        scores: Map<String, Float>
    ): Boolean {

        return (scores["toxicity"] ?: 0f) >= toxicityThreshold ||
                (scores["severe_toxicity"] ?: 0f) >= severeToxicityThreshold ||
                (scores["insult"] ?: 0f) >= insultThreshold ||
                (scores["threat"] ?: 0f) >= threatThreshold ||
                (scores["identity_attack"] ?: 0f) >= identityAttackThreshold ||
                (scores["obscene"] ?: 0f) >= obsceneThreshold ||
                (scores["sexual_explicit"] ?: 0f) >= sexualExplicitThreshold
    }

    private fun replaceEntireMessage(
        connection: InputConnection,
        originalMessage: String,
        replacement: String
    ) {

        val currentText = getCurrentText()

        if (currentText.trim() != originalMessage) {
            updateStatus("TEXT CHANGED")
            return
        }

        val extracted = connection.getExtractedText(
            ExtractedTextRequest(),
            0
        ) ?: run {
            updateStatus("TEXT UNAVAILABLE")
            return
        }

        // Only replace when the complete field is selected as expected.
        // Extracted text may be partial or unavailable in some apps.
        if (extracted.startOffset != 0 ||
            extracted.selectionStart < 0 ||
            extracted.selectionEnd < 0 ||
            extracted.selectionStart != extracted.text.length ||
            extracted.selectionEnd != extracted.text.length
        ) {
            updateStatus("CANNOT REPLACE")
            return
        }

        connection.beginBatchEdit()

        try {
            connection.setSelection(
                0,
                extracted.text.length
            )

            connection.commitText(replacement, 1)

        } finally {
            connection.endBatchEdit()
        }
    }

    private fun performEditorAction(action: Int) {

        when (action) {

            EditorInfo.IME_ACTION_SEND,
            EditorInfo.IME_ACTION_GO,
            EditorInfo.IME_ACTION_NEXT,
            EditorInfo.IME_ACTION_DONE,
            EditorInfo.IME_ACTION_SEARCH -> {

                currentInputConnection?.performEditorAction(action)
            }

            else -> {
                typedText.append("\n")
                currentInputConnection?.commitText("\n", 1)
            }
        }
    }

    private fun updateStatus(message: String) {
        statusView?.text = message
    }

    override fun onCreateInputView(): View {

        Log.d("WORDLOCK", "Keyboard view created")

        val keyboard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(16, 24, 39))
            setPadding(6, 12, 6, 24)

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        // Top toolbar
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(4), dp(12), dp(4))

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(42)
            )
        }

        val title = TextView(this).apply {
            text = "🛡 WORDLOCK"
            textSize = 15f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        toolbar.addView(
            title,
            LinearLayout.LayoutParams(0, dp(36), 1f)
        )

        val status = TextView(this).apply {
            text = if (isModelReady) "PROTECTED" else "LOADING AI"
            textSize = 10f
            setTextColor(Color.rgb(100, 170, 255))
        }

        statusView = status

        toolbar.addView(status)
        keyboard.addView(toolbar)

        // Keyboard rows
        val rows = listOf(
            "QWERTYUIOP",
            "ASDFGHJKL",
            "ZXCVBNM"
        )

        for (row in rows) {

            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            for (letter in row) {
                val key = createKey(letter.toString(), weight = 1f)
                rowLayout.addView(key)
            }

            keyboard.addView(rowLayout)
        }

        // Bottom row
        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val spaceKey = createKey("SPACE", weight = 2f).apply {
            setOnClickListener {
                typedText.append(" ")
                currentInputConnection?.commitText(" ", 1)
            }
        }

        val backspaceKey = createKey("⌫", weight = 1f).apply {
            setOnClickListener {
                if (typedText.isNotEmpty()) {
                    typedText.deleteCharAt(typedText.length - 1)
                }

                currentInputConnection?.deleteSurroundingText(1, 0)
            }
        }

        val enterKey = createKey(
            getActionKeyLabel(),
            weight = 1f,
            isAccent = true
        ).apply {
            setOnClickListener {
                handleActionKey()
            }
        }

        bottomRow.addView(spaceKey)
        bottomRow.addView(backspaceKey)
        bottomRow.addView(enterKey)

        keyboard.addView(bottomRow)

        return keyboard
    }

    private fun createKey(
        letter: String,
        weight: Float,
        isAccent: Boolean = false
    ): Button {

        val param = LinearLayout.LayoutParams(
            0,
            dp(52),
            weight
        ).apply {
            setMargins(dp(3), dp(4), dp(3), dp(4))
        }

        val keyBackground = GradientDrawable().apply {
            setColor(
                if (isAccent) Color.rgb(22, 139, 255)
                else Color.rgb(38, 54, 77)
            )

            cornerRadius = dp(9).toFloat()
        }

        return Button(this).apply {
            text = letter
            textSize = 16f
            setTextColor(Color.WHITE)
            isAllCaps = false
            minHeight = 0
            minWidth = 0
            background = keyBackground
            layoutParams = param
            elevation = dp(2).toFloat()

            setOnClickListener {
                if (letter == "SPACE") {
                    typedText.append(" ")
                    currentInputConnection?.commitText(" ", 1)
                } else {
                    typedText.append(letter.lowercase())
                    currentInputConnection?.commitText(
                        letter.lowercase(),
                        1
                    )
                }
            }
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onDestroy() {

        aiExecutor.execute {
            classifier?.close()
            classifier = null
        }

        aiExecutor.shutdown()

        super.onDestroy()
    }
}
