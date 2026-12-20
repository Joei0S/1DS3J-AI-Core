package com.joesiri.oneds3j.app

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.joesiri.oneds3j.core.runtime.CoreRuntime

class MainActivity : Activity() {
    private val runtime = CoreRuntime()
    private lateinit var conversation: TextView
    private lateinit var input: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(9, 12, 20)
        window.navigationBarColor = Color.rgb(9, 12, 20)
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 24, 20, 16)
            setBackgroundColor(Color.rgb(9, 12, 20))
        }

        val title = TextView(this).apply {
            text = "1DS3J"
            textSize = 30f
            setTextColor(Color.rgb(100, 220, 255))
            gravity = Gravity.CENTER
        }
        root.addView(title, matchWrap())

        val subtitle = TextView(this).apply {
            text = "PERSONAL AI SYSTEM  •  CORE ONLINE"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(150, 165, 185))
            setPadding(0, 6, 0, 22)
        }
        root.addView(subtitle, matchWrap())

        conversation = TextView(this).apply {
            text = "Welcome to 1DS3J.\n\nThe Android shell is running and connected to the Kotlin core.\n\nAI model: not connected yet. This build is the installable foundation."
            textSize = 16f
            setTextColor(Color.rgb(225, 232, 242))
            setPadding(16, 18, 16, 18)
            setBackgroundColor(Color.rgb(20, 27, 40))
        }
        val scroll = ScrollView(this).apply { addView(conversation) }
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        input = EditText(this).apply {
            hint = "Type a message..."
            setHintTextColor(Color.rgb(125, 140, 160))
            setTextColor(Color.WHITE)
            textSize = 16f
            setSingleLine(false)
            setPadding(14, 12, 14, 12)
            setBackgroundColor(Color.rgb(24, 33, 48))
        }
        root.addView(input, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 14 })

        val send = Button(this).apply {
            text = "SEND"
            setOnClickListener { sendMessage() }
        }
        root.addView(send, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 8 })

        setContentView(root)
    }

    private fun sendMessage() {
        val message = input.text.toString().trim()
        if (message.isEmpty()) return
        conversation.append("\n\nYOU: $message")
        conversation.append("\n\n1DS3J: Your message reached the app shell. Connect a language model in the next development phase to generate intelligent answers.")
        input.text.clear()
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )

    override fun onDestroy() {
        runtime.shutdown()
        super.onDestroy()
    }
}
