package com.pbmobile.cheatmenu

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var buttonView: View? = null
    private var panelView: View? = null
    private var crosshair: CrosshairView? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        startForeground(1, buildNotification())
        addFloatingButton()
    }

    private fun buildNotification(): Notification {
        val channelId = "pb_cheat_menu"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val ch = NotificationChannel(channelId, "PB Cheat Menu", NotificationManager.IMPORTANCE_LOW)
            nm.createNotificationChannel(ch)
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(this, channelId)
        else Notification.Builder(this)
        return builder.setContentTitle("PB Cheat Menu aktif")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .build()
    }

    private fun addFloatingButton() {
        val btn = Button(this).apply {
            text = "⚙"
            textSize = 18f
            setOnClickListener { togglePanel() }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 200
        }
        btn.setOnTouchListener(object : View.OnTouchListener {
            var dx = 0
            var dy = 0
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> { dx = params.x - e.rawX.toInt(); dy = params.y - e.rawY.toInt() }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = e.rawX.toInt() + dx
                        params.y = e.rawY.toInt() + dy
                        wm.updateViewLayout(v, params)
                    }
                }
                return false
            }
        })
        wm.addView(btn, params)
        buttonView = btn
    }

    private fun togglePanel() {
        if (panelView != null) {
            wm.removeView(panelView)
            panelView = null
            return
        }
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xCC000000.toInt())
            setPadding(32, 32, 32, 32)
        }
        val crossSwitch = Switch(this).apply { text = "Crosshair"; setTextColor(0xFFFFFFFF.toInt()) }
        crossSwitch.setOnCheckedChangeListener { _, on ->
            if (on) showCrosshair() else hideCrosshair()
        }
        val sizeBtn = Button(this).apply {
            text = "Ukuran +"
            setOnClickListener {
                crosshair?.let {
                    it.size = it.size + 4f
                    it.invalidate()
                }
            }
        }
        val colorBtn = Button(this).apply {
            text = "Warna"
            setOnClickListener {
                crosshair?.let {
                    it.color = when (it.color) {
                        0xFFFF0000.toInt() -> 0xFF00FF00.toInt()
                        0xFF00FF00.toInt() -> 0xFF00FFFF.toInt()
                        else -> 0xFFFF0000.toInt()
                    }
                    it.invalidate()
                }
            }
        }
        panel.addView(crossSwitch)
        panel.addView(sizeBtn)
        panel.addView(colorBtn)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }
        wm.addView(panel, params)
        panelView = panel
    }

    private fun showCrosshair() {
        if (crosshair != null) return
        val view = CrosshairView(this)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }
        wm.addView(view, params)
        crosshair = view
    }

    private fun hideCrosshair() {
        crosshair?.let {
            wm.removeView(it)
            crosshair = null
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        buttonView?.let { wm.removeView(it) }
        panelView?.let { wm.removeView(it) }
        crosshair?.let { wm.removeView(it) }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
