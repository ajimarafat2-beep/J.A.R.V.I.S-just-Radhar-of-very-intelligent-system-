package com.example.voice

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import com.example.MainActivity
import com.example.ui.JarvisHologramOrb
import kotlin.math.abs

/**
 * Slice C — floating mini orb + voice keyboard (P2-4).
 *
 * A small Jarvis orb that floats over any app. Tap it to talk to Jarvis
 * (opens the app and starts live voice, like the wake word does); drag it
 * to move it; long-press it to dismiss it.
 *
 * Overlay permission is asked once, from the Tools menu in MainActivity —
 * this service never asks by itself. If the permission is missing,
 * [start] returns false and the caller opens the permission page.
 */
class JarvisFloatingOrbService : Service() {

    private var windowManager: WindowManager? = null
    private var orbView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
        val wm = windowManager ?: run { stopSelf(); return }

        val orbPx = (72 * resources.displayMetrics.density).toInt()
        val params = WindowManager.LayoutParams(
            orbPx,
            orbPx,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 400
        }
        layoutParams = params

        val view = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                JarvisHologramOrb(
                    size = 56.dp,
                    activeGold = true,
                    animate = true,
                    modifier = Modifier.size(56.dp)
                )
            }
        }
        view.setOnTouchListener(OrbTouchListener())
        orbView = view
        runCatching { wm.addView(view, params) }.onFailure { stopSelf() }
    }

    override fun onDestroy() {
        runCatching {
            orbView?.let { windowManager?.removeView(it) }
        }
        orbView = null
        windowManager = null
        super.onDestroy()
    }

    private inner class OrbTouchListener : View.OnTouchListener {
        private var downX = 0f
        private var downY = 0f
        private var startX = 0
        private var startY = 0
        private var moved = false
        private var downAt = 0L

        override fun onTouch(v: View, event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = layoutParams?.x ?: 0
                    startY = layoutParams?.y ?: 0
                    moved = false
                    downAt = System.currentTimeMillis()
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downX).toInt()
                    val dy = (event.rawY - downY).toInt()
                    if (abs(dx) > 12 || abs(dy) > 12) moved = true
                    layoutParams?.let { params ->
                        params.x = startX + dx
                        params.y = startY + dy
                        runCatching { windowManager?.updateViewLayout(v, params) }
                    }
                }
                MotionEvent.ACTION_UP -> {
                    val heldMs = System.currentTimeMillis() - downAt
                    if (!moved && heldMs < 600) {
                        openJarvisVoice()
                    } else if (!moved && heldMs >= 600) {
                        // Long-press: dismiss the orb.
                        Toast.makeText(
                            this@JarvisFloatingOrbService,
                            "Floating orb off, Sir.",
                            Toast.LENGTH_SHORT
                        ).show()
                        stopSelf()
                    }
                }
            }
            return true
        }
    }

    private fun openJarvisVoice() {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_ASSIST
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { startActivity(intent) }
    }

    companion object {
        fun canDrawOverlays(context: Context): Boolean =
            Settings.canDrawOverlays(context)

        /** Starts the orb. Returns false when the overlay permission is missing. */
        fun start(context: Context): Boolean {
            if (!canDrawOverlays(context)) return false
            return runCatching {
                context.startService(Intent(context, JarvisFloatingOrbService::class.java))
                true
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, JarvisFloatingOrbService::class.java))
            }
        }

        /** Intent that sends the user to the one-time overlay permission page. */
        fun overlayPermissionIntent(context: Context): Intent =
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                data = android.net.Uri.parse("package:" + context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
    }
}
