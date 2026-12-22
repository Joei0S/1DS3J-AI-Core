package com.joesiri.oneds3j.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import kotlin.math.min
import kotlin.math.sin

/**
 * Stylized, original female AI guide avatar drawn locally with Canvas.
 * The portrait is decorative; it does not represent or impersonate a real person.
 */
class FemaleAvatarView(context: Context) : View(context), AssistantStateListener {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var state = AssistantStateBus.state
    private var phase = 0f

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        contentDescription = "VELA female AI assistant avatar"
    }

    override fun onState(state: AssistantState) {
        this.state = state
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
        val size = min(width, height).toFloat()
        if (size <= 0f) return
        phase += when (state) {
            AssistantState.IDLE -> .012f
            AssistantState.LISTENING -> .045f
            AssistantState.THINKING -> .075f
            AssistantState.SPEAKING -> .11f
            AssistantState.LOOKING -> .035f
        }
        val cx = width / 2f
        val cy = height / 2f
        val s = size / 220f
        fun p(v: Float) = v * s

        val glow = when (state) {
            AssistantState.THINKING -> Color.rgb(104, 150, 255)
            AssistantState.SPEAKING -> Color.rgb(75, 235, 255)
            else -> Color.rgb(65, 170, 255)
        }
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(34, 40, 160, 255)
        canvas.drawCircle(cx, cy, p(101f + 3f * sin(phase)), paint)
        paint.color = Color.argb(65, 55, 205, 255)
        canvas.drawCircle(cx, cy, p(86f + 2f * sin(phase * 1.4f)), paint)

        // Shoulder silhouette and high-collar jacket.
        paint.color = Color.rgb(18, 45, 83)
        canvas.drawOval(RectF(cx-p(65f), cy+p(49f), cx+p(65f), cy+p(101f)), paint)
        paint.color = Color.rgb(39, 116, 170)
        canvas.drawRoundRect(RectF(cx-p(29f), cy+p(48f), cx+p(29f), cy+p(86f)), p(10f), p(10f), paint)

        // Hair behind the face.
        paint.color = Color.rgb(20, 31, 62)
        canvas.drawOval(RectF(cx-p(53f), cy-p(72f), cx+p(53f), cy+p(65f)), paint)
        canvas.drawOval(RectF(cx-p(55f), cy-p(43f), cx-p(31f), cy+p(61f)), paint)
        canvas.drawOval(RectF(cx+p(31f), cy-p(43f), cx+p(55f), cy+p(61f)), paint)

        // Face and neck.
        paint.color = Color.rgb(229, 190, 179)
        canvas.drawRoundRect(RectF(cx-p(12f), cy+p(35f), cx+p(12f), cy+p(62f)), p(8f), p(8f), paint)
        canvas.drawOval(RectF(cx-p(39f), cy-p(52f), cx+p(39f), cy+p(47f)), paint)

        // Hair fringe.
        paint.color = Color.rgb(27, 42, 78)
        val fringe = android.graphics.Path().apply {
            moveTo(cx-p(40f), cy-p(18f))
            cubicTo(cx-p(47f), cy-p(65f), cx+p(12f), cy-p(75f), cx+p(43f), cy-p(30f))
            cubicTo(cx+p(23f), cy-p(23f), cx+p(7f), cy-p(18f), cx-p(4f), cy-p(28f))
            cubicTo(cx-p(16f), cy-p(12f), cx-p(28f), cy-p(15f), cx-p(40f), cy-p(18f))
            close()
        }
        canvas.drawPath(fringe, paint)

        // Eyes, subtle highlights and a calm smile.
        paint.color = Color.rgb(43, 55, 82)
        canvas.drawOval(RectF(cx-p(23f), cy-p(5f), cx-p(10f), cy+p(1f)), paint)
        canvas.drawOval(RectF(cx+p(10f), cy-p(5f), cx+p(23f), cy+p(1f)), paint)
        paint.color = Color.WHITE
        canvas.drawCircle(cx-p(15f), cy-p(3f), p(1.7f), paint)
        canvas.drawCircle(cx+p(18f), cy-p(3f), p(1.7f), paint)
        paint.color = Color.rgb(176, 91, 112)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = p(2f)
        val smile = android.graphics.Path().apply {
            moveTo(cx-p(9f), cy+p(19f))
            quadTo(cx, cy+p(26f), cx+p(9f), cy+p(19f))
        }
        canvas.drawPath(smile, paint)
        paint.style = Paint.Style.FILL

        // Cyan ear accents and a tiny forehead light.
        paint.color = glow
        canvas.drawCircle(cx-p(43f), cy+p(5f), p(3f), paint)
        canvas.drawCircle(cx+p(43f), cy+p(5f), p(3f), paint)
        paint.color = Color.argb(190, 160, 245, 255)
        canvas.drawCircle(cx, cy-p(35f), p(2.4f), paint)

        postInvalidateOnAnimation()
    }
}
