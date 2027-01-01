package net.kdt.pojavlaunch.aerix.ui

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import net.kdt.pojavlaunch.R

/** Shared splash flag so popups, tours, and video wallpapers wait until the splash finishes. */
object AerixIntroState {
    var active by mutableStateOf(false)
        internal set
}

/** Simple static Flash Client splash: launcher icon above the app name. */
class AerixIntroController(
    private val activity: Activity,
    private val mainContent: View,
    private val onFinished: () -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private val contentRoot = activity.findViewById<ViewGroup>(android.R.id.content)
    private val splashContainer: FrameLayout
    private val touchBlocker: View
    private var finishing = false
    private var cleanedUp = false

    private val finishRunnable = Runnable { finishIntro(animate = true) }

    init {
        AerixIntroState.active = true
        activity.window.setBackgroundDrawable(ColorDrawable(Color.BLACK))

        splashContainer = FrameLayout(activity).apply {
            setBackgroundColor(Color.BLACK)
            alpha = 1f
        }

        val splashContent = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(24), dp(28), dp(24))
        }

        val appIcon = ImageView(activity).apply {
            setImageResource(R.mipmap.ic_launcher)
            contentDescription = "Flash Client"
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        splashContent.addView(appIcon, LinearLayout.LayoutParams(dp(112), dp(112)))

        val appName = TextView(activity).apply {
            text = "Flash Client"
            setTextColor(Color.WHITE)
            textSize = 22f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        splashContent.addView(
            appName,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
        )

        splashContainer.addView(
            splashContent,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )

        touchBlocker = View(activity).apply {
            isClickable = true
            isFocusable = true
            setOnTouchListener { _, _ -> true }
        }

        contentRoot.addView(
            splashContainer,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        contentRoot.addView(
            touchBlocker,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        handler.postDelayed(finishRunnable, SPLASH_DURATION_MS)
    }

    private fun dp(value: Int): Int =
        (value * activity.resources.displayMetrics.density + 0.5f).toInt()

    fun onPause() {
        finishIntro(animate = false)
    }

    fun onDestroy() {
        finishIntro(animate = false)
    }

    private fun finishIntro(animate: Boolean) {
        if (cleanedUp) return
        if (finishing) {
            if (!animate) cleanup()
            return
        }
        finishing = true
        handler.removeCallbacks(finishRunnable)
        (touchBlocker.parent as? ViewGroup)?.removeView(touchBlocker)
        mainContent.alpha = 1f

        if (!animate || activity.isFinishing || activity.isDestroyed) {
            cleanup()
            return
        }

        splashContainer.animate()
            .alpha(0f)
            .setDuration(FADE_OUT_MS)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .withEndAction { cleanup() }
            .start()
    }

    private fun cleanup() {
        if (cleanedUp) return
        cleanedUp = true
        finishing = true
        handler.removeCallbacks(finishRunnable)
        (touchBlocker.parent as? ViewGroup)?.removeView(touchBlocker)
        (splashContainer.parent as? ViewGroup)?.removeView(splashContainer)
        mainContent.alpha = 1f
        activity.window.setBackgroundDrawable(null)
        AerixIntroState.active = false
        onFinished()
    }

    companion object {
        private const val SPLASH_DURATION_MS = 1_800L
        private const val FADE_OUT_MS = 260L
    }
}
