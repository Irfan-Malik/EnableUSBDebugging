package com.main.enableusbdebugging

import android.app.admin.DevicePolicyManager
import android.content.ContentValues.TAG
import android.os.Bundle
import android.util.Log
import android.widget.TextView
import androidx.activity.ComponentActivity
import android.provider.Settings

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val statusText = TextView(this)
        statusText.setPadding(16, 16, 16, 16)
        setContentView(statusText)

        val dpm = getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val isDeviceOwner = dpm.isDeviceOwnerApp(getPackageName())

        var adbEnabled = 0
        try {
            adbEnabled =
                Settings.Global.getInt(getContentResolver(), Settings.Global.ADB_ENABLED, 0)
        } catch (e: Exception) {
            Log.e(TAG, "Error reading ADB_ENABLED setting", e)
        }


        // Build status string
        val status = StringBuilder()
        status.append("Device Owner: ").append(if (isDeviceOwner) "Yes" else "No").append("\n")
        status.append("USB Debugging: ").append(if (adbEnabled == 1) "Enabled" else "Disabled")


        // Error handling in UI
        if (!isDeviceOwner) {
            status.append("\nError: Device Owner not set. Provisioning may have failed.")
        }
        if (adbEnabled != 1) {
            status.append("\nError: USB Debugging not enabled. Check logs for details.")
        }

        statusText.setText(status.toString())
        Log.d(TAG, "Status: " + status.toString())
    }

}