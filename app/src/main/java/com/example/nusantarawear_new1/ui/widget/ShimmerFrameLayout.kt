package com.example.nusantarawear_new1.ui.widget

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import com.example.nusantarawear_new1.R

/**
 * Container ringan untuk efek Skeleton Shimmer 60fps tanpa dependensi eksternal.
 * Animasi otomatis berhenti saat view disembunyikan atau dilepas agar bebas memory leak.
 */
class ShimmerFrameLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val shimmerPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shaderMatrix = Matrix()
    private var shimmerGradient: LinearGradient? = null
    private var animator: ValueAnimator? = null
    private var translateFraction: Float = -1f
    private var isShimmerActive: Boolean = false

    private val highlightColor: Int = (ContextCompat.getColor(context, R.color.warm_stone) and 0x00FFFFFF) or 0x38000000
    private val midColor: Int = (ContextCompat.getColor(context, R.color.sage_olive) and 0x00FFFFFF) or 0x1A000000

    init {
        setWillNotDraw(false)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            shimmerGradient = LinearGradient(
                0f, 0f, w * 0.65f, h * 0.25f,
                intArrayOf(0x00000000, midColor, highlightColor, midColor, 0x00000000),
                floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f),
                Shader.TileMode.CLAMP
            )
            shimmerPaint.shader = shimmerGradient
        }
    }

    fun startShimmer() {
        if (isShimmerActive && animator?.isRunning == true) return
        isShimmerActive = true
        animator?.cancel()
        animator = ValueAnimator.ofFloat(-1f, 2f).apply {
            duration = 1250L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                translateFraction = anim.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun stopShimmer() {
        isShimmerActive = false
        animator?.cancel()
        animator = null
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (!isShimmerActive || shimmerGradient == null || width <= 0 || height <= 0) return
        shaderMatrix.reset()
        shaderMatrix.setTranslate(width * translateFraction, 0f)
        shimmerGradient?.setLocalMatrix(shaderMatrix)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), shimmerPaint)
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility != View.VISIBLE) {
            stopShimmer()
        } else if (isShimmerActive) {
            startShimmer()
        }
    }

    override fun onDetachedFromWindow() {
        stopShimmer()
        super.onDetachedFromWindow()
    }
}
