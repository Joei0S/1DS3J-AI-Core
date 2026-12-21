package com.joesiri.oneds3j.app

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import java.util.concurrent.Executors

/** Provider settings. Keys are encrypted at rest by Android Keystore. */
class ApiSettingsActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var providerInput: Spinner
    private lateinit var keyInput: EditText
    private lateinit var modelInput: EditText
    private lateinit var status: TextView
    private val store by lazy { ApiSecretStore(this) }
    private val providers = listOf("openai", "gemini")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = BG
        window.navigationBarColor = BG

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(BG, Color.rgb(14, 28, 43)))
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        body.addView(text("1DS3J  /  AI SETTINGS", 11f, CYAN, true))
        body.addView(text("Provider manager", 27f, WHITE, true))
        body.addView(text("Save keys on this phone, then test the real provider connection.", 13f, MUTED, false))
        body.addView(text("PROVIDER", 10f, CYAN, true))
        providerInput = Spinner(this).apply {
            adapter = ArrayAdapter(this@ApiSettingsActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("OpenAI", "Google Gemini", "Cloud Gateway"))
            setSelection(providers.indexOf(store.activeProvider).coerceAtLeast(0))
        }
        body.addView(providerInput, params(52))

        body.addView(text("API SECRET", 10f, CYAN, true))
        keyInput = EditText(this).apply {
            hint = "Paste API key (hidden)"
            setHintTextColor(MUTED); setTextColor(WHITE); textSize = 14f
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setPadding(dp(14), dp(12), dp(14), dp(12)); background = fieldBackground()
        }
        body.addView(keyInput, params(54))

        body.addView(text("MODEL ID", 10f, CYAN, true))
        modelInput = EditText(this).apply {
            setText(store.modelFor(store.activeProvider)); setTextColor(WHITE); textSize = 14f
            setPadding(dp(14), dp(12), dp(14), dp(12)); background = fieldBackground()
            hint = "Enter provider model ID"
        }
        body.addView(modelInput, params(52))

        status = text(
            if (store.keyFor(store.activeProvider).isNotBlank()) "A key is saved for this provider." else "No key saved for this provider.",
            12f, MUTED, true
        )
        status.background = fieldBackground()
        status.setPadding(dp(12), dp(12), dp(12), dp(12))
        body.addView(status, params(ViewGroup.LayoutParams.WRAP_CONTENT))

        providerInput.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                val provider = providers[position]
                store.activeProvider = provider
                modelInput.setText(store.modelFor(provider))
                keyInput.text.clear()
                keyInput.hint = if (store.keyFor(provider).isNotBlank()) "A key is saved. Paste to replace it." else "Paste API key (hidden)"
                setStatus(if (store.keyFor(provider).isNotBlank()) "Saved key found for ${provider.uppercase()}." else "No key saved for ${provider.uppercase()}.", MUTED)
            }
        }

        body.addView(button("SAVE PROVIDER SETTINGS") {
            val provider = selectedProvider()
            val key = keyInput.text.toString().trim()
            val model = modelInput.text.toString().trim()
            if (model.isBlank()) {
                setStatus("Enter a model ID before saving.", AMBER)
                return@button
            }
            if (key.isNotEmpty()) {
                store.saveKey(provider, key)
            } else if (store.keyFor(provider).isBlank()) {
                setStatus("Paste an API key before saving this provider.", AMBER)
                return@button
            }
            store.saveModel(provider, model)
            store.activeProvider = provider
            keyInput.text.clear()
            keyInput.hint = "Key saved. Paste here only to replace it."
            setStatus("SAVED SECURELY • ${provider.uppercase()}", MINT)
        })
        body.addView(button("TEST SAVED / ENTERED KEY") {
            val provider = selectedProvider()
            val candidate = keyInput.text.toString().trim().ifEmpty { store.keyFor(provider) }
            val model = modelInput.text.toString().trim()
            if (candidate.isBlank()) {
                setStatus("Save or enter a key for ${provider.uppercase()} first.", AMBER)
            } else if (model.isBlank()) {
                setStatus("Enter a model ID first.", AMBER)
            } else {
                setStatus("Testing ${provider.uppercase()} over HTTPS…", MUTED)
                executor.execute {
                    try {
                        OpenAiBackendClient(BuildConfig.AI_BACKEND_URL).validateApiKey(candidate, model, provider)
                        runOnUiThread { setStatus("CONNECTED • ${provider.uppercase()} ACCEPTED", MINT) }
                    } catch (e: Exception) {
                        runOnUiThread { setStatus("NOT CONNECTED • ${e.message ?: "Check key, model, internet, and quota"}", AMBER) }
                    }
                }
            }
        })
        body.addView(button("REMOVE SELECTED KEY") {
            val provider = selectedProvider()
            store.clearKey(provider)
            keyInput.text.clear()
            setStatus("Removed saved ${provider.uppercase()} key from this phone.", AMBER)
        })
        body.addView(text(
            "OpenAI and Gemini use direct HTTPS requests. Your key is encrypted on this device and sent only to the provider you choose. Compare All may make multiple billable requests. No API key is included in this app.",
            11f, MUTED, false
        ))
        root.addView(button("← BACK") { finish() })
        setContentView(root)
    }

    private fun selectedProvider() = providers[providerInput.selectedItemPosition.coerceIn(0, providers.lastIndex)]
    private fun setStatus(message: String, color: Int) { status.text = message; status.setTextColor(color) }

    private fun text(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.START; setPadding(0, dp(7), 0, dp(7))
    }
    private fun params(height: Int) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height).apply { bottomMargin = dp(10) }
    private fun fieldBackground() = GradientDrawable().apply {
        setColor(Color.rgb(22, 39, 56)); cornerRadius = dp(16).toFloat(); setStroke(dp(1), STROKE)
    }
    private fun button(value: String, click: () -> Unit) = Button(this).apply {
        text = value; isAllCaps = false; textSize = 13f; setTextColor(BG)
        background = GradientDrawable().apply { setColor(CYAN); cornerRadius = dp(16).toFloat() }
        setOnClickListener { click() }; layoutParams = params(54)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() { executor.shutdownNow(); super.onDestroy() }

    companion object {
        private val BG = Color.rgb(5, 11, 20)
        private val CYAN = Color.rgb(98, 220, 246)
        private val MINT = Color.rgb(110, 235, 190)
        private val AMBER = Color.rgb(255, 190, 102)
        private val WHITE = Color.rgb(239, 247, 255)
        private val MUTED = Color.rgb(150, 171, 191)
        private val STROKE = Color.rgb(49, 78, 98)
    }
}
