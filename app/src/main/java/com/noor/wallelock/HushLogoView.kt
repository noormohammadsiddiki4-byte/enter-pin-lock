package com.noor.wallelock

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.view.View
import android.view.animation.LinearInterpolator

/**
 * The HUSH mark: the user's own hand-drawn dove + HUSH wordmark (transparent PNG).
 *
 * It behaves like the old Wall-E eyes: it IS the fingerprint scanner.
 * Tapping the mark (or its eye) shows the fingerprint prompt.
 *
 *  - IDLE : soft breathing glow around the mark
 *  - SCAN : a gold arc sweeps around the mark
 *  - OK   : flashes green and pulses once
 *  - FAIL : flashes red and shakes
 */
class HushLogoView(context: Context) : View(context) {

    enum class State { IDLE, SCAN, OK, FAIL }

    private var state = State.IDLE
    private var sweep = 0f
    private var glow = 0f
    private var spinner: ValueAnimator? = null
    private var breather: ValueAnimator? = null

    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val tint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val logo = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }

    private var bmp: Bitmap? = null
    private val dst = RectF()

    init {
        val id = resources.getIdentifier("hush_logo", "drawable", context.packageName)
        if (id != 0) bmp = BitmapFactory.decodeResource(resources, id)
        startBreathing()
    }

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
            ObjectAnimator.ofFloat(this, "translationX", 0f, -18f, 18f, -12f, 12f, 0f)
                .setDuration(420).start()
        }
        if (s == State.OK) {
            ObjectAnimator.ofFloat(this, "scaleX", 1f, 1.1f, 1f).setDuration(360).start()
            ObjectAnimator.ofFloat(this, "scaleY", 1f, 1.1f, 1f).setDuration(360).start()
        }
        invalidate()
    }

    private fun startBreathing() {
        breather = ValueAnimator.ofFloat(0.4f, 1f).apply {
            duration = 2200
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            addUpdateListener {
                glow = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        spinner?.cancel()
        breather?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f

        val accent = when (state) {
            State.OK -> WColors.EVE
            State.FAIL -> WColors.DANGER
            else -> WColors.GOLD
        }

        // Outer scanning ring around the whole mark.
        ring.color = if (state == State.SCAN) WColors.GOLD else WColors.DARK_RUST
        ring.strokeWidth = w * 0.012f
        ring.alpha = if (state == State.IDLE) (60 + (glow * 110).toInt()).coerceAtMost(170) else 255
        val r = minOf(w, h) * 0.46f
        c.drawCircle(cx, cy, r, ring)

        if (state == State.SCAN) {
            ring.color = accent
            ring.strokeWidth = w * 0.018f
            ring.alpha = 255
            c.drawArc(cx - r, cy - r, cx + r, cy + r, sweep, 110f, false, ring)
        }

        // The user's own logo, drawn centred and square.
        val b = bmp
        if (b != null) {
            val side = minOf(w, h) * 0.80f
            dst.set(cx - side / 2f, cy - side / 2f, cx + side / 2f, cy + side / 2f)
            c.drawBitmap(b, null, dst, logo)
        }

        // On OK / FAIL, wash the mark with the state colour.
        if (state == State.OK || state == State.FAIL) {
            tint.color = accent
            tint.alpha = 120
            tint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
            val b2 = bmp
            if (b2 != null) c.drawBitmap(b2, null, dst, tint)
            tint.xfermode = null
        }
    }

    /** True if the given touch point lands on the mark. */
    fun hitEye(x: Float, y: Float): Boolean {
        val cx = width / 2f
        val cy = height / 2f
        val tap = minOf(width, height) * 0.40f
        val dx = x - cx
        val dy = y - cy
        return dx * dx + dy * dy <= tap * tap
    }
}
