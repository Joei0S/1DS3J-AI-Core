package com.joesiri.oneds3j.app

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.joesiri.oneds3j.core.controller.AppDestination
import com.joesiri.oneds3j.core.controller.ControllerCommandInterpreter
import com.joesiri.oneds3j.core.runtime.CoreRuntime
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val runtime = CoreRuntime()
    private val aiExecutor = Executors.newSingleThreadExecutor()
    private val chatTranscript = StringBuilder()
    private lateinit var pageHost: LinearLayout
    private lateinit var pageTitle: TextView
    private lateinit var bottomNav: LinearLayout
    private var activePage = Page.HOME

    private enum class Page(val label: String, val symbol: String) {
        HOME("Home", "⌂"), CHAT("Chat", "✳"), CONTROL("Control", "⌘"),
        LAB("AI Lab", "◈"), SETTINGS("Settings", "⚙")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        window.decorView.systemUiVisibility = 0
        buildShell()
        showPage(Page.HOME)
    }

    private fun buildShell() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(BG, Color.rgb(12, 24, 37), BG)
            )
            setPadding(dp(18), dp(12), dp(18), dp(8))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(5), 0, dp(12))
        }
        val brand = TextView(this).apply {
            text = "1DS3J"
            textSize = 23f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(CYAN)
            letterSpacing = 0.12f
        }
        header.addView(brand, LinearLayout.LayoutParams(0, dp(42), 1f))
        val live = TextView(this).apply {
            text = "●  PERSONAL AI"
            textSize = 9f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
            setTextColor(MINT)
            background = rounded(Color.rgb(17, 48, 48), dp(30), Color.rgb(34, 91, 83))
            setPadding(dp(11), dp(9), dp(11), dp(9))
        }
        header.addView(live)
        root.addView(header)

        pageTitle = TextView(this).apply {
            textSize = 10f
            letterSpacing = 0.15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(MUTED)
            setPadding(0, 0, 0, dp(12))
        }
        root.addView(pageTitle)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        pageHost = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
            setPadding(0, 0, 0, dp(12))
        }
        scroll.addView(pageHost)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        bottomNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(16, 25, 37), dp(20), STROKE)
            setPadding(dp(4), dp(5), dp(4), dp(5))
        }
        root.addView(bottomNav, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(58)
        ))
        setContentView(root)
    }

    private fun showPage(page: Page) {
        activePage = page
        pageTitle.text = "YOUR SPACE   /   ${page.label.uppercase()}"
        pageHost.removeAllViews()
        when (page) {
            Page.HOME -> homePage()
            Page.CHAT -> chatPage()
            Page.CONTROL -> controlPage()
            Page.LAB -> labPage()
            Page.SETTINGS -> settingsPage()
        }
        bottomNav.removeAllViews()
        Page.values().forEach { item ->
            val selected = item == page
            val tab = TextView(this).apply {
                text = "${item.symbol}\n${item.label}"
                textSize = 9f
                gravity = Gravity.CENTER
                typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (selected) CYAN else MUTED)
                if (selected) background = rounded(Color.rgb(28, 48, 65), dp(14))
                setPadding(dp(2), dp(5), dp(2), dp(5))
                isClickable = true
                isFocusable = true
                setOnClickListener { showPage(item) }
            }
            bottomNav.addView(tab, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
    }

    private fun homePage() {
        addText("Your AI. Your direction.", 26f, TEXT, true, dp(5))
        addText("A personal assistant foundation built around your ideas.", 13f, MUTED, false, dp(16))

        val hero = card()
        hero.background = GradientDrawable(
            GradientDrawable.Orientation.BR_TL,
            intArrayOf(Color.rgb(17, 53, 69), Color.rgb(19, 31, 47), PANEL)
        ).apply { cornerRadius = dp(22).toFloat(); setStroke(dp(1), STROKE) }
        val eyebrow = label("1DS3J INTELLIGENCE CORE", 10f, CYAN, true)
        eyebrow.gravity = Gravity.START
        hero.addView(eyebrow)
        val orb = AnimatedOrbView(this)
        hero.addView(orb, LinearLayout.LayoutParams(dp(150), dp(150)).apply {
            gravity = Gravity.CENTER
            topMargin = dp(4)
            bottomMargin = dp(8)
        })
        hero.addView(label("Ready to think with you", 19f, TEXT, true))
        hero.addView(label("Interface online  •  AI provider needs configuration", 11f, MUTED))
        hero.addView(actionButton("OPEN AI CHAT", CYAN) { showPage(Page.CHAT) }, matchWidth().apply {
            topMargin = dp(14)
        })
        pageHost.addView(hero)

        addSection("WORKSPACE")
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        addTile(row, "AI CHAT", "Ask and explore", Page.CHAT)
        addTile(row, "CONTROL", "In-app commands", Page.CONTROL)
        pageHost.addView(row)
        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        addTile(row2, "AI LAB", "Connection status", Page.LAB)
        addTile(row2, "SETTINGS", "Privacy and system", Page.SETTINGS)
        pageHost.addView(row2)
        statusCard("CURRENT STATUS", "Core interface ready", "Online AI needs an approved server-side API configuration. Offline model is not installed yet.")
    }

    private fun chatPage() {
        addText("AI Conversation", 24f, TEXT, true, dp(4))
        addText("Talk to your 1DS3J assistant", 13f, MUTED, false, dp(12))

        val providerCard = card()
        providerCard.addView(label("HYBRID AI MODE", 10f, CYAN, true).apply { gravity = Gravity.START })
        providerCard.addView(label("Choose how 1DS3J routes your request", 14f, TEXT, true).apply { gravity = Gravity.START })
        val modeInput = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("Automatic — choose a provider", "Manual — use selected provider", "All — compare providers"))
            setSelection(0)
        }
        providerCard.addView(modeInput, matchWidth())
        providerCard.addView(label("Manual uses the provider selected in API Settings. Automatic chooses from saved providers. All sends to every saved provider and combines successful answers. Cloud runs only when its gateway is configured. All mode can make multiple paid API calls; get the account owner's approval first.", 11f, MUTED).apply { gravity = Gravity.START })
        pageHost.addView(providerCard)

        val conversation = TextView(this).apply {
            text = chatTranscript.toString().ifBlank {
                "Welcome to 1DS3J.\n\nSend a message when the AI bridge is configured."
            }
            textSize = 14f
            setTextColor(TEXT)
            gravity = Gravity.START
            minHeight = dp(190)
            background = rounded(Color.rgb(14, 23, 35), dp(18), STROKE)
            setPadding(dp(15), dp(15), dp(15), dp(15))
        }
        pageHost.addView(conversation, matchWidth().apply { bottomMargin = dp(10) })

        val input = EditText(this).apply {
            hint = "Message 1DS3J..."
            setHintTextColor(MUTED)
            setTextColor(TEXT)
            textSize = 15f
            minLines = 1
            maxLines = 4
            setPadding(dp(15), dp(13), dp(15), dp(13))
            background = rounded(PANEL_ALT, dp(16), STROKE)
        }
        pageHost.addView(input, matchWidth().apply { bottomMargin = dp(8) })

        val sendButton = actionButton("SEND MESSAGE  →", CYAN) {
            val message = input.text.toString().trim()
            if (message.isNotEmpty()) {
                chatTranscript.append("\n\nYOU\n").append(message)
                conversation.text = chatTranscript.toString()
                input.text.clear()
                val secretStore = ApiSecretStore(this)
                val provider = secretStore.activeProvider
                val mode = when (modeInput.selectedItemPosition) {
                    1 -> "manual"
                    2 -> "all"
                    else -> "auto"
                }
                val allProviders = listOf("openai", "gemini", "cloud").mapNotNull { name ->
                    val key = secretStore.keyFor(name)
                    if (key.isBlank()) null else AiProviderCredential(name, key, secretStore.modelFor(name))
                }
                val selectedProviders = if (mode == "manual") {
                    allProviders.filter { it.provider == provider }
                } else allProviders
                if (selectedProviders.isEmpty()) {
                    chatTranscript.append("\n\nSYSTEM\nConfigure at least one provider in Settings → API Secret Manager.")
                    conversation.text = chatTranscript.toString()
                    return@actionButton
                }
                sendButtonState(false)
                AssistantStateBus.set(AssistantState.THINKING)
                aiExecutor.execute {
                    try {
                        val reply = OpenAiBackendClient(BuildConfig.AI_BACKEND_URL)
                            .sendHybridMessage(message, mode, provider, selectedProviders)
                        runOnUiThread {
                            chatTranscript.append("\n\n1DS3J\n").append(reply)
                            conversation.text = chatTranscript.toString()
                            sendButtonState(true)
                            AssistantStateBus.set(AssistantState.SPEAKING)
                            Handler(Looper.getMainLooper()).postDelayed({
                                AssistantStateBus.set(AssistantState.IDLE)
                            }, 1600L)
                        }
                    } catch (error: Exception) {
                        runOnUiThread {
                            val reason = error.message ?: "Unknown connection error."
                            chatTranscript.append("\n\nSYSTEM\n").append(reason)
                            conversation.text = chatTranscript.toString()
                            sendButtonState(true)
                            AssistantStateBus.set(AssistantState.IDLE)
                        }
                    }
                }
            }
        }
        pageHost.addView(sendButton, matchWidth())
        addText("Do not send passwords, payment details, or private secrets.", 10f, MUTED, false, dp(8))
    }

    private var activeSendButton: Button? = null
    private fun sendButtonState(enabled: Boolean) {
        activeSendButton?.let {
            it.isEnabled = enabled
            it.text = if (enabled) "SEND MESSAGE  →" else "THINKING..."
            it.alpha = if (enabled) 1f else 0.65f
        }
    }

    private fun controlPage() {
        addText("Controller Center", 24f, TEXT, true, dp(5))
        addText("Use commands to navigate inside 1DS3J.", 13f, MUTED, false, dp(14))
        val commandCard = card()
        commandCard.addView(label("COMMAND INPUT", 10f, CYAN, true).apply { gravity = Gravity.START })
        val commandInput = EditText(this).apply {
            hint = "Try: open chat"
            setHintTextColor(MUTED)
            setTextColor(TEXT)
            textSize = 15f
            setSingleLine(true)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(PANEL_ALT, dp(14), STROKE)
        }
        commandCard.addView(commandInput, matchWidth().apply { topMargin = dp(8) })
        val feedback = label("Waiting for your command.", 12f, MUTED).apply {
            gravity = Gravity.START
            setPadding(0, dp(10), 0, dp(6))
        }
        commandCard.addView(actionButton("RUN COMMAND", CYAN) {
            val result = ControllerCommandInterpreter().interpret(commandInput.text.toString())
            feedback.text = result.message
            feedback.setTextColor(if (result.understood) MINT else MUTED)
            val destination = result.destination
            if (result.understood && destination != null) {
                val target = when (destination) {
                    AppDestination.HOME -> Page.HOME
                    AppDestination.CHAT -> Page.CHAT
                    AppDestination.CONTROL -> Page.CONTROL
                    AppDestination.LAB -> Page.LAB
                    AppDestination.SETTINGS -> Page.SETTINGS
                }
                showPage(target)
            }
        }, matchWidth())
        commandCard.addView(feedback)
        pageHost.addView(commandCard)
        statusCard("AVAILABLE COMMANDS", "Open Home / Chat / Control / AI Lab / Settings", "This version only controls navigation inside the 1DS3J app.")
        statusCard("SAFETY", "Permission-based actions", "Phone-wide controls and microphone access are not enabled.")
    }

    private fun labPage() {
        addText("AI Laboratory", 24f, TEXT, true, dp(5))
        addText("Monitor the connection between this app and your local AI bridge.", 13f, MUTED, false, dp(14))
        val bridgeStatus = label("NOT CHECKED", 12f, MUTED, true).apply {
            gravity = Gravity.START
            background = rounded(PANEL_ALT, dp(12))
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        lateinit var checkButton: Button
        checkButton = actionButton("CHECK BRIDGE", CYAN) {
            bridgeStatus.text = "CHECKING CONNECTION..."
            bridgeStatus.setTextColor(MUTED)
            checkButton.isEnabled = false
            aiExecutor.execute {
                try {
                    val health = OpenAiBackendClient(BuildConfig.AI_BACKEND_URL).checkHealth()
                    runOnUiThread {
                        bridgeStatus.text = when {
                            !health.online -> "BRIDGE RESPONSE INVALID"
                            health.configured -> "BRIDGE ONLINE  •  API CONFIGURED"
                            else -> "BRIDGE ONLINE  •  API CONFIGURATION MISSING"
                        }
                        bridgeStatus.setTextColor(if (health.online && health.configured) MINT else AMBER)
                        checkButton.isEnabled = true
                    }
                } catch (error: Exception) {
                    runOnUiThread {
                        bridgeStatus.text = "CONNECTION ERROR  •  ${error.message ?: "Unavailable"}"
                        bridgeStatus.setTextColor(AMBER)
                        checkButton.isEnabled = true
                    }
                }
            }
        }
        val box = card()
        box.addView(label("LOCAL AI BRIDGE", 10f, CYAN, true).apply { gravity = Gravity.START })
        box.addView(bridgeStatus, matchWidth().apply { topMargin = dp(10); bottomMargin = dp(10) })
        box.addView(checkButton, matchWidth())
        pageHost.addView(box)
        statusCard("ONLINE BRAIN", "OpenAI + Gemini + Cloud Gateway", "Select a provider in Settings. Keys are stored separately and encrypted on this device.")
        statusCard("OFFLINE BRAIN", "Not installed yet", "The hybrid routing foundation exists; a local model runtime still needs to be added.")
        statusCard("APP CONTROLLER", "Navigation available", "Only supported in-app navigation commands are active.")
    }

    private fun settingsPage() {
        addText("System Settings", 24f, TEXT, true, dp(5))
        addText("Clear controls. No hidden background access.", 13f, MUTED, false, dp(14))
        val apiCard = card()
        apiCard.addView(label("ONLINE AI PROVIDER", 10f, CYAN, true).apply { gravity = Gravity.START })
        val activeStore = ApiSecretStore(this)
        val activeProvider = activeStore.activeProvider
        apiCard.addView(label(if (activeStore.keyFor(activeProvider).isNotBlank()) "${activeProvider.uppercase()} secret saved securely" else "${activeProvider.uppercase()} secret not configured", 14f, TEXT, true).apply { gravity = Gravity.START })
        apiCard.addView(label("Add a new key, replace an old key, choose a model, or test the connection.", 11f, MUTED).apply { gravity = Gravity.START })
        apiCard.addView(actionButton("OPEN API SECRET MANAGER", CYAN) {
            startActivity(Intent(this, ApiSettingsActivity::class.java))
        }, matchWidth())
        pageHost.addView(apiCard)
        statusCard("APPEARANCE", "Night interface", "Graphite surfaces, readable text, and cyan highlights.")
        statusCard("PRIVACY", "Encrypted provider secrets", "Provider keys are encrypted with Android Keystore and sent to the configured local or HTTPS gateway for requests.")
        statusCard("PERMISSIONS", "User controlled", "Microphone and device actions require separate permission flows.")
        statusCard("ABOUT", "1DS3J AI • v0.3.0", "An evolving personal assistant project.")
    }

    private fun statusCard(title: String, value: String, detail: String) {
        val box = card()
        box.addView(label(title, 10f, CYAN, true).apply { gravity = Gravity.START })
        box.addView(label(value, 16f, TEXT, true).apply { gravity = Gravity.START })
        box.addView(label(detail, 12f, MUTED).apply { gravity = Gravity.START })
        pageHost.addView(box)
    }

    private fun addTile(parent: LinearLayout, title: String, detail: String, target: Page) {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(PANEL, dp(17), STROKE)
            setPadding(dp(13), dp(13), dp(10), dp(13))
            isClickable = true
            isFocusable = true
            setOnClickListener { showPage(target) }
        }
        tile.addView(label(title, 11f, CYAN, true).apply { gravity = Gravity.START })
        tile.addView(label(detail, 11f, MUTED).apply { gravity = Gravity.START })
        parent.addView(tile, LinearLayout.LayoutParams(0, dp(88), 1f).apply {
            if (parent.childCount > 0) leftMargin = dp(8)
            bottomMargin = dp(8)
        })
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        background = rounded(PANEL, dp(20), STROKE)
        setPadding(dp(16), dp(16), dp(16), dp(16))
        layoutParams = matchWidth().apply { bottomMargin = dp(10) }
    }

    private fun addSection(value: String) = addText(value, 10f, CYAN, true, dp(9))

    private fun addText(value: String, size: Float, color: Int, bold: Boolean, bottom: Int) {
        val view = label(value, size, color, bold)
        view.gravity = Gravity.START
        view.setPadding(0, dp(3), 0, bottom)
        pageHost.addView(view)
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(4), 0, dp(4))
            gravity = Gravity.CENTER
        }

    private fun actionButton(
        textValue: String,
        color: Int,
        params: LinearLayout.LayoutParams? = null,
        action: () -> Unit
    ): Button = Button(this).apply {
        text = textValue
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
        letterSpacing = 0.04f
        setTextColor(if (color == CYAN) BG else TEXT)
        background = rounded(color, dp(14))
        isAllCaps = false
        minHeight = dp(48)
        setPadding(dp(12), dp(8), dp(12), dp(8))
        setOnClickListener { action() }
        if (textValue == "SEND MESSAGE  →") activeSendButton = this
        if (params != null) layoutParams = params
    }

    private fun rounded(color: Int, radius: Int, stroke: Int = Color.TRANSPARENT) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
            if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
        }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        aiExecutor.shutdownNow()
        runtime.shutdown()
        super.onDestroy()
    }

    companion object {
        private val BG = Color.rgb(7, 12, 20)
        private val PANEL = Color.rgb(17, 27, 41)
        private val PANEL_ALT = Color.rgb(25, 39, 56)
        private val STROKE = Color.rgb(43, 70, 88)
        private val CYAN = Color.rgb(104, 224, 247)
        private val MINT = Color.rgb(111, 231, 190)
        private val AMBER = Color.rgb(255, 190, 102)
        private val TEXT = Color.rgb(235, 243, 250)
        private val MUTED = Color.rgb(151, 169, 188)
    }
}