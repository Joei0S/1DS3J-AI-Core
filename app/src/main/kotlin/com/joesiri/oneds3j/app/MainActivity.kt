package com.joesiri.oneds3j.app

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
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
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.TextView
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private enum class Page(val label: String, val glyph: String) {
        HOME("Home", "⌂"), APPS("Apps", "▦"), ASSISTANT("AI", "✳"),
        TOOLS("Tools", "⌘"), SETTINGS("Settings", "⚙")
    }

    private data class LaunchableApp(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)

    private val worker = Executors.newFixedThreadPool(2)
    private val transcript = mutableListOf<Pair<Boolean, String>>()
    private lateinit var content: LinearLayout
    private lateinit var nav: LinearLayout
    private lateinit var islandTitle: TextView
    private lateinit var islandDetail: TextView
    private lateinit var islandHint: TextView
    private var islandExpanded = false
    private lateinit var tts: TextToSpeech
    private var ttsReady = false
    private var speakReplies = true
    private var currentPage = Page.HOME
    private var appSearch = ""
    private var mode = "auto"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        window.decorView.systemUiVisibility = 0
        tts = TextToSpeech(this, this)
        buildShell()
        render(Page.HOME)
    }

    private fun buildShell() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(BG, Color.rgb(13, 25, 42), BG))
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; orientation = LinearLayout.HORIZONTAL }
        header.addView(text("VELA AI", 25f, CYAN, true).apply { letterSpacing = .13f }, LinearLayout.LayoutParams(0, dp(48), 1f))
        header.addView(text("● PERSONAL AI", 10f, MINT, true).apply {
            background = pill(Color.rgb(14, 45, 47), Color.rgb(35, 112, 105))
            setPadding(dp(13), dp(9), dp(13), dp(9))
        })
        root.addView(header)

        val island = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pill(Color.BLACK, Color.rgb(45, 65, 82))
            setPadding(dp(13), dp(9), dp(13), dp(9))
            isClickable = true
            setOnClickListener { clickedView ->
                islandExpanded = !islandExpanded
                islandHint.visibility = if (islandExpanded) View.VISIBLE else View.GONE
                clickedView.animate().scaleX(if (islandExpanded) 1.015f else 1f).scaleY(if (islandExpanded) 1.06f else 1f).setDuration(180).start()
            }
            setOnLongClickListener { render(Page.ASSISTANT); true }
        }
        val dot = TextView(this).apply { text = "●"; textSize = 12f; setTextColor(CYAN) }
        island.addView(dot)
        val islandCopy = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(9), 0, 0, 0) }
        islandTitle = text("VELA  •  STANDBY", 10f, TEXT, true)
        islandDetail = text("Tap to expand live assistant status", 10f, MUTED, false)
        islandHint = text("Long press to open VELA AI  •  Tap again to collapse", 9f, CYAN, true).apply { visibility = View.GONE }
        islandCopy.addView(islandTitle); islandCopy.addView(islandDetail); islandCopy.addView(islandHint)
        island.addView(islandCopy, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        island.addView(text("⌄", 18f, MUTED, true))
        val islandParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        islandParams.topMargin = dp(7); islandParams.bottomMargin = dp(12)
        root.addView(island, islandParams)

        val scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false; overScrollMode = View.OVER_SCROLL_NEVER }
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; clipChildren = false; setPadding(0, 0, 0, dp(12)) }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = pill(PANEL, STROKE)
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        root.addView(nav, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(62)))
        setContentView(root)
    }

    private fun render(page: Page) {
        currentPage = page
        content.removeAllViews()
        when (page) {
            Page.HOME -> homePage()
            Page.APPS -> appsPage()
            Page.ASSISTANT -> assistantPage()
            Page.TOOLS -> toolsPage()
            Page.SETTINGS -> settingsPage()
        }
        nav.removeAllViews()
        Page.values().forEach { item ->
            val selected = item == page
            val tab = TextView(this).apply {
                text = "${item.glyph}\n${item.label}"
                gravity = Gravity.CENTER
                textSize = 10f
                setTextColor(if (selected) CYAN else MUTED)
                typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                if (selected) background = pill(Color.rgb(26, 55, 75), Color.TRANSPARENT)
                setOnClickListener { render(item) }
                isClickable = true
                setPadding(dp(2), dp(5), dp(2), dp(5))
            }
            nav.addView(tab, LinearLayout.LayoutParams(0, dp(52), 1f))
        }
    }

    private fun homePage() {
        addText("YOUR WORLD. ONE ASSISTANT.", 10f, MUTED, true, dp(12))
        addText("Good to see you.", 29f, TEXT, true, dp(2))
        addText("Your apps, your AI, your command center.", 14f, MUTED, false, dp(14))

        val hero = card()
        hero.addView(text("YOUR PERSONAL AI COMPANION", 11f, CYAN, true))
        hero.addView(FemaleAvatarView(this), LinearLayout.LayoutParams(dp(190), dp(190)).apply {
            gravity = Gravity.CENTER; topMargin = dp(2); bottomMargin = dp(3)
        })
        hero.addView(text("Ready when you are", 21f, TEXT, true).apply { gravity = Gravity.CENTER })
        hero.addView(text("Voice • Chat • App control", 12f, MUTED, false).apply { gravity = Gravity.CENTER })
        hero.addView(button("START ASSISTANT  →") { render(Page.ASSISTANT) }, match().apply { topMargin = dp(14) })
        content.addView(hero)

        addSection("QUICK LAUNCH")
        val grid = GridLayout(this).apply { columnCount = 2; useDefaultMargins = false }
        listOf(
            Triple("All Apps", "Search and launch apps", Page.APPS),
            Triple("AI Assistant", "Talk or type", Page.ASSISTANT),
            Triple("Smart Tools", "Commands and shortcuts", Page.TOOLS),
            Triple("System Setup", "AI and appearance", Page.SETTINGS)
        ).forEach { (title, detail, target) ->
            val tile = card().apply {
                addView(text(title, 15f, CYAN, true))
                addView(text(detail, 12f, MUTED, false))
                setOnClickListener { render(target) }
            }
            val p = GridLayout.LayoutParams().apply {
                width = 0; columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            }
            grid.addView(tile, p)
        }
        content.addView(grid)
        val saved = ApiSecretStore(this)
        val configured = ApiSecretStore.PROVIDERS.count { saved.keyFor(it).isNotBlank() }
        statusCard("AI CONNECTION", if (configured > 0) "$configured provider key(s) saved securely" else "No provider key saved",
            "Keys stay encrypted on this device. Open Settings to test a real provider connection.")
    }

    private fun appsPage() {
        addText("App Library", 27f, TEXT, true, dp(4))
        addText("Search and open apps installed on this phone.", 13f, MUTED, false, dp(12))
        val search = EditText(this).apply {
            hint = "Search apps..."
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT
            setTextColor(TEXT); setHintTextColor(MUTED); textSize = 15f
            setPadding(dp(15), dp(12), dp(15), dp(12)); background = pill(PANEL_ALT, STROKE)
            setText(appSearch)
            addTextChangedListener(SimpleTextWatcher { appSearch = it; renderAppGrid() })
        }
        content.addView(search, match().apply { bottomMargin = dp(12) })
        val grid = GridLayout(this).apply { columnCount = 4; useDefaultMargins = false; id = APP_GRID_ID }
        content.addView(grid, match())
        fillAppGrid(grid)
        addText("Only launchable apps are shown. App availability depends on the phone and Android permissions.", 10f, MUTED, false, dp(10))
    }

    private fun renderAppGrid() {
        val grid = content.findViewById<GridLayout>(APP_GRID_ID) ?: return
        fillAppGrid(grid)
    }

    private fun fillAppGrid(grid: GridLayout) {
        grid.removeAllViews()
        val apps = getLaunchableApps().filter { it.label.contains(appSearch, ignoreCase = true) }
        apps.forEach { app ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setPadding(dp(4), dp(10), dp(4), dp(10))
                isClickable = true
                setOnClickListener { launchApp(app.packageName) }
            }
            val icon = ImageView(this).apply { setImageDrawable(app.icon); scaleType = ImageView.ScaleType.FIT_CENTER }
            tile.addView(icon, LinearLayout.LayoutParams(dp(46), dp(46)))
            tile.addView(text(app.label, 10f, TEXT, false).apply { gravity = Gravity.CENTER; maxLines = 2 })
            grid.addView(tile, GridLayout.LayoutParams().apply {
                width = 0; columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(2), dp(3), dp(2), dp(3))
            })
        }
        if (apps.isEmpty()) grid.addView(text("No matching apps found.", 13f, MUTED, false))
    }

    @Suppress("DEPRECATION")
    private fun getLaunchableApps(): List<LaunchableApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = info.loadLabel(packageManager)?.toString() ?: pkg
                LaunchableApp(label, pkg, info.loadIcon(packageManager))
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    private fun launchApp(packageName: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) startActivity(launch)
        else toast("This app cannot be opened from the launcher.")
    }

    private fun assistantPage() {
        addText("Your Assistant", 27f, TEXT, true, dp(3))
        addText("OpenAI and Gemini • direct secure HTTPS requests", 12f, MUTED, false, dp(10))
        val modeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        modeRow.addView(text("ROUTING", 10f, CYAN, true), LinearLayout.LayoutParams(0, dp(42), 1f))
        val modePicker = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("Automatic", "Manual", "Compare all (may cost more)"))
            setSelection(when (mode) { "manual" -> 1; "all" -> 2; else -> 0 })
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                    mode = when (position) { 1 -> "manual"; 2 -> "all"; else -> "auto" }
                }
            }
        }
        modeRow.addView(modePicker)
        content.addView(modeRow)
        val transcriptBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = pill(Color.rgb(8, 17, 29), STROKE)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        if (transcript.isEmpty()) transcriptBox.addView(text("Hi. I’m 1DS3J.\n\nSave and test an OpenAI or Gemini key in Settings, then ask me anything.", 14f, MUTED, false))
        transcript.forEach { (user, message) ->
            val bubble = text(message, 14f, if (user) TEXT else MINT, false)
            bubble.background = pill(if (user) Color.rgb(34, 64, 87) else Color.rgb(20, 39, 51), Color.TRANSPARENT)
            bubble.setPadding(dp(11), dp(9), dp(11), dp(9))
            val p = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            p.bottomMargin = dp(8)
            transcriptBox.addView(bubble, p)
        }
        content.addView(transcriptBox, match().apply { bottomMargin = dp(10) })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val input = EditText(this).apply {
            hint = "Message 1DS3J..."
            setTextColor(TEXT); setHintTextColor(MUTED); textSize = 14f
            minLines = 1; maxLines = 4
            setPadding(dp(12), dp(10), dp(12), dp(10)); background = pill(PANEL_ALT, STROKE)
            imeOptions = EditorInfo.IME_ACTION_SEND
        }
        row.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(smallButton("➤") { sendFrom(input) }, LinearLayout.LayoutParams(dp(48), dp(48)).apply { leftMargin = dp(6) })
        row.addView(smallButton("🎙") { startVoiceInput() }, LinearLayout.LayoutParams(dp(48), dp(48)).apply { leftMargin = dp(5) })
        content.addView(row)
        val speakToggle = TextView(this).apply {
            text = if (speakReplies) "🔊 Voice replies ON  ·  tap to mute" else "🔇 Voice replies OFF  ·  tap to enable"
            textSize = 11f; setTextColor(CYAN); setPadding(0, dp(10), 0, dp(4))
            setOnClickListener { speakReplies = !speakReplies; render(Page.ASSISTANT) }
        }
        content.addView(speakToggle)
        input.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_SEND) { sendFrom(input); true } else false
        }
    }

    private fun sendFrom(input: EditText) {
        val message = input.text.toString().trim()
        if (message.isEmpty()) return
        input.setText("")
        transcript.add(true to message)
        render(Page.ASSISTANT)
        val store = ApiSecretStore(this)
        val providerKeys = ApiSecretStore.PROVIDERS.mapNotNull { provider ->
            val key = store.keyFor(provider)
            if (key.isBlank()) null else AiProviderCredential(provider, key, store.modelFor(provider))
        }
        if (providerKeys.isEmpty()) {
            transcript.add(false to "No API key is saved yet. Open Settings → AI Providers, save a key, and test it.")
            render(Page.ASSISTANT)
            return
        }
        updateIsland(AssistantState.THINKING, "THINKING", "Working on your request…")
        worker.execute {
            try {
                val reply = OpenAiBackendClient(BuildConfig.AI_BACKEND_URL)
                    .sendHybridMessage(message, mode, store.activeProvider, providerKeys)
                runOnUiThread {
                    transcript.add(false to reply)
                    updateIsland(AssistantState.SPEAKING, "1DS3J REPLIED", reply.take(70))
                    if (speakReplies && ttsReady) tts.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "1ds3j_reply")
                    render(Page.ASSISTANT)
                    islandTitle.text = "VELA  •  READY"
                    islandDetail.text = "Tap to continue your conversation"
                }
            } catch (error: Exception) {
                runOnUiThread {
                    transcript.add(false to "AI request failed: ${error.message ?: "Unknown error"}.\n\nCheck the saved key, model ID, internet connection, and provider quota.")
                    updateIsland(AssistantState.IDLE, "NEEDS ATTENTION", "Check AI provider settings")
                    render(Page.ASSISTANT)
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
            updateIsland(AssistantState.IDLE, "VOICE UNAVAILABLE", "Speech service not available")
            toast("Speech recognition is not available on this phone.")
        }
    }

    @Deprecated("Uses the platform speech recognizer activity for broad Android compatibility.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == VOICE_REQUEST) {
            val spoken = if (resultCode == RESULT_OK) data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() else null
            if (!spoken.isNullOrBlank()) {
                updateIsland(AssistantState.THINKING, "YOU SAID", spoken)
                val store = ApiSecretStore(this)
                val keys = ApiSecretStore.PROVIDERS.mapNotNull { p -> store.keyFor(p).takeIf { it.isNotBlank() }?.let { AiProviderCredential(p, it, store.modelFor(p)) } }
                if (keys.isEmpty()) {
                    transcript.add(false to "Voice input received: $spoken\nSave an AI provider key in Settings before asking questions.")
                    render(Page.ASSISTANT)
                } else {
                    transcript.add(true to spoken)
                    val message = spoken
                    worker.execute {
                        try {
                            val answer = OpenAiBackendClient(BuildConfig.AI_BACKEND_URL).sendHybridMessage(message, mode, store.activeProvider, keys)
                            runOnUiThread {
                                transcript.add(false to answer)
                                updateIsland(AssistantState.SPEAKING, "1DS3J REPLIED", answer.take(70))
                                if (speakReplies && ttsReady) tts.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "1ds3j_voice_reply")
                                render(Page.ASSISTANT)
                            }
                        } catch (e: Exception) {
                            runOnUiThread { transcript.add(false to "AI request failed: ${e.message}"); updateIsland(AssistantState.IDLE, "ERROR", "Check provider settings"); render(Page.ASSISTANT) }
                        }
                    }
                    render(Page.ASSISTANT)
                }
            } else updateIsland(AssistantState.IDLE, "STANDBY", "Tap the mic to speak")
        }
    }

    private fun toolsPage() {
        addText("Smart Control", 27f, TEXT, true, dp(4))
        addText("Commands are permission-based and never pretend an action happened.", 12f, MUTED, false, dp(14))
        val commands = listOf("Open Home" to Page.HOME, "Open Apps" to Page.APPS, "Open AI Chat" to Page.ASSISTANT, "Open Settings" to Page.SETTINGS)
        commands.forEach { (label, target) ->
            val row = card().apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                addView(text(label, 15f, TEXT, true), LinearLayout.LayoutParams(0, dp(40), 1f))
                addView(text("→", 20f, CYAN, true))
                setOnClickListener { render(target) }
            }
            content.addView(row)
        }
        statusCard("VOICE CONTROL", "Tap-to-talk enabled", "This build uses Android speech recognition while the app is open. It does not run a hidden always-on microphone or wake-word service.")
        statusCard("APP CONTROL", "Launch installed apps", "Use the Apps tab to search and launch apps available on this phone.")
    }

    private fun settingsPage() {
        addText("System Settings", 27f, TEXT, true, dp(4))
        addText("Personalize your assistant and manage provider access.", 13f, MUTED, false, dp(12))
        val store = ApiSecretStore(this)
        ApiSecretStore.PROVIDERS.forEach { provider ->
            val model = store.modelFor(provider)
            val saved = store.keyFor(provider).isNotBlank()
            statusCard(provider.uppercase(), if (saved) "Secret saved securely" else "Not configured",
                "Model: $model")
        }
        val api = card()
        api.addView(text("AI PROVIDER MANAGER", 11f, CYAN, true))
        api.addView(text("Save, replace, remove, and test OpenAI / Gemini keys.", 13f, MUTED, false))
        api.addView(button("OPEN AI PROVIDER SETTINGS") { startActivity(Intent(this, ApiSettingsActivity::class.java)) }, match())
        content.addView(api)
        val theme = card()
        theme.addView(text("APPEARANCE", 11f, CYAN, true))
        theme.addView(text("Obsidian Glass", 18f, TEXT, true))
        theme.addView(text("Dark glass surfaces, layered depth, soft blue glow, and compact controls.", 12f, MUTED, false))
        content.addView(theme)
        val privacy = card()
        privacy.addView(text("PRIVACY & PERMISSIONS", 11f, CYAN, true))
        privacy.addView(text("Encrypted keys • HTTPS provider calls • user-started voice input", 14f, TEXT, true))
        privacy.addView(text("Voice recognition starts only after tapping the microphone. Provider requests may use paid API quota.", 12f, MUTED, false))
        content.addView(privacy)
    }

    private fun updateIsland(state: AssistantState, title: String, detail: String) {
        AssistantStateBus.set(state)
        islandTitle.text = "VELA  •  $title"
        islandDetail.text = detail
    }

    private fun statusCard(title: String, value: String, detail: String) {
        val box = card()
        box.addView(text(title, 10f, CYAN, true))
        box.addView(text(value, 16f, TEXT, true))
        box.addView(text(detail, 12f, MUTED, false))
        content.addView(box)
    }

    private fun addSection(value: String) {
        content.addView(text(value, 11f, CYAN, true).apply { setPadding(0, dp(14), 0, dp(7)) })
    }

    private fun addText(value: String, size: Float, color: Int, bold: Boolean, bottom: Int) {
        content.addView(text(value, size, color, bold).apply { setPadding(0, 0, 0, bottom) })
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(PANEL, Color.rgb(17, 37, 55))).apply {
            cornerRadius = dp(24).toFloat(); setStroke(dp(1), STROKE)
        }
        setPadding(dp(16), dp(16), dp(16), dp(16))
        val p = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        p.bottomMargin = dp(12)
        layoutParams = p
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        gravity = Gravity.START
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun button(label: String, click: () -> Unit) = TextView(this).apply {
        text = label; gravity = Gravity.CENTER; textSize = 14f
        typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.rgb(4, 18, 30))
        background = pill(CYAN, Color.TRANSPARENT); setPadding(dp(14), dp(14), dp(14), dp(14))
        setOnClickListener { click() }
    }

    private fun smallButton(label: String, click: () -> Unit) = TextView(this).apply {
        text = label; gravity = Gravity.CENTER; textSize = 17f; setTextColor(TEXT)
        background = pill(PANEL_ALT, STROKE); setOnClickListener { click() }
    }

    private fun pill(fill: Int, stroke: Int) = GradientDrawable().apply {
        setColor(fill); cornerRadius = dp(22).toFloat()
        if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
    }

    private fun match() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(value: String) = android.widget.Toast.makeText(this, value, android.widget.Toast.LENGTH_SHORT).show()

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
        private val BG = Color.rgb(5, 11, 20)
        private val PANEL = Color.rgb(16, 29, 44)
        private val PANEL_ALT = Color.rgb(23, 40, 58)
        private val STROKE = Color.rgb(49, 78, 98)
        private val TEXT = Color.rgb(239, 247, 255)
        private val MUTED = Color.rgb(150, 171, 191)
        private val CYAN = Color.rgb(98, 220, 246)
        private val MINT = Color.rgb(110, 235, 190)
    }
}

private class SimpleTextWatcher(val changed: (String) -> Unit) : android.text.TextWatcher {
    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { changed(s?.toString().orEmpty()) }
    override fun afterTextChanged(s: android.text.Editable?) = Unit
}
