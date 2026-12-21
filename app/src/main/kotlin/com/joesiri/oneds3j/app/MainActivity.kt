package com.joesiri.oneds3j.app

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale
import java.util.concurrent.Executors

/**
 * 1DS3J iOS-inspired personal AI launcher.
 * The island is an in-app live status surface; it never implies OS-wide overlay access.
 */
class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private enum class Page(val label: String, val glyph: String) {
        HOME("Home", "⌂"), APPS("Apps", "▦"), AI("AI", "✳"), CONTROL("Control", "⌘"), SETTINGS("Settings", "⚙")
    }
    private data class LaunchableApp(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)

    private val worker = Executors.newSingleThreadExecutor()
    private val transcript = mutableListOf<Pair<Boolean, String>>()
    private lateinit var pageContent: LinearLayout
    private lateinit var navigation: LinearLayout
    private lateinit var island: LinearLayout
    private lateinit var islandTitle: TextView
    private lateinit var islandDetail: TextView
    private lateinit var islandGlyph: TextView
    private lateinit var networkBadge: TextView
    private lateinit var tts: TextToSpeech
    private var ttsReady = false
    private var speakReplies = true
    private var islandExpanded = false
    private var currentPage = Page.HOME
    private var appSearch = ""
    private var routingMode = "auto"
    private var lightTheme = true
    private var requestInFlight = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("launcher_ui", MODE_PRIVATE)
        if (!prefs.getBoolean("theme_initialized_v2", false)) {
            prefs.edit().putBoolean("light_theme", true).putBoolean("theme_initialized_v2", true).apply()
        }
        lightTheme = prefs.getBoolean("light_theme", true)
        window.statusBarColor = bg()
        window.navigationBarColor = bg()
        window.decorView.systemUiVisibility = 0
        tts = TextToSpeech(this, this)
        buildShell()
        render(Page.HOME)
    }

    private fun buildShell() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(7), dp(18), dp(7))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(bg(), Color.rgb(12, 24, 40), bg()))
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(label("1DS3J", 25f, accent(), true).apply { letterSpacing = .12f },
            LinearLayout.LayoutParams(0, dp(47), 1f))
        networkBadge = label(networkSummary(), 9f, mint(), true).apply {
            background = shape(panelRaised(), stroke(), 30)
            setPadding(dp(11), dp(8), dp(11), dp(8))
            maxLines = 1
        }
        header.addView(networkBadge)
        root.addView(header)

        island = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = shape(Color.rgb(2, 7, 13), Color.rgb(54, 84, 106), 32)
            setPadding(dp(15), dp(10), dp(15), dp(10))
            isClickable = true
            elevation = dp(5).toFloat()
            setOnClickListener { toggleIsland() }
        }
        islandGlyph = label("✳", 17f, accent(), true)
        island.addView(islandGlyph)
        val islandCopy = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), 0, 0, 0) }
        islandTitle = label("1DS3J  ·  STANDBY", 10f, textColor(), true)
        islandDetail = label("Tap to open your AI", 10f, muted(), false)
        islandCopy.addView(islandTitle); islandCopy.addView(islandDetail)
        island.addView(islandCopy, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        island.addView(label("⌄", 17f, muted(), true))
        root.addView(island, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(5); bottomMargin = dp(14)
        })

        val scroll = ScrollView(this).apply {
            isFillViewport = true; clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        pageContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            setPadding(0, 0, 0, dp(14))
        }
        scroll.addView(pageContent)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = shape(panel(), stroke(), 27)
            setPadding(dp(4), dp(4), dp(4), dp(4))
            elevation = dp(7).toFloat()
        }
        root.addView(navigation, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(66)))
        setContentView(root)
    }

    private fun render(page: Page) {
        currentPage = page
        pageContent.removeAllViews()
        when (page) {
            Page.HOME -> homePage()
            Page.APPS -> appsPage()
            Page.AI -> assistantPage()
            Page.CONTROL -> controlPage()
            Page.SETTINGS -> settingsPage()
        }
        navigation.removeAllViews()
        Page.values().forEach { item ->
            val selected = currentPage == item
            val tab = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = if (selected) shape(if (lightTheme) Color.rgb(220, 241, 250) else Color.rgb(29, 62, 82), Color.TRANSPARENT, 21) else null
                setPadding(dp(2), dp(5), dp(2), dp(5))
                isClickable = true
                setOnClickListener { render(item) }
            }
            tab.addView(label(item.glyph, 18f, if (selected) accent() else muted(), selected).apply { gravity = Gravity.CENTER })
            tab.addView(label(item.label, 9f, if (selected) accent() else muted(), selected).apply { gravity = Gravity.CENTER })
            navigation.addView(tab, LinearLayout.LayoutParams(0, dp(56), 1f))
        }
    }

    private fun homePage() {
        addText("YOUR SPACE     /     HOME", 10f, muted(), true, dp(12))
        addText("Your world.\nYour intelligence.", 31f, textColor(), true, dp(5))
        addText("A calmer home for everything you do.", 14f, muted(), false, dp(17))

        val hero = card(28)
        hero.addView(label("1DS3J INTELLIGENCE CORE", 10f, accent(), true))
        hero.addView(AnimatedOrbView(this), LinearLayout.LayoutParams(dp(210), dp(190)).apply {
            gravity = Gravity.CENTER; topMargin = dp(2); bottomMargin = dp(1)
        })
        hero.addView(label("Ready when you are", 21f, textColor(), true).apply { gravity = Gravity.CENTER })
        hero.addView(label("Talk naturally. Think clearly. Stay in control.", 11f, muted(), false).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(4), 0, dp(13))
        })
        hero.addView(primaryButton("OPEN AI ASSISTANT  →") { render(Page.AI) })
        pageContent.addView(hero)

        addSection("YOUR APPS")
        val shortcuts = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("App Library" to "▦", "AI Assistant" to "✳", "Controls" to "⌘").forEachIndexed { index, item ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = shape(panel(), stroke(), 22)
                setPadding(dp(8), dp(14), dp(8), dp(14))
                isClickable = true
                setOnClickListener { render(listOf(Page.APPS, Page.AI, Page.CONTROL)[index]) }
                addView(label(item.second, 24f, accent(), true).apply { gravity = Gravity.CENTER })
                addView(label(item.first, 10f, textColor(), true).apply { gravity = Gravity.CENTER })
            }
            shortcuts.addView(tile, LinearLayout.LayoutParams(0, dp(91), 1f).apply {
                if (index > 0) leftMargin = dp(8)
            })
        }
        pageContent.addView(shortcuts)
        addSection("CONNECTION")
        statusCard("MOBILE INTERNET", networkSummary(),
            "1DS3J uses your phone's current Wi-Fi or mobile-data connection. No separate mobile-data login is required.")
        val store = ApiSecretStore(this)
        val active = store.activeProvider.uppercase()
        val configured = listOf("openai", "gemini").count { store.keyFor(it).isNotBlank() }
        addSection("AI STATUS")
        statusCard("PROVIDER ROUTER", if (configured == 0) "Waiting for a provider" else "$configured provider(s) saved",
            "Active route: $active  ·  Saved keys are not proof of a working connection. Use Test in Settings.")
        addSection("DESIGNED AROUND YOU")
        statusCard("PRIVATE BY DESIGN", "You stay in control",
            "Voice starts only when you tap the mic. Screen sharing and sensitive actions must be explicitly approved.")
    }

    private fun appsPage() {
        addText("YOUR SPACE     /     APPS", 10f, muted(), true, dp(12))
        addText("App Library", 29f, textColor(), true, dp(4))
        addText("Find an app and open it in one tap.", 13f, muted(), false, dp(14))
        val search = EditText(this).apply {
            hint = "⌕   Search your apps"
            setSingleLine(true); inputType = InputType.TYPE_CLASS_TEXT
            setTextColor(textColor()); setHintTextColor(muted()); textSize = 14f
            setPadding(dp(16), dp(13), dp(16), dp(13)); background = shape(panelRaised(), stroke(), 18)
            setText(appSearch)
            addTextChangedListener(LauncherTextWatcher { appSearch = it; renderAppGrid() })
        }
        pageContent.addView(search, fullWidth().apply { bottomMargin = dp(13) })
        val grid = GridLayout(this).apply { columnCount = 4; useDefaultMargins = false; id = APP_GRID_ID }
        pageContent.addView(grid, fullWidth())
        fillAppGrid(grid)
        addText("Apps shown here are installed launchable apps on this device.", 10f, muted(), false, dp(10))
    }

    private fun renderAppGrid() {
        val grid = pageContent.findViewById<GridLayout>(APP_GRID_ID) ?: return
        fillAppGrid(grid)
    }

    private fun fillAppGrid(grid: GridLayout) {
        grid.removeAllViews()
        val apps = getLaunchableApps().filter { it.label.contains(appSearch, ignoreCase = true) }
        apps.forEach { app ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = shape(panel(), Color.TRANSPARENT, 19)
                setPadding(dp(3), dp(10), dp(3), dp(9))
                isClickable = true
                setOnClickListener { launchApp(app.packageName) }
            }
            tile.addView(ImageView(this).apply {
                setImageDrawable(app.icon); scaleType = ImageView.ScaleType.FIT_CENTER
            }, LinearLayout.LayoutParams(dp(43), dp(43)))
            tile.addView(label(app.label, 9f, textColor(), false).apply { gravity = Gravity.CENTER; maxLines = 2 })
            grid.addView(tile, GridLayout.LayoutParams().apply {
                width = 0; columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(3), dp(3), dp(3), dp(5))
            })
        }
        if (apps.isEmpty()) grid.addView(label("No matching apps found.", 13f, muted(), false))
    }

    @Suppress("DEPRECATION")
    private fun getLaunchableApps(): List<LaunchableApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                LaunchableApp(info.loadLabel(packageManager).toString(), pkg, info.loadIcon(packageManager))
            }.distinctBy { it.packageName }.sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    private fun launchApp(packageName: String) {
        packageManager.getLaunchIntentForPackage(packageName)?.let(::startActivity)
            ?: toast("This app cannot be opened from the launcher.")
    }

    private fun assistantPage() {
        addText("YOUR SPACE     /     AI", 10f, muted(), true, dp(10))
        addText("Talk to 1DS3J", 28f, textColor(), true, dp(3))
        addText("A personal AI across your configured providers.", 12f, muted(), false, dp(12))

        val routing = card(20)
        routing.orientation = LinearLayout.HORIZONTAL
        routing.gravity = Gravity.CENTER_VERTICAL
        routing.addView(label("AI ROUTING", 10f, accent(), true), LinearLayout.LayoutParams(0, dp(38), 1f))
        val route = android.widget.Spinner(this).apply {
            adapter = android.widget.ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("Automatic", "OpenAI", "Gemini"))
            setSelection(when (routingMode) { "manual_openai" -> 1; "manual_gemini" -> 2; else -> 0 })
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                    routingMode = when (position) { 1 -> "manual_openai"; 2 -> "manual_gemini"; else -> "auto" }
                }
            }
        }
        routing.addView(route)
        pageContent.addView(routing)

        val transcriptPanel = card(22)
        if (transcript.isEmpty()) {
            transcriptPanel.addView(label("✳", 26f, accent(), true))
            transcriptPanel.addView(label("Hello. I'm 1DS3J.", 18f, textColor(), true))
            transcriptPanel.addView(label("Ask a question, explore an idea, or use the microphone to speak. Save and test an API key in Settings first.", 12f, muted(), false))
        }
        transcript.forEach { (fromUser, message) ->
            val bubble = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = shape(if (fromUser) accentSurface() else panelRaised(), if (fromUser) Color.TRANSPARENT else stroke(), 18)
                setPadding(dp(13), dp(10), dp(13), dp(10))
            }
            bubble.addView(label(if (fromUser) "YOU" else "1DS3J", 9f, if (fromUser) accent() else mint(), true))
            bubble.addView(label(message, 13f, textColor(), false))
            transcriptPanel.addView(bubble, fullWidth().apply { bottomMargin = dp(9) })
        }
        pageContent.addView(transcriptPanel, fullWidth().apply { bottomMargin = dp(10) })

        val compose = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        }
        val input = EditText(this).apply {
            hint = "Message your AI…"
            setTextColor(textColor()); setHintTextColor(muted()); textSize = 14f
            minLines = 1; maxLines = 4
            setPadding(dp(14), dp(11), dp(14), dp(11)); background = shape(panelRaised(), stroke(), 19)
            imeOptions = EditorInfo.IME_ACTION_SEND
        }
        compose.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        compose.addView(roundAction("↑", "Send message") { sendFrom(input) }, LinearLayout.LayoutParams(dp(47), dp(47)).apply { leftMargin = dp(6) })
        compose.addView(roundAction("◉", "Start voice input") { startVoiceInput() }, LinearLayout.LayoutParams(dp(47), dp(47)).apply { leftMargin = dp(5) })
        pageContent.addView(compose)
        val voice = label(if (speakReplies) "◖  Voice replies enabled  ·  tap to mute" else "◖  Voice replies muted  ·  tap to enable", 10f, accent(), true)
        voice.setPadding(dp(4), dp(10), 0, dp(5))
        voice.setOnClickListener { speakReplies = !speakReplies; render(Page.AI) }
        pageContent.addView(voice)
        input.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_SEND) { sendFrom(input); true } else false
        }
    }

    private fun sendFrom(input: EditText) {
        val message = input.text.toString().trim()
        if (message.isEmpty() || requestInFlight) return
        input.setText("")
        sendMessage(message)
    }

    private fun sendMessage(message: String) {
        transcript.add(true to message)
        render(Page.AI)
        val store = ApiSecretStore(this)
        val credentials = listOf("openai", "gemini").mapNotNull { provider ->
            store.keyFor(provider).takeIf { it.isNotBlank() }?.let { AiProviderCredential(provider, it, store.modelFor(provider)) }
        }
        if (credentials.isEmpty()) {
            transcript.add(false to "No provider key is saved. Open Settings → Provider Manager, save a key, and test the connection.")
            render(Page.AI); return
        }
        if (!hasValidatedInternet()) {
            transcript.add(false to "1DS3J cannot verify internet access. Turn on Wi-Fi or mobile data, then try again.")
            updateIsland(AssistantState.IDLE, "NO INTERNET", networkSummary())
            render(Page.AI); return
        }
        requestInFlight = true
        updateIsland(AssistantState.THINKING, "THINKING", "Preparing a secure provider request…")
        worker.execute {
            try {
                val selectedMode = when (routingMode) {
                    "manual_openai" -> "manual"
                    "manual_gemini" -> "manual"
                    else -> routingMode
                }
                val selectedProvider = when (routingMode) {
                    "manual_openai" -> "openai"
                    "manual_gemini" -> "gemini"
                    else -> store.activeProvider
                }
                val answer = OpenAiBackendClient(BuildConfig.AI_BACKEND_URL)
                    .sendHybridMessage(message, selectedMode, selectedProvider, credentials)
                runOnUiThread {
                    requestInFlight = false
                    transcript.add(false to answer)
                    updateIsland(AssistantState.SPEAKING, "1DS3J SPEAKING", "Your answer is ready")
                    if (speakReplies && ttsReady) tts.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "1ds3j_answer")
                    render(Page.AI)
                }
            } catch (error: Exception) {
                runOnUiThread {
                    requestInFlight = false
                    transcript.add(false to "I couldn't complete that request. ${error.message ?: "Check the provider key, model, internet and quota."}")
                    updateIsland(AssistantState.IDLE, "NEEDS ATTENTION", "Check AI provider settings")
                    render(Page.AI)
                }
            }
        }
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to 1DS3J")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            updateIsland(AssistantState.LISTENING, "LISTENING", "Speak now…")
            startActivityForResult(intent, VOICE_REQUEST)
        } catch (_: Exception) {
            updateIsland(AssistantState.IDLE, "VOICE UNAVAILABLE", "Speech recognition service unavailable")
            toast("Speech recognition is not available on this phone.")
        }
    }

    @Deprecated("Platform speech recognizer activity is used for Android compatibility.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != VOICE_REQUEST) return
        val spoken = if (resultCode == RESULT_OK) data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() else null
        if (spoken.isNullOrBlank()) {
            updateIsland(AssistantState.IDLE, "STANDBY", "Tap the mic when you want to speak")
        } else {
            updateIsland(AssistantState.THINKING, "VOICE RECEIVED", "Sending your request to 1DS3J")
            sendMessage(spoken)
        }
    }

    private fun controlPage() {
        addText("YOUR SPACE     /     CONTROL", 10f, muted(), true, dp(10))
        addText("Command center", 28f, textColor(), true, dp(4))
        addText("Quick routes and permission-aware assistant tools.", 12f, muted(), false, dp(12))
        listOf(
            Triple("Open App Library", "Find and launch installed apps", Page.APPS),
            Triple("Open AI Conversation", "Voice and text assistant", Page.AI),
            Triple("Open Personalization", "Theme and privacy controls", Page.SETTINGS),
            Triple("Return Home", "Your launcher overview", Page.HOME)
        ).forEach { (title, detail, page) ->
            val item = card(19)
            item.orientation = LinearLayout.HORIZONTAL; item.gravity = Gravity.CENTER_VERTICAL
            val copy = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            copy.addView(label(title, 14f, textColor(), true))
            copy.addView(label(detail, 10f, muted(), false))
            item.addView(copy, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            item.addView(label("›", 25f, accent(), true))
            item.setOnClickListener { render(page) }
            pageContent.addView(item)
        }
        statusCard("VOICE", "Tap-to-talk is ready", "This version starts Android speech recognition only after you tap the microphone. Always-on wake-word detection is not active.")
        statusCard("SCREEN UNDERSTANDING", "Permission-based feature", "Screen capture must be started through Android's system consent dialog. No background screen recording is performed.")
        statusCard("DEVICE ACTIONS", "User-confirmed controls", "The assistant can open apps inside this launcher. Sensitive actions and Accessibility access are never silently enabled.")
    }

    private fun settingsPage() {
        addText("YOUR SPACE     /     SETTINGS", 10f, muted(), true, dp(10))
        addText("Personalize", 28f, textColor(), true, dp(4))
        addText("Your assistant. Your rules.", 13f, muted(), false, dp(12))
        val store = ApiSecretStore(this)
        val api = card(23)
        api.addView(label("AI PROVIDERS", 10f, accent(), true))
        api.addView(label("Secure connection manager", 18f, textColor(), true))
        listOf("openai", "gemini").forEach { provider ->
            api.addView(label("${provider.uppercase()}  ·  ${if (store.keyFor(provider).isNotBlank()) "KEY SAVED" else "NOT CONFIGURED"}", 10f,
                if (store.keyFor(provider).isNotBlank()) mint() else muted(), true))
            api.addView(label("Model: ${store.modelFor(provider)}", 10f, muted(), false))
        }
        api.addView(primaryButton("MANAGE API KEYS  →") {
            startActivity(Intent(this, ApiSettingsActivity::class.java))
        })
        pageContent.addView(api)

        val appearance = card(22)
        appearance.addView(label("APPEARANCE", 10f, accent(), true))
        appearance.addView(label(if (lightTheme) "Pearl Glass" else "Obsidian Glass", 18f, textColor(), true))
        appearance.addView(label("Choose the visual mood of your launcher.", 11f, muted(), false))
        appearance.addView(primaryButton(if (lightTheme) "SWITCH TO OBSIDIAN" else "SWITCH TO PEARL") {
            lightTheme = !lightTheme
            getSharedPreferences("launcher_ui", MODE_PRIVATE).edit().putBoolean("light_theme", lightTheme).apply()
            window.statusBarColor = bg(); window.navigationBarColor = bg()
            buildShell(); render(currentPage)
        })
        pageContent.addView(appearance)

        statusCard("PRIVACY", "Encrypted provider secrets",
            "API keys are encrypted with Android Keystore and sent over HTTPS to the selected provider. Never paste a key into chat.")
        statusCard("MICROPHONE", "User-started only",
            "The mic is activated only after you tap the microphone. No hidden always-on recording is running.")
        statusCard("SCREEN & ACCESSIBILITY", "Explicit permission required",
            "Screen capture and accessibility-based features need separate Android consent and clear in-app controls.")
    }

    private fun toggleIsland() {
        islandExpanded = !islandExpanded
        island.animate().scaleX(if (islandExpanded) 1.015f else 1f).scaleY(if (islandExpanded) 1.06f else 1f).setDuration(180).start()
        islandDetail.text = if (islandExpanded) "Tap to open AI  ·  ${AssistantStateBus.state.name}" else "Tap to open your AI"
        islandTitle.text = if (islandExpanded) "1DS3J  ·  LIVE COMMAND CENTER" else "1DS3J  ·  STANDBY"
        islandGlyph.text = if (islandExpanded) "⌃" else "✳"
    }

    private fun updateIsland(state: AssistantState, title: String, detail: String) {
        AssistantStateBus.set(state)
        islandTitle.text = "1DS3J  ·  $title"
        islandDetail.text = detail.take(72)
        islandGlyph.text = when (state) {
            AssistantState.IDLE -> "✳"
            AssistantState.LISTENING -> "◉"
            AssistantState.THINKING -> "◌"
            AssistantState.SPEAKING -> "♫"
            AssistantState.LOOKING -> "◈"
        }
        islandGlyph.setTextColor(if (state == AssistantState.THINKING) warm() else accent())
    }

    private fun statusCard(title: String, value: String, detail: String) {
        val box = card(20)
        box.addView(label(title, 10f, accent(), true))
        box.addView(label(value, 15f, textColor(), true))
        box.addView(label(detail, 11f, muted(), false))
        pageContent.addView(box)
    }

    private fun addSection(value: String) {
        pageContent.addView(label(value, 10f, accent(), true).apply { setPadding(dp(2), dp(16), 0, dp(8)) })
    }

    private fun addText(value: String, size: Float, color: Int, bold: Boolean, bottom: Int) {
        pageContent.addView(label(value, size, color, bold).apply { setPadding(dp(2), 0, 0, bottom) })
    }

    private fun card(radius: Int = 22) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(panel(), panelRaised())).apply {
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), stroke())
        }
        setPadding(dp(16), dp(16), dp(16), dp(16))
        layoutParams = fullWidth().apply { bottomMargin = dp(11) }
        elevation = dp(2).toFloat()
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        gravity = Gravity.START
        setPadding(0, dp(3), 0, dp(3))
    }

    private fun primaryButton(value: String, click: () -> Unit) = TextView(this).apply {
        text = value; gravity = Gravity.CENTER; textSize = 12f
        typeface = Typeface.DEFAULT_BOLD; setTextColor(if (lightTheme) Color.WHITE else Color.rgb(3, 15, 26))
        background = shape(if (lightTheme) Color.rgb(33, 119, 157) else accent(), Color.TRANSPARENT, 18)
        setPadding(dp(14), dp(15), dp(14), dp(15))
        isClickable = true; setOnClickListener { click() }
        layoutParams = fullWidth().apply { topMargin = dp(11) }
    }

    private fun roundAction(value: String, description: String, click: () -> Unit) = TextView(this).apply {
        text = value; contentDescription = description
        gravity = Gravity.CENTER; textSize = 19f; setTextColor(accent())
        background = shape(panelRaised(), stroke(), 18)
        isClickable = true; setOnClickListener { click() }
    }

    private fun shape(fill: Int, border: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill); cornerRadius = dp(radius).toFloat()
        if (border != Color.TRANSPARENT) setStroke(dp(1), border)
    }

    private fun fullWidth() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(value: String) = android.widget.Toast.makeText(this, value, android.widget.Toast.LENGTH_SHORT).show()

    private fun networkSummary(): String {
        val manager = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return "●  OFFLINE"
        val capabilities = manager.getNetworkCapabilities(network) ?: return "●  CONNECTED"
        val transport = when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Network"
        }
        return if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
            "●  $transport  ·  ONLINE"
        } else {
            "●  $transport  ·  CHECK"
        }
    }

    private fun hasValidatedInternet(): Boolean {
        val manager = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    override fun onResume() {
        super.onResume()
        if (::networkBadge.isInitialized) networkBadge.text = networkSummary()
    }

    private fun bg() = if (lightTheme) Color.rgb(239, 245, 250) else Color.rgb(5, 10, 18)
    private fun panel() = if (lightTheme) Color.rgb(250, 252, 255) else Color.rgb(15, 26, 41)
    private fun panelRaised() = if (lightTheme) Color.rgb(232, 241, 249) else Color.rgb(20, 37, 55)
    private fun stroke() = if (lightTheme) Color.rgb(206, 221, 233) else Color.rgb(45, 72, 94)
    private fun textColor() = if (lightTheme) Color.rgb(22, 39, 56) else Color.rgb(239, 246, 253)
    private fun muted() = if (lightTheme) Color.rgb(93, 113, 131) else Color.rgb(151, 171, 190)
    private fun accent() = if (lightTheme) Color.rgb(29, 139, 177) else Color.rgb(100, 222, 246)
    private fun accentSurface() = if (lightTheme) Color.rgb(218, 239, 248) else Color.rgb(28, 62, 82)
    private fun mint() = Color.rgb(111, 226, 190)
    private fun warm() = Color.rgb(255, 177, 102)

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) tts.language = Locale("en", "IN")
    }

    override fun onDestroy() {
        if (::tts.isInitialized) { tts.stop(); tts.shutdown() }
        worker.shutdownNow()
        super.onDestroy()
    }

    companion object {
        private const val VOICE_REQUEST = 4102
        private const val APP_GRID_ID = 0x1D5301
    }
}

private class LauncherTextWatcher(private val changed: (String) -> Unit) : android.text.TextWatcher {
    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { changed(s?.toString().orEmpty()) }
    override fun afterTextChanged(s: android.text.Editable?) = Unit
}
