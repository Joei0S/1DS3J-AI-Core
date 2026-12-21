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
import android.widget.Spinner
import android.widget.TextView
import java.util.concurrent.Executors

/** Provider settings. Secrets are encrypted locally with Android Keystore. */
class ApiSettingsActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var providerInput: Spinner
    private lateinit var keyInput: EditText
    private lateinit var modelInput: EditText
    private lateinit var status: TextView
    private val store by lazy { ApiSecretStore(this) }
    private val providers = listOf("openai", "gemini", "cloud")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(7, 12, 20)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 20)
            background = GradientDrawable().apply { setColor(Color.rgb(7, 12, 20)) }
        }
        root.addView(text("HYBRID AI MANAGER", 12f, CYAN, true))
        root.addView(text("OpenAI • Gemini • Cloud Gateway", 22f, WHITE, true))
        root.addView(text("Choose a provider. Each provider has its own encrypted key and model setting.", 13f, MUTED, false))
        root.addView(text("AI PROVIDER", 11f, CYAN, true))
        providerInput = Spinner(this).apply {
            adapter = ArrayAdapter(this@ApiSettingsActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("OpenAI", "Google Gemini", "Cloud Gateway"))
            setSelection(providers.indexOf(store.activeProvider).coerceAtLeast(0))
        }
        root.addView(providerInput, params(52))
        root.addView(text("API SECRET", 11f, CYAN, true))
        keyInput = EditText(this).apply {
            hint = "Paste selected provider key"
            setHintTextColor(MUTED); setTextColor(WHITE); textSize = 14f
            inputType = 0x00000081
            setPadding(14, 12, 14, 12)
            background = rounded()
        }
        root.addView(keyInput, params(54))
        root.addView(text("MODEL", 11f, CYAN, true))
        modelInput = EditText(this).apply {
            setText(store.modelFor(store.activeProvider)); setTextColor(WHITE); textSize = 14f
            setPadding(14, 12, 14, 12); background = rounded()
            hint = "Enter model ID"
        }
        root.addView(modelInput, params(52))
        providerInput.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                val provider = providers[position]
                store.activeProvider = provider
                modelInput.setText(store.modelFor(provider))
                keyInput.text.clear()
                keyInput.hint = if (store.keyFor(provider).isNotEmpty()) "A key is saved. Paste to replace it." else "Paste selected provider key"
                status.text = if (store.keyFor(provider).isNotEmpty()) "SECRET SAVED FOR ${provider.uppercase()}" else "NO SECRET SAVED FOR ${provider.uppercase()}"
                status.setTextColor(MUTED)
            }
        }
        root.addView(button("SAVE / REPLACE PROVIDER SETTINGS") {
            val provider = selectedProvider()
            val key = keyInput.text.toString().trim()
            val model = modelInput.text.toString().trim()
            if (key.isNotEmpty()) store.saveKey(provider, key)
            if (model.isNotEmpty()) store.saveModel(provider, model)
            store.activeProvider = provider
            keyInput.text.clear()
            keyInput.hint = if (store.keyFor(provider).isNotEmpty()) "Secret saved. Paste here to replace it." else "Paste selected provider key"
            status.text = "SAVED SECURELY • ${provider.uppercase()}"
            status.setTextColor(GREEN)
        })
        root.addView(button("TEST SELECTED PROVIDER") {
            val provider = selectedProvider()
            val candidate = keyInput.text.toString().trim().ifEmpty { store.keyFor(provider) }
            val model = modelInput.text.toString().trim()
            if (candidate.isBlank()) {
                status.text = "Add a key for ${provider.uppercase()} first."
            } else if (model.isBlank()) {
                status.text = "Enter a model ID first."
            } else {
                status.text = "Testing ${provider.uppercase()}…"
                executor.execute {
                    try {
                        OpenAiBackendClient(BuildConfig.AI_BACKEND_URL).validateApiKey(candidate, model, provider)
                        runOnUiThread { status.text = "CONNECTED • ${provider.uppercase()} ACCEPTED"; status.setTextColor(GREEN) }
                    } catch (e: Exception) {
                        runOnUiThread { status.text = "NOT CONNECTED • ${e.message ?: "Check key, model, gateway and internet"}"; status.setTextColor(AMBER) }
                    }
                }
            }
        })
        root.addView(button("REMOVE SELECTED PROVIDER KEY") {
            val provider = selectedProvider()
            store.clearKey(provider)
            keyInput.text.clear()
            keyInput.hint = "Paste selected provider key"
            status.text = "Removed saved ${provider.uppercase()} key from this device."
            status.setTextColor(AMBER)
        })
        status = text("SELECT A PROVIDER TO CONFIGURE", 12f, MUTED, true)
        root.addView(status)
        root.addView(text("Cloud Gateway uses an OpenAI-compatible HTTPS endpoint configured on the trusted gateway host. Do not use a public unauthenticated bridge. API use may cost money; get the account owner's approval.", 11f, MUTED, false))
        root.addView(button("← BACK") { finish() })
        setContentView(root)
    }

    private fun selectedProvider() = providers[providerInput.selectedItemPosition.coerceIn(0, providers.lastIndex)]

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
