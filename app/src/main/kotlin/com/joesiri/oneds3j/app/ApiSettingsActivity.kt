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
    private var lightTheme = true

    private val bg get() = if (lightTheme) Color.rgb(241, 247, 251) else Color.rgb(5, 11, 20)
    private val surface get() = if (lightTheme) Color.rgb(255, 255, 255) else Color.rgb(22, 39, 56)
    private val cyan get() = if (lightTheme) Color.rgb(22, 127, 164) else Color.rgb(98, 220, 246)
    private val mint get() = if (lightTheme) Color.rgb(20, 139, 105) else Color.rgb(110, 235, 190)
    private val amber get() = Color.rgb(198, 119, 27)
    private val white get() = if (lightTheme) Color.rgb(20, 38, 54) else Color.rgb(239, 247, 255)
    private val muted get() = if (lightTheme) Color.rgb(91, 111, 128) else Color.rgb(150, 171, 191)
    private val stroke get() = if (lightTheme) Color.rgb(205, 222, 234) else Color.rgb(49, 78, 98)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lightTheme = getSharedPreferences("launcher_ui", MODE_PRIVATE).getBoolean("light_theme", true)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(bg, if (lightTheme) Color.rgb(228, 240, 248) else Color.rgb(14, 28, 43)))
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        body.addView(text("1DS3J  /  AI SETTINGS", 11f, cyan, true))
        body.addView(text("Provider manager", 27f, white, true))
        body.addView(text("Save your key on this phone, then run a connection test.", 13f, muted, false))
        body.addView(text("PROVIDER", 10f, cyan, true))
        providerInput = Spinner(this).apply {
            adapter = ArrayAdapter(this@ApiSettingsActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("OpenAI", "Google Gemini"))
            setSelection(providers.indexOf(store.activeProvider).coerceAtLeast(0))
        }
        body.addView(providerInput, params(52))

        body.addView(text("API SECRET", 10f, cyan, true))
        keyInput = EditText(this).apply {
            hint = "Paste API key (hidden)"
            setHintTextColor(muted); setTextColor(white); textSize = 14f
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setPadding(dp(14), dp(12), dp(14), dp(12)); background = fieldBackground()
        }
        body.addView(keyInput, params(54))

        body.addView(text("MODEL ID", 10f, cyan, true))
        modelInput = EditText(this).apply {
            setText(store.modelFor(store.activeProvider)); setTextColor(white); textSize = 14f
            setPadding(dp(14), dp(12), dp(14), dp(12)); background = fieldBackground()
            hint = "Enter provider model ID"
        }
        body.addView(modelInput, params(52))

        status = text(
            if (store.keyFor(store.activeProvider).isNotBlank()) "A key is saved on this phone. Connection not yet verified." else "No key saved for this provider.",
            12f, muted, true
        )
        status.background = fieldBackground()
        status.setPadding(dp(12), dp(12), dp(12), dp(12))
        body.addView(status, params(ViewGroup.LayoutParams.WRAP_CONTENT))

        providerInput.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                val provider = providers[position.coerceIn(0, providers.lastIndex)]
                store.activeProvider = provider
                modelInput.setText(store.modelFor(provider))
                keyInput.text.clear()
                keyInput.hint = if (store.keyFor(provider).isNotBlank()) "A key is saved. Paste here to replace it." else "Paste API key (hidden)"
                setStatus(if (store.keyFor(provider).isNotBlank()) "Saved key found. Connection not yet verified." else "No key saved for ${provider.uppercase()}.", muted)
            }
        }

        body.addView(button("SAVE PROVIDER SETTINGS") {
            val provider = selectedProvider()
            val key = keyInput.text.toString().trim()
            val model = modelInput.text.toString().trim()
            if (model.isBlank()) {
                setStatus("Enter a model ID before saving.", amber)
                return@button
            }
            if (key.isNotEmpty()) {
                store.saveKey(provider, key)
            } else if (store.keyFor(provider).isBlank()) {
                setStatus("Paste an API key before saving this provider.", amber)
                return@button
            }
            store.saveModel(provider, model)
            store.activeProvider = provider
            keyInput.text.clear()
            keyInput.hint = "Key saved. Paste here only to replace it."
            setStatus("SAVED SECURELY • ${provider.uppercase()}  ·  NOT TESTED YET", mint)
        })
        body.addView(button("TEST SAVED KEY  ·  SENDS ONE API REQUEST") {
            val provider = selectedProvider()
            val candidate = store.keyFor(provider)
            val model = modelInput.text.toString().trim()
            if (candidate.isBlank()) {
                setStatus("Save a key for ${provider.uppercase()} first.", amber)
            } else if (model.isBlank()) {
                setStatus("Enter a model ID first.", amber)
            } else {
                setStatus("Testing ${provider.uppercase()} over HTTPS… This sends one small request.", muted)
                executor.execute {
                    try {
                        OpenAiBackendClient(BuildConfig.AI_BACKEND_URL).validateApiKey(candidate, model, provider)
                        runOnUiThread { setStatus("CONNECTED • ${provider.uppercase()} ACCEPTED", mint) }
                    } catch (e: Exception) {
                        runOnUiThread { setStatus("NOT CONNECTED • ${e.message ?: "Check key, model, internet, and provider quota."}", amber) }
                    }
                }
            }
        })
        body.addView(button("REMOVE SELECTED KEY") {
            val provider = selectedProvider()
            store.clearKey(provider)
            keyInput.text.clear()
            setStatus("Removed saved ${provider.uppercase()} key from this phone.", amber)
        })
        body.addView(text(
            "Direct mobile internet: uses your phone's current Wi-Fi or mobile-data connection. Keys are encrypted with Android Keystore and sent only to the selected provider over HTTPS. A connection test sends one API request and may use provider quota. No key is included in this app.",
            11f, muted, false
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
        setColor(surface); cornerRadius = dp(16).toFloat(); setStroke(dp(1), stroke)
    }
    private fun button(value: String, click: () -> Unit) = Button(this).apply {
        text = value; isAllCaps = false; textSize = 12f; setTextColor(if (lightTheme) Color.WHITE else Color.rgb(5, 11, 20))
        background = GradientDrawable().apply { setColor(cyan); cornerRadius = dp(16).toFloat() }
        setOnClickListener { click() }; layoutParams = params(54)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() { executor.shutdownNow(); super.onDestroy() }
}
