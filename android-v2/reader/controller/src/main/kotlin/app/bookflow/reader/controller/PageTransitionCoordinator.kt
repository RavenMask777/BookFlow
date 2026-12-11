package app.bookflow.reader.controller

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import app.bookflow.core.model.PageTransitionMode

/**
 * Coordinates native Kotlin page-turn transitions using an outgoing hardware-accelerated
 * bitmap snapshot overlay over the WebView — zero DOM cloning.
 */
class PageTransitionCoordinator(private val overlayView: ImageView) {
    private var reusableBitmap: Bitmap? = null
    private val interpolator = DecelerateInterpolator(1.6f)

    fun captureAndAnimateTransition(
        contentView: View,
        mode: PageTransitionMode,
        forward: Boolean,
        commitNewPage: () -> Unit,
        onTransitionComplete: () -> Unit
    ) {
        cancel()
        val w = contentView.width
        val h = contentView.height
        if (mode == PageTransitionMode.INSTANT || w <= 0 || h <= 0) {
            commitNewPage()
            onTransitionComplete()
            return
        }

        val captured = runCatching {
            val bmp = acquireBitmap(w, h)
            bmp.eraseColor(android.graphics.Color.TRANSPARENT)
            val canvas = Canvas(bmp)
            contentView.draw(canvas)
            bmp
        }.getOrNull()

        commitNewPage()

        if (captured == null) {
            onTransitionComplete()
            return
        }

        overlayView.setImageBitmap(captured)
        overlayView.visibility = View.VISIBLE
        overlayView.alpha = 1f
        overlayView.translationX = 0f

        when (mode) {
            PageTransitionMode.FADE -> {
                overlayView.animate()
                    .alpha(0f)
                    .setDuration(170L)
                    .setInterpolator(interpolator)
                    .setListener(endListener(onTransitionComplete))
                    .start()
            }
            PageTransitionMode.SLIDE -> {
                val targetX = if (forward) -w.toFloat() else w.toFloat()
                overlayView.animate()
                    .translationX(targetX)
                    .alpha(0.92f)
                    .setDuration(190L)
                    .setInterpolator(interpolator)
                    .setListener(endListener(onTransitionComplete))
                    .start()
            }
            PageTransitionMode.INSTANT -> {
                clearOverlay()
                onTransitionComplete()
            }
        }
    }

    private fun acquireBitmap(w: Int, h: Int): Bitmap {
        val existing = reusableBitmap
        if (existing != null && !existing.isRecycled && existing.width == w && existing.height == h) {
            return existing
        }
        existing?.recycle()
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
            reusableBitmap = it
        }
    }

    private fun endListener(onComplete: () -> Unit): Animator.AnimatorListener =
        object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                overlayView.animate().setListener(null)
                clearOverlay()
                onComplete()
            }

            override fun onAnimationCancel(animation: Animator) {
                overlayView.animate().setListener(null)
                clearOverlay()
            }
        }

    fun cancel() {
        overlayView.animate().setListener(null).cancel()
        clearOverlay()
    }

    fun releaseMemory() {
        cancel()
        reusableBitmap?.recycle()
        reusableBitmap = null
    }

    private fun clearOverlay() {
        overlayView.setImageDrawable(null)
        overlayView.visibility = View.GONE
        overlayView.alpha = 1f
        overlayView.translationX = 0f
    }
}
