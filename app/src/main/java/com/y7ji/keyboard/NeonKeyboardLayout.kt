package com.y7ji.keyboard

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.animation.LinearInterpolator
import android.widget.LinearLayout

class NeonKeyboardLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var phase = 0f
    private var animation: ValueAnimator? = null

    init {
        setWillNotDraw(false)
        clipToPadding = false
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val theme = KeyboardPrefs.theme(context)
        val width = width.toFloat()
        val height = height.toFloat()
        if (width <= 0f || height <= 0f) return

        paint.shader = LinearGradient(
            0f,
            0f,
            width,
            height,
            intArrayOf(0xFF0B1020.toInt(), theme.background, 0xFF17132B.toInt()),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width, height, paint)

        val glowX = width * (0.18f + phase * 0.62f)
        val glowY = height * (0.12f + (1f - phase) * 0.28f)
        paint.shader = RadialGradient(
            glowX,
            glowY,
            width * 0.8f,
            intArrayOf(theme.accent and 0x55FFFFFF.toInt(), 0x00101020),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (animation == null) {
            animation = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 8_000
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = LinearInterpolator()
                addUpdateListener {
                    phase = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }
    }

    override fun onDetachedFromWindow() {
        animation?.cancel()
        animation = null
        super.onDetachedFromWindow()
    }
}
