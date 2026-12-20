package com.joesiri.oneds3j.app

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import java.util.concurrent.Executors

/** User-managed API key rotation screen. The secret is encrypted locally and never committed. */
class ApiSettingsActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var keyInput: EditText
    private lateinit var modelInput: EditText
    private lateinit var status: TextView
    private val store by lazy { ApiSecretStore(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(7, 12, 20)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 20)
            background = GradientDrawable().apply { setColor(Color.rgb(7, 12, 20)) }
        }
        root.addView(text("API SECRET MANAGER", 12f, CYAN, true))
        root.addView(text("Add or replace your provider key", 23f, WHITE, true))
        root.addView(text("Your key is encrypted with Android Keystore on this device. It is sent only to your local 1DS3J bridge when you chat.", 13f, MUTED, false))
        root.addView(text("API SECRET", 11f, CYAN, true))
        keyInput = EditText(this).apply {
            hint = if (store.apiKey.isNotEmpty()) "A key is saved. Paste a replacement here." else "Paste your API key"
            setHintTextColor(MUTED); setTextColor(WHITE); textSize = 14f
            inputType = 0x00000081
            setPadding(14, 12, 14, 12)
            background = rounded()
        }
        root.addView(keyInput, params(54))
        root.addView(text("MODEL", 11f, CYAN, true))
        modelInput = EditText(this).apply {
            setText(store.model); setTextColor(WHITE); textSize = 14f
            setPadding(14, 12, 14, 12); background = rounded()
            hint = "e.g. gpt-4.1-mini"
        }
        root.addView(modelInput, params(52))
        root.addView(button("SAVE / REPLACE SECRET") {
            val key = keyInput.text.toString().trim()
            val model = modelInput.text.toString().trim()
            if (key.isNotEmpty()) store.apiKey = key
            if (model.isNotEmpty()) store.model = model
            keyInput.text.clear()
            keyInput.hint = if (store.apiKey.isNotEmpty()) "Secret saved. Paste here to replace it." else "Paste your API key"
            status.text = if (store.apiKey.isNotEmpty()) "SAVED SECURELY ON THIS DEVICE" else "No API secret saved"
            status.setTextColor(GREEN)
        })
        root.addView(button("TEST API CONNECTION") {
            val candidate = keyInput.text.toString().trim().ifEmpty { store.apiKey }
            val model = modelInput.text.toString().trim().ifEmpty { store.model }
            if (candidate.isBlank()) {
                status.text = "Add an API secret first."
            } else {
                status.text = "Testing with provider…"
                executor.execute {
                    try {
                        OpenAiBackendClient(BuildConfig.AI_BACKEND_URL).validateApiKey(candidate, model)
                        runOnUiThread { status.text = "CONNECTED • API KEY ACCEPTED"; status.setTextColor(GREEN) }
                    } catch (e: Exception) {
                        runOnUiThread { status.text = "NOT CONNECTED • ${e.message ?: "Check key, model, account and internet"}"; status.setTextColor(AMBER) }
                    }
                }
            }
        })
        root.addView(button("REMOVE SAVED SECRET") {
            store.clear()
            keyInput.text.clear()
            keyInput.hint = "Paste your API key"
            status.text = "Saved secret removed from this device."
            status.setTextColor(AMBER)
        })
        status = text(if (store.apiKey.isNotEmpty()) "SECRET SAVED • READY TO TEST" else "NO SECRET SAVED", 12f, MUTED, true)
        root.addView(status)
        root.addView(text("Security: never share your key in chat or screenshots. API usage may cost money; use only with the account owner's approval.", 11f, MUTED, false))
        root.addView(button("← BACK") { finish() })
        setContentView(root)
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.START; setPadding(0, 8, 0, 8)
    }
    private fun params(height: Int) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height).apply { bottomMargin = 10 }
    private fun rounded() = GradientDrawable().apply { setColor(Color.rgb(25,39,56)); cornerRadius = 16f; setStroke(1, Color.rgb(43,70,88)) }
    private fun button(value: String, click: () -> Unit) = Button(this).apply {
        text = value; isAllCaps = false; setTextColor(Color.rgb(7,12,20))
        background = GradientDrawable().apply { setColor(CYAN); cornerRadius = 16f }
        setOnClickListener { click() }
        layoutParams = params(52)
    }
    override fun onDestroy() { executor.shutdownNow(); super.onDestroy() }
    companion object {
        private val CYAN = Color.rgb(104,224,247)
        private val GREEN = Color.rgb(111,231,190)
        private val AMBER = Color.rgb(255,190,102)
        private val WHITE = Color.rgb(235,243,250)
        private val MUTED = Color.rgb(151,169,188)
    }
}
