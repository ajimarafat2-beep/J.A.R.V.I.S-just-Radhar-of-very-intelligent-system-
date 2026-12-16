package com.example.voice

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.example.MainActivity
import kotlin.math.abs

/** Floating circle robot-head overlay with arc fast-action menu. Drag to move (position remembered). */
class JarvisFloatingHeadService : Service() {
    private var wm: WindowManager? = null
    private var root: View? = null
    private var params: WindowManager.LayoutParams? = null
    private var menu: LinearLayout? = null
    private var muted = false
    private var captionsOn = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!canDraw(this)) { stopSelf(); return }
        wm = getSystemService(WINDOW_SERVICE) as? WindowManager
        val prefs = getSharedPreferences("jarvis_floating", MODE_PRIVATE)
        val size = (76 * resources.displayMetrics.density).toInt()
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.getInt("x", 24); y = prefs.getInt("y", 320)
        }
        val head = TextView(this).apply {
            text = "● ●"; textSize = 18f; setTextColor(Color.rgb(232, 242, 255)); gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL; setColor(Color.rgb(43, 73, 163))
                setStroke(10, Color.rgb(147, 166, 200))
            }
            layoutParams = FrameLayout.LayoutParams(size, size)
            contentDescription = "Jarvis floating robot head"
        }
        menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = View.GONE
            listOf("Camera", "Microphone", "Screen Share", "Captions", "Settings").forEach { label ->
                addView(Button(this@JarvisFloatingHeadService).apply {
                    text = label; setOnClickListener { onAction(label) }
                })
            }
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(head); addView(menu)
        }
        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0; var moved = false
        head.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY
                    startX = params!!.x; startY = params!!.y; moved = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - downX).toInt(); val dy = (e.rawY - downY).toInt()
                    if (abs(dx) > 12 || abs(dy) > 12) moved = true
                    params!!.x = startX + dx; params!!.y = startY + dy
                    runCatching { wm?.updateViewLayout(root, params) }; true }
                MotionEvent.ACTION_UP -> {
                    prefs.edit().putInt("x", params!!.x).putInt("y", params!!.y).apply()
                    if (!moved) menu?.visibility =
                        if (menu?.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                    v.performClick(); true }
                else -> false
            }
        }
        root = container
        runCatching { wm?.addView(container, params) }.onFailure { stopSelf() }
    }

    private fun onAction(label: String) {
        when (label) {
            "Microphone" -> { muted = !muted
                Toast.makeText(this, if (muted) "Microphone muted" else "Microphone on", Toast.LENGTH_SHORT).show() }
            "Captions" -> { captionsOn = !captionsOn
                Toast.makeText(this, if (captionsOn) "Captions on" else "Captions off", Toast.LENGTH_SHORT).show() }
            "Screen Share" -> openApp("screen_share")
            "Camera" -> openApp("camera")
            "Settings" -> openApp("settings")
        }
        menu?.visibility = View.GONE
    }

    private fun openApp(action: String) {
        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("jarvis_floating_action", action)
        })
    }

    override fun onDestroy() {
        runCatching { root?.let { wm?.removeView(it) } }
        super.onDestroy()
    }

    companion object {
        fun canDraw(ctx: Context): Boolean =
            Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(ctx)
        fun start(ctx: Context): Boolean {
            if (!canDraw(ctx)) return false
            ctx.startService(Intent(ctx, JarvisFloatingHeadService::class.java)); return true
        }
        fun stop(ctx: Context) = ctx.stopService(Intent(ctx, JarvisFloatingHeadService::class.java))
    }
}
