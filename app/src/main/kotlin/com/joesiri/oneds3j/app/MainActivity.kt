package com.joesiri.oneds3j.app

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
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
    private var activePage = Page.HOME

    private enum class Page(val label: String) {
        HOME("Home"), CHAT("Chat"), CONTROL("Control"), LAB("AI Lab"), SETTINGS("Settings")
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
            setBackgroundColor(BG)
            setPadding(dp(18), dp(18), dp(18), dp(10))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "1DS3J"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(CYAN)
        }
        header.addView(brand, LinearLayout.LayoutParams(0, dp(38), 1f))
        val status = TextView(this).apply {
            text = "CORE READY  •  UI MODE"
            textSize = 10f
            setTextColor(MUTED)
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(status)
        root.addView(header)

        pageTitle = TextView(this).apply {
            textSize = 13f
            setTextColor(MUTED)
            setPadding(0, dp(5), 0, dp(12))
        }
        root.addView(pageTitle)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        pageHost = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
        }
        scroll.addView(pageHost)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }
        Page.values().forEach { page ->
            val item = TextView(this).apply {
                text = page.label
                textSize = 10f
                gravity = Gravity.CENTER
                setTextColor(if (page == activePage) CYAN else MUTED)
                setPadding(dp(3), dp(12), dp(3), dp(12))
                setOnClickListener { showPage(page) }
            }
            nav.addView(item, LinearLayout.LayoutParams(0, dp(44), 1f))
        }
        root.addView(nav)
        setContentView(root)
        bottomNav = nav
    }

    private lateinit var bottomNav: LinearLayout

    private fun showPage(page: Page) {
        activePage = page
        pageTitle.text = "PERSONAL AI SYSTEM  /  ${page.label.uppercase()}"
        pageHost.removeAllViews()
        when (page) {
            Page.HOME -> homePage()
            Page.CHAT -> chatPage()
            Page.CONTROL -> controlPage()
            Page.LAB -> labPage()
            Page.SETTINGS -> settingsPage()
        }
        for (i in 0 until bottomNav.childCount) {
            val item = bottomNav.getChildAt(i) as TextView
            item.setTextColor(if (Page.values()[i] == page) CYAN else MUTED)
        }
    }

    private fun homePage() {
        addText("Good day.", 25f, TEXT, true, dp(4))
        addText("Your personal system, one place.", 13f, MUTED, false, dp(18))

        val orbCard = card()
        val orb = TextView(this).apply {
            text = "◉"
            textSize = 62f
            gravity = Gravity.CENTER
            setTextColor(CYAN)
            background = rounded(Color.rgb(18, 43, 60), dp(100), Color.rgb(34, 105, 130))
            setPadding(dp(22), dp(12), dp(22), dp(12))
        }
        orbCard.addView(orb, LinearLayout.LayoutParams(dp(126), dp(126)).apply {
            gravity = Gravity.CENTER
        })
        orbCard.addView(label("1DS3J", 20f, TEXT, true))
        orbCard.addView(label("Interface ready • AI model not connected", 11f, MUTED))
        pageHost.addView(orbCard)

        addSection("SMART HUB")
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        addTile(row, "AI CHAT", "Talk with your AI", Page.CHAT)
        addTile(row, "CONTROL", "App commands", Page.CONTROL)
        pageHost.addView(row)
        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        addTile(row2, "AI LAB", "Models and modes", Page.LAB)
        addTile(row2, "SETTINGS", "Privacy and display", Page.SETTINGS)
        pageHost.addView(row2)
        addText("Controller actions will be connected after the command engine is implemented.", 11f, MUTED, false, dp(14))
    }

    private fun chatPage() {
        addText("AI Conversation", 22f, TEXT, true, dp(8))
        addText("Online AI • OpenAI Responses API • Local bridge", 12f, MUTED, false, dp(10))

        val status = label("Bridge: waiting for connection", 11f, MUTED)
        status.gravity = Gravity.START
        val box = card()
        box.addView(label("AI SYSTEM", 11f, CYAN, true))
        box.addView(label("Provider: OpenAI", 14f, TEXT))
        box.addView(label("API key: stored outside the Android app", 11f, MUTED))
        box.addView(status)
        pageHost.addView(box)

        val conversation = label(
            chatTranscript.toString().ifBlank { "1DS3J: Your AI conversation will appear here." },
            13f,
            TEXT
        ).apply {
            gravity = Gravity.START
            minHeight = dp(150)
            background = rounded(PANEL_ALT, dp(14))
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        pageHost.addView(conversation, matchWidth().apply { bottomMargin = dp(10) })

        val input = EditText(this).apply {
            hint = "Ask 1DS3J something..."
            setHintTextColor(MUTED)
            setTextColor(TEXT)
            textSize = 15f
            minLines = 1
            maxLines = 4
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(PANEL_ALT, dp(14))
        }
        pageHost.addView(input, matchWidth().apply { topMargin = dp(4) })

        lateinit var sendButton: Button
        sendButton = actionButton("SEND", CYAN) {
            val message = input.text.toString().trim()
            if (message.isNotEmpty()) {
                chatTranscript.append("\n\nYOU: ").append(message)
                conversation.text = chatTranscript.toString()
                input.text.clear()
                status.text = "Connecting to local OpenAI bridge..."
                status.setTextColor(MUTED)
                sendButton.isEnabled = false
                sendButton.text = "WAIT..."

                aiExecutor.execute {
                    try {
                        val reply = OpenAiBackendClient(BuildConfig.AI_BACKEND_URL)
                            .sendMessage(message)
                        runOnUiThread {
                            chatTranscript.append("\n\n1DS3J: ").append(reply)
                            conversation.text = chatTranscript.toString()
                            status.text = "Online AI response received"
                            status.setTextColor(CYAN)
                            sendButton.isEnabled = true
                            sendButton.text = "SEND"
                        }
                    } catch (error: Exception) {
                        runOnUiThread {
                            val reason = error.message ?: "Unknown connection error."
                            status.text = "AI connection error: $reason"
                            status.setTextColor(MUTED)
                            sendButton.isEnabled = true
                            sendButton.text = "SEND"
                        }
                    }
                }
            }
        }
        pageHost.addView(sendButton)
        addText(
            "Privacy: this message is sent to your configured local bridge and then to the selected AI model. Do not send passwords or private secrets.",
            10f,
            MUTED,
            false,
            dp(10)
        )
    }

    private fun controlPage() {
        addText("Controller Center", 22f, TEXT, true, dp(8))
        addText("Give a simple command. Version 1 supports navigation inside 1DS3J only.", 13f, MUTED, false, dp(14))

        val commandCard = card()
        commandCard.addView(label("COMMAND INPUT", 11f, CYAN, true))
        val commandInput = EditText(this).apply {
            hint = "Example: open chat"
            setHintTextColor(MUTED)
            setTextColor(TEXT)
            textSize = 15f
            setSingleLine(true)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(PANEL_ALT, dp(14))
        }
        commandCard.addView(commandInput, matchWidth().apply { topMargin = dp(8) })

        val feedback = label("Waiting for a command.", 12f, MUTED)
        feedback.gravity = Gravity.START
        feedback.setPadding(0, dp(10), 0, dp(6))
        commandCard.addView(actionButton("RUN COMMAND", CYAN) {
            val result = ControllerCommandInterpreter().interpret(commandInput.text.toString())
            feedback.text = result.message
            feedback.setTextColor(if (result.understood) CYAN else MUTED)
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
        })
        commandCard.addView(feedback)
        pageHost.addView(commandCard)

        val box = card()
        box.addView(label("SUPPORTED COMMANDS", 11f, CYAN, true))
        box.addView(label("open home  •  open chat  •  open control", 12f, TEXT))
        box.addView(label("open ai lab  •  open settings", 12f, TEXT))
        pageHost.addView(box)

        addText("Safety boundary: this version cannot change phone settings, launch other apps, or enable the microphone. Those features need separate Android permissions and clear user approval.", 11f, MUTED, false, dp(12))
    }

    private fun labPage() {
        addText("AI Laboratory", 22f, TEXT, true, dp(8))
        addText("Check whether the local bridge and online AI configuration are ready.", 12f, MUTED, false, dp(10))
        val bridgeStatus = label("Bridge status: not checked", 12f, MUTED).apply {
            gravity = Gravity.START
        }
        lateinit var checkButton: Button
        checkButton = actionButton("CHECK BRIDGE", CYAN) {
            bridgeStatus.text = "Checking local bridge..."
            bridgeStatus.setTextColor(MUTED)
            checkButton.isEnabled = false
            aiExecutor.execute {
                try {
                    val health = OpenAiBackendClient(BuildConfig.AI_BACKEND_URL).checkHealth()
                    runOnUiThread {
                        bridgeStatus.text = when {
                            !health.online -> "Bridge did not return a healthy response."
                            health.configured -> "Bridge online • OpenAI configuration ready."
                            else -> "Bridge online • OpenAI API configuration missing."
                        }
                        bridgeStatus.setTextColor(if (health.online && health.configured) CYAN else MUTED)
                        checkButton.isEnabled = true
                    }
                } catch (error: Exception) {
                    runOnUiThread {
                        bridgeStatus.text = "Bridge unavailable: ${error.message ?: "connection failed"}"
                        bridgeStatus.setTextColor(MUTED)
                        checkButton.isEnabled = true
                    }
                }
            }
        }
        val bridgeCard = card()
        bridgeCard.addView(label("LOCAL AI BRIDGE", 11f, CYAN, true))
        bridgeCard.addView(bridgeStatus)
        bridgeCard.addView(checkButton, matchWidth())
        pageHost.addView(bridgeCard)
        statusCard("BRAIN / LANGUAGE MODEL", "OpenAI bridge", "Online responses require server-side API configuration.")
        statusCard("CONTROLLER / APP AGENT", "Navigation ready", "Only supported in-app navigation commands are enabled.")
        statusCard("HYBRID ROUTER", "Foundation added", "Online-first and offline-fallback routing contracts exist in the core.")
    }

    private fun settingsPage() {
        addText("System Settings", 22f, TEXT, true, dp(8))
        statusCard("APPEARANCE", "Dark glass direction", "Graphite surfaces with restrained cyan accents.")
        statusCard("PRIVACY", "User controlled", "Microphone and sensitive actions will never be silently enabled.")
        statusCard("APP CONTROL", "Permission based", "Only supported actions with appropriate user approval.")
    }

    private fun statusCard(title: String, value: String, detail: String) {
        val box = card()
        box.addView(label(title, 10f, CYAN, true))
        box.addView(label(value, 17f, TEXT, true))
        box.addView(label(detail, 12f, MUTED))
        pageHost.addView(box)
    }

    private fun addTile(parent: LinearLayout, title: String, detail: String, target: Page) {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(PANEL, dp(16), STROKE)
            setPadding(dp(12), dp(15), dp(10), dp(15))
            isClickable = true
            isFocusable = true
            setOnClickListener { showPage(target) }
        }
        tile.addView(label(title, 12f, CYAN, true))
        tile.addView(label(detail, 11f, MUTED))
        parent.addView(tile, LinearLayout.LayoutParams(0, dp(94), 1f).apply {
            if (parent.childCount > 0) leftMargin = dp(8)
            bottomMargin = dp(8)
        })
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        background = rounded(PANEL, dp(20), STROKE)
        setPadding(dp(16), dp(18), dp(16), dp(18))
        val params = matchWidth()
        params.bottomMargin = dp(10)
        layoutParams = params
    }

    private fun addSection(value: String) = addText(value, 10f, CYAN, true, dp(10))

    private fun addText(value: String, size: Float, color: Int, bold: Boolean, bottom: Int) {
        val view = label(value, size, color, bold)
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

    private fun actionButton(textValue: String, color: Int, action: () -> Unit): Button =
        Button(this).apply {
            text = textValue
            textSize = 11f
            setTextColor(if (color == CYAN) BG else TEXT)
            setBackgroundColor(color)
            setOnClickListener { action() }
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
        private val BG = Color.rgb(9, 13, 21)
        private val PANEL = Color.rgb(18, 27, 40)
        private val PANEL_ALT = Color.rgb(27, 39, 55)
        private val STROKE = Color.rgb(42, 68, 88)
        private val CYAN = Color.rgb(91, 218, 245)
        private val TEXT = Color.rgb(230, 239, 247)
        private val MUTED = Color.rgb(143, 160, 179)
    }
}
