package com.noor.wallelock

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.view.animation.LinearInterpolator

/** Wall-E's binocular eyes: the fingerprint "scanner". */
class WallEEyeView(context: Context) : View(context) {

    enum class State { IDLE, SCAN, OK, FAIL }

    private var state = State.IDLE
    private var sweep = 0f
    private var spinner: ValueAnimator? = null

    private val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WColors.RUST }
    private val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WColors.DARK_RUST }
    private val lens = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WColors.SPACE }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val core = Paint(Paint.ANTI_ALIAS_FLAG)

    fun setState(s: State) {
        state = s
        spinner?.cancel()
        spinner = null
        if (s == State.SCAN) {
            spinner = ValueAnimator.ofFloat(0f, 360f).apply {
                duration = 1100
                repeatCount = ValueAnimator.INFINITE
                interpolator = LinearInterpolator()
                addUpdateListener {
                    sweep = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }
        if (s == State.FAIL) {
            ObjectAnimator.ofFloat(this, "translationX", 0f, -20f, 20f, -14f, 14f, 0f)
                .setDuration(420).start()
        }
        invalidate()
    }

    override fun onDetachedFromWindow() {
        spinner?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = minOf(h * 0.42f, w * 0.22f)
        val cy = h / 2f
        val cx1 = w * 0.30f
        val cx2 = w * 0.70f

        c.drawRoundRect(cx1, cy - r * 0.45f, cx2, cy + r * 0.45f, r * 0.2f, r * 0.2f, dark)

        val accent = when (state) {
            State.OK -> WColors.EVE
            State.FAIL -> WColors.DANGER
            else -> WColors.GOLD
        }

        for (cx in floatArrayOf(cx1, cx2)) {
            c.drawCircle(cx, cy, r, body)

            ring.color = WColors.DARK_RUST
            ring.strokeWidth = r * 0.14f
            c.drawCircle(cx, cy, r * 0.93f, ring)

            c.drawCircle(cx, cy, r * 0.76f, lens)

            ring.color = accent
            ring.strokeWidth = r * 0.10f
            ring.alpha = if (state == State.IDLE) 140 else 255

            if (state == State.SCAN) {
                val a = r * 0.62f
                c.drawArc(cx - a, cy - a, cx + a, cy + a, sweep, 110f, false, ring)
                core.color = WColors.GOLD
                core.alpha = 90
                c.drawCircle(cx, cy, r * 0.22f, core)
            } else {
                c.drawCircle(cx, cy, r * 0.62f, ring)
                core.color = accent
                core.alpha = if (state == State.IDLE) 110 else 255
                c.drawCircle(cx, cy, r * 0.26f, core)
            }
        }
    }
}
