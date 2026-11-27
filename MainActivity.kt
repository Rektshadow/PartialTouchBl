package com.rektshadow.touchblocker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var tvPermissionStatus: TextView
    private lateinit var btnToggleLockMode: Button
    private var isLocked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvPermissionStatus = findViewById(R.id.tvPermissionStatus)
        val btnGrantOverlay: Button = findViewById(R.id.btnGrantOverlay)
        val btnAddZone: Button = findViewById(R.id.btnAddZone)
        btnToggleLockMode = findViewById(R.id.btnToggleLockMode)
        val btnClearZones: Button = findViewById(R.id.btnClearZones)
        val seekAlpha: SeekBar = findViewById(R.id.seekAlpha)

        requestNotificationPermissionIfNeeded()

        btnGrantOverlay.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } else {
                Toast.makeText(this, "Izin overlay sudah aktif", Toast.LENGTH_SHORT).show()
            }
        }

        btnAddZone.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Aktifkan izin Overlay terlebih dahulu!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            sendServiceAction(TouchBlockerService.ACTION_ADD_ZONE)
        }

        btnToggleLockMode.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Aktifkan izin Overlay terlebih dahulu!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            isLocked = !isLocked
            updateLockButtonText()
            val intent = Intent(this, TouchBlockerService::class.java).apply {
                action = TouchBlockerService.ACTION_SET_LOCKED
                putExtra(TouchBlockerService.EXTRA_LOCKED, isLocked)
            }
            startServiceCompat(intent)
        }

        btnClearZones.setOnClickListener {
            isLocked = false
            updateLockButtonText()
            val intent = Intent(this, TouchBlockerService::class.java).apply {
                action = TouchBlockerService.ACTION_CLEAR_ALL
            }
            startService(intent)
        }

        seekAlpha.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!Settings.canDrawOverlays(this@MainActivity)) return
                val alpha = (progress.coerceIn(5, 100)) / 100f
                val intent = Intent(this@MainActivity, TouchBlockerService::class.java).apply {
                    action = TouchBlockerService.ACTION_SET_ALPHA
                    putExtra(TouchBlockerService.EXTRA_ALPHA, alpha)
                }
                startServiceCompat(intent)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    override fun onResume() {
        super.onResume()
        if (Settings.canDrawOverlays(this)) {
            tvPermissionStatus.text = "Status Izin Overlay: AKTIF (Siap digunakan)"
            tvPermissionStatus.setTextColor(0xFF4ADE80.toInt())
        } else {
            tvPermissionStatus.text = "Status Izin Overlay: BELUM AKTIF"
            tvPermissionStatus.setTextColor(0xFFFBBF24.toInt())
        }
    }

    private fun updateLockButtonText() {
        btnToggleLockMode.text = if (isLocked) {
            "Buka Kunci Zona (Mode Atur Posisi & Ukuran)"
        } else {
            "Kunci Posisi Zona (Aktifkan Blokir Sentuh)"
        }
    }

    private fun sendServiceAction(actionName: String) {
        val intent = Intent(this, TouchBlockerService::class.java).apply {
            action = actionName
        }
        startServiceCompat(intent)
    }

    private fun startServiceCompat(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }
}
