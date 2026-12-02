package com.example.nusantarawear_new1.utils

import android.animation.AnimatorInflater
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import com.example.nusantarawear_new1.R

object MicroInteractions {

    /**
     * Terapkan efek press/scale halus (0.96f) pada tombol menggunakan StateListAnimator.
     */
    fun applyButtonPressAnimation(vararg views: View) {
        views.forEach { view ->
            try {
                view.stateListAnimator = AnimatorInflater.loadStateListAnimator(
                    view.context,
                    R.animator.btn_press_scale
                )
            } catch (_: Exception) {
                attachTouchScale(view, 0.96f, 90L)
            }
        }
    }

    /**
     * Terapkan efek hover/touch lift halus (1.015f + elevasi) pada kartu produk atau menu.
     */
    fun applyCardTouchFeedback(vararg views: View) {
        views.forEach { view ->
            try {
                view.stateListAnimator = AnimatorInflater.loadStateListAnimator(
                    view.context,
                    R.animator.card_touch_lift
                )
            } catch (_: Exception) {
                attachTouchScale(view, 1.015f, 110L)
            }
        }
    }

    /**
     * Transisi fade-in halus saat konten asli menggantikan skeleton shimmer.
     */
    fun fadeInContent(view: View, durationMs: Long = 220L) {
        if (view.visibility != View.VISIBLE) {
            view.alpha = 0f
            view.visibility = View.VISIBLE
        }
        view.animate()
            .alpha(1f)
            .setDuration(durationMs)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    private fun attachTouchScale(view: View, targetScale: Float, durationMs: Long) {
        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate()
                        .scaleX(targetScale)
                        .scaleY(targetScale)
                        .setDuration(durationMs)
                        .start()
                }
                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    v.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(140L)
                        .start()
                }
            }
            false
        }
    }
}
