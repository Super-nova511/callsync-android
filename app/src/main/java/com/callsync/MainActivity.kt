package com.callsync

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private val requiredPermissions = mutableListOf(
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.READ_PHONE_STATE
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            add(Manifest.permission.POST_NOTIFICATIONS)
    }.toTypedArray()

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        updateStatus(allGranted)
        if (allGranted) startSyncService()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etUrl   = findViewById<EditText>(R.id.etServerUrl)
        val btnSave = findViewById<Button>(R.id.btnSave)
        val btnPerm = findViewById<Button>(R.id.btnPermissions)

        // Pre-fill saved URL
        val saved = PrefsHelper.getServerUrl(this)
        if (saved.isNotEmpty()) etUrl.setText(saved)

        btnSave.setOnClickListener {
            val url = etUrl.text.toString().trim()
            if (url.isNotEmpty()) {
                PrefsHelper.setServerUrl(this, url)
                updateStatus(allPermissionsGranted())
                setStatusText("✅ Server URL saved.")
            } else {
                setStatusText("⚠️ Please enter a valid URL.")
            }
        }

        btnPerm.setOnClickListener {
            permLauncher.launch(requiredPermissions)
        }

        if (allPermissionsGranted() && PrefsHelper.isServerConfigured(this)) {
            updateStatus(true)
            startSyncService()
        } else {
            setStatusText("👋 Enter your server URL, then grant permissions.")
        }
    }

    private fun allPermissionsGranted() = requiredPermissions.all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun updateStatus(permissionsGranted: Boolean) {
        val serverOk = PrefsHelper.isServerConfigured(this)
        setStatusText(when {
            !serverOk          -> "⚠️ Enter and save your server URL first."
            !permissionsGranted -> "⚠️ Permissions not granted. Tap Grant Permissions."
            else               -> "✅ All set! Running silently in background.\nYou can close this screen."
        })
    }

    private fun setStatusText(msg: String) {
        findViewById<TextView>(R.id.tvStatus).text = msg
    }

    private fun startSyncService() {
        startForegroundService(Intent(this, SyncForegroundService::class.java))
    }
}
