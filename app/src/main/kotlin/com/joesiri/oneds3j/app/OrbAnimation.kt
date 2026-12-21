package com.joesiri.oneds3j.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.view.View
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

enum class AssistantState { IDLE, LISTENING, THINKING, SPEAKING, LOOKING }

fun interface AssistantStateListener {
    fun onState(state: AssistantState)
}

/** UI state channel. It does not activate the microphone or perform device actions. */
object AssistantStateBus {
    private val main = Handler(Looper.getMainLooper())
    private val listeners = CopyOnWriteArrayList<AssistantStateListener>()

    @Volatile
    var state: AssistantState = AssistantState.IDLE
        private set

    /** Optional normalized 0..1 input level. Remains zero unless a permitted audio feature sets it. */
    @Volatile
    var level: Float = 0f

    fun set(next: AssistantState) {
        state = next
        main.post { listeners.forEach { it.onState(next) } }
    }

    fun addListener(listener: AssistantStateListener) {
        listeners.addIfAbsent(listener)
        listener.onState(state)
    }

    fun removeListener(listener: AssistantStateListener) {
        listeners.remove(listener)
    }
}

private object OrbPalette {
    val idle = arrayOf(
        floatArrayOf(1f, .25f, .65f), floatArrayOf(.45f, .3f, 1f),
        floatArrayOf(.1f, .55f, 1f), floatArrayOf(.2f, .95f, 1f)
    )
    val listening = arrayOf(
        floatArrayOf(.2f, .9f, 1f), floatArrayOf(.1f, .5f, 1f),
        floatArrayOf(.5f, .4f, 1f), floatArrayOf(.3f, 1f, .8f)
    )
    val thinking = arrayOf(
        floatArrayOf(1f, .55f, .15f), floatArrayOf(1f, .25f, .5f),
        floatArrayOf(.7f, .3f, 1f), floatArrayOf(1f, .85f, .3f)
    )
    val speaking = arrayOf(
        floatArrayOf(1f, .3f, .75f), floatArrayOf(.55f, .35f, 1f),
        floatArrayOf(.15f, .65f, 1f), floatArrayOf(.3f, 1f, .95f)
    )

    fun of(state: AssistantState): Array<FloatArray> = when (state) {
        AssistantState.IDLE -> idle
        AssistantState.LISTENING, AssistantState.LOOKING -> listening
        AssistantState.THINKING -> thinking
        AssistantState.SPEAKING -> speaking
    }
}

/** Smooth state-driven motion and colour transitions for the assistant orb. */
private class OrbDynamics {
    var level = 0f
        private set
    var phase = 0f
        private set
    val colors = Array(4) { OrbPalette.idle[it].clone() }

    private var speed = .1f
    private var startNanos = 0L
    private var lastNanos = 0L

    fun update(state: AssistantState, nowNanos: Long) {
        if (startNanos == 0L) {
            startNanos = nowNanos
            lastNanos = nowNanos
        }
        val dt = min((nowNanos - lastNanos) / 1e9f, .05f).coerceAtLeast(0f)
        val t = (nowNanos - startNanos) / 1e9f
        lastNanos = nowNanos

        var target = when (state) {
            AssistantState.SPEAKING -> .3f + .55f * abs(sin(t * 9f) * sin(t * 3.1f))
            AssistantState.LISTENING, AssistantState.LOOKING ->
                .25f + .25f * abs(sin(t * 5.3f) * sin(t * 1.9f))
            AssistantState.THINKING -> .3f + .1f * sin(t * 10f)
            AssistantState.IDLE -> .06f + .05f * sin(t * 1.4f)
        }
        val inputLevel = AssistantStateBus.level.coerceIn(0f, 1f)
        if (state == AssistantState.LISTENING && inputLevel > target) target = inputLevel
        level += (target - level) * .15f

        val targetSpeed = when (state) {
            AssistantState.IDLE -> .1f
            AssistantState.LISTENING, AssistantState.LOOKING -> .9f
            AssistantState.THINKING -> 2.2f
            AssistantState.SPEAKING -> 1.6f + level * 1.5f
        }
        speed += (targetSpeed - speed) * .05f
        phase = (phase + dt * speed) % 600f

        var palette = OrbPalette.of(state)
        var easing = .06f
        if (state == AssistantState.IDLE) {
            val offset = ((floor(t / 7f).toInt() % 4) + 4) % 4
            palette = Array(4) { OrbPalette.idle[(offset + it) % 4] }
            easing = .012f
        }
        for (i in 0..3) for (channel in 0..2) {
            colors[i][channel] += (palette[i][channel] - colors[i][channel]) * easing
        }
    }
}

/** Lightweight animated orb drawn natively; no image assets or microphone access required. */
class AnimatedOrbView(context: Context) : View(context), AssistantStateListener {
    private val dynamics = OrbDynamics()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var currentState = AssistantStateBus.state

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        contentDescription = "1DS3J animated assistant status orb"
    }

    override fun onState(state: AssistantState) {
        currentState = state
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        AssistantStateBus.addListener(this)
    }

    override fun onDetachedFromWindow() {
        AssistantStateBus.removeListener(this)
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        dynamics.update(currentState, System.nanoTime())
        val cx = w / 2f
        val cy = h / 2f
        val radius = min(w, h) * (.34f + dynamics.level * .035f)

        // Soft outer halo.
        paint.shader = RadialGradient(
            cx, cy, radius * 1.55f,
            intArrayOf(Color.argb(55, 70, 205, 245), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius * 1.55f, paint)

        // Four slowly orbiting colour fields.
        for (i in 0..3) {
            val angle = dynamics.phase * (.45f + i * .035f) + i * (Math.PI.toFloat() / 2f)
            val distance = radius * .34f
            val x = cx + cos(angle) * distance
            val y = cy + sin(angle) * distance
            val rgb = dynamics.colors[i]
            val color = Color.rgb(
                (rgb[0] * 255f).toInt().coerceIn(0, 255),
                (rgb[1] * 255f).toInt().coerceIn(0, 255),
                (rgb[2] * 255f).toInt().coerceIn(0, 255)
            )
            paint.shader = RadialGradient(
                x, y, radius * .92f,
                intArrayOf(Color.argb(225, Color.red(color), Color.green(color), Color.blue(color)),
                    Color.argb(0, Color.red(color), Color.green(color), Color.blue(color))),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(x, y, radius * .92f, paint)
        }
        paint.shader = null
        paint.color = Color.argb(210, 225, 248, 255)
        canvas.drawCircle(cx, cy, radius * .13f, paint)

        postInvalidateOnAnimation()
    }
}
