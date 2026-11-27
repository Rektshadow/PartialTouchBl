package com.rektshadow.touchblocker

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat

class TouchBlockerService : Service() {

    companion object {
        const val ACTION_ADD_ZONE = "com.rektshadow.touchblocker.ADD_ZONE"
        const val ACTION_SET_LOCKED = "com.rektshadow.touchblocker.SET_LOCKED"
        const val ACTION_SET_ALPHA = "com.rektshadow.touchblocker.SET_ALPHA"
        const val ACTION_CLEAR_ALL = "com.rektshadow.touchblocker.CLEAR_ALL"
        const val EXTRA_LOCKED = "extra_locked"
        const val EXTRA_ALPHA = "extra_alpha"
        private const val CHANNEL_ID = "touch_blocker_channel"
        private const val NOTIF_ID = 101
    }

    private lateinit var windowManager: WindowManager
    private val zones = mutableListOf<ZoneHolder>()
    private var isLocked = false
    private var currentAlpha = 0.45f

    data class ZoneHolder(
        val view: View,
        val params: WindowManager.LayoutParams
    )

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        startForeground(NOTIF_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_ADD_ZONE -> addNewZone()
            ACTION_SET_LOCKED -> {
                isLocked = intent.getBooleanExtra(EXTRA_LOCKED, false)
                applyLockStateToAllZones()
            }
            ACTION_SET_ALPHA -> {
                currentAlpha = intent.getFloatExtra(EXTRA_ALPHA, 0.45f)
                zones.forEach { it.view.alpha = currentAlpha }
            }
            ACTION_CLEAR_ALL -> {
                removeAllZones()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    @SuppressLint("ClickableViewAccessibility", "InflateParams")
    private fun addNewZone() {
        val inflater = LayoutInflater.from(this)
        val zoneView = inflater.inflate(R.layout.overlay_zone, null)

        val density = resources.displayMetrics.density
        val defaultSize = (180 * density).toInt()
        val minSize = (70 * density).toInt()

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            defaultSize,
            defaultSize,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (60 * density).toInt() + (zones.size * 30)
            y = (180 * density).toInt() + (zones.size * 30)
        }

        val root = zoneView.findViewById<FrameLayout>(R.id.zoneRoot)
        val tvLabel = zoneView.findViewById<TextView>(R.id.tvZoneLabel)
        val btnClose = zoneView.findViewById<TextView>(R.id.btnCloseZone)
        val handleResize = zoneView.findViewById<View>(R.id.handleResize)

        zoneView.alpha = currentAlpha

        val holder = ZoneHolder(zoneView, params)

        btnClose.setOnClickListener {
            if (!isLocked) {
                try {
                    windowManager.removeView(zoneView)
                } catch (_: Exception) {}
                zones.remove(holder)
            }
        }

        // Drag to move when unlocked; absorb all touch events when locked
        root.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f

            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                if (isLocked) {
                    // Absorb touch completely so underlying screen ignores it
                    return true
                }
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initialX + (event.rawX - initialTouchX).toInt()
                        params.y = initialY + (event.rawY - initialTouchY).toInt()
                        windowManager.updateViewLayout(zoneView, params)
                        return true
                    }
                }
                return true
            }
        })

        // Drag bottom-right corner handle to resize
        handleResize.setOnTouchListener(object : View.OnTouchListener {
            private var initialW = 0
            private var initialH = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f

            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                if (isLocked) return true
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialW = params.width
                        initialH = params.height
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val newW = (initialW + (event.rawX - initialTouchX).toInt()).coerceAtLeast(minSize)
                        val newH = (initialH + (event.rawY - initialTouchY).toInt()).coerceAtLeast(minSize)
                        params.width = newW
                        params.height = newH
                        windowManager.updateViewLayout(zoneView, params)
                        return true
                    }
                }
                return true
            }
        })

        windowManager.addView(zoneView, params)
        zones.add(holder)
        updateZoneVisuals(zoneView, tvLabel, btnClose, handleResize)
    }

    private fun applyLockStateToAllZones() {
        zones.forEach { holder ->
            val tvLabel = holder.view.findViewById<TextView>(R.id.tvZoneLabel)
            val btnClose = holder.view.findViewById<TextView>(R.id.btnCloseZone)
            val handleResize = holder.view.findViewById<View>(R.id.handleResize)
            updateZoneVisuals(holder.view, tvLabel, btnClose, handleResize)
        }
    }

    private fun updateZoneVisuals(
        zoneView: View,
        tvLabel: TextView,
        btnClose: TextView,
        handleResize: View
    ) {
        if (isLocked) {
            zoneView.setBackgroundResource(R.drawable.zone_bg_locked)
            tvLabel.text = "TERKUNCI"
            btnClose.visibility = View.GONE
            handleResize.visibility = View.GONE
        } else {
            zoneView.setBackgroundResource(R.drawable.zone_bg_edit)
            tvLabel.text = "ZONA BLOKIR\n(Geser)"
            btnClose.visibility = View.VISIBLE
            handleResize.visibility = View.VISIBLE
        }
    }

    private fun removeAllZones() {
        zones.forEach { holder ->
            try {
                windowManager.removeView(holder.view)
            } catch (_: Exception) {}
        }
        zones.clear()
    }

    override fun onDestroy() {
        removeAllZones()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Partial Touch Blocker Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Partial Touch Blocker Aktif")
            .setContentText("Zona pemblokir sentuhan berjalan di layar")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }
}
