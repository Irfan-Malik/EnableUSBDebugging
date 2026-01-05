package com.main.enableusbdebugging

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.util.Log

object DeviceOwnerHelper {

    private const val TAG = "DeviceOwnerHelper"
    private const val PREFS = "enable_usb_prefs"
    private const val KEY_ATTEMPTED = "adb_attempted"

    fun isDeviceOwner(context: Context): Boolean {
        try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            return dpm.isDeviceOwnerApp(context.packageName)
        } catch (e: Exception) {
            Log.e(TAG, "Error checking device owner state", e)
        }
        return false
    }

    fun isAdminActive(context: Context, adminComponent: ComponentName): Boolean {
        try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            return dpm.isAdminActive(adminComponent)
        } catch (e: Exception) {
            Log.e(TAG, "Error checking admin active state", e)
        }
        return false
    }

    /**
     * Attempt to enable ADB (Settings.Global.ADB_ENABLED = 1). Returns true on success.
     * Only works when the app is the device owner and admin is active.
     */
    fun enableAdbIfPossible(context: Context, adminComponent: ComponentName): Boolean {
        Log.d(TAG, "Attempting to enable ADB if possible. SDK=${Build.VERSION.SDK_INT}")

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
            Log.w(TAG, "Device owner APIs require API 21+. Aborting.")
            return false
        }

        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_ATTEMPTED, false)) {
            Log.d(TAG, "ADB enable already attempted previously; skipping.")
            // Still verify current state and return true if already enabled
            try {
                val current = Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0)
                return current == 1
            } catch (e: Exception) {
                Log.e(TAG, "Error reading current ADB_ENABLED", e)
                return false
            }
        }

        try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

            if (!dpm.isAdminActive(adminComponent)) {
                Log.w(TAG, "Admin component is not active. Cannot set global settings.")
                return false
            }
            if (!dpm.isDeviceOwnerApp(context.packageName)) {
                Log.w(TAG, "App is not device owner. Cannot set global settings.")
                return false
            }

            // Attempt to set the global setting
            dpm.setGlobalSetting(adminComponent, Settings.Global.ADB_ENABLED, "1")

            // Verify
            val enabled = Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0)
            val success = enabled == 1
            Log.d(TAG, "After setGlobalSetting, ADB_ENABLED=$enabled")

            // Persist that we've attempted this operation
            prefs.edit().putBoolean(KEY_ATTEMPTED, true).apply()

            return success
        } catch (se: SecurityException) {
            Log.e(TAG, "SecurityException while setting global setting - likely not device owner", se)
        } catch (ie: IllegalArgumentException) {
            Log.e(TAG, "IllegalArgumentException while setting global setting", ie)
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected exception while enabling ADB", e)
        }

        // Persist attempt to avoid repeated failing loops
        try {
            val prefs2 = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs2.edit().putBoolean(KEY_ATTEMPTED, true).apply()
        } catch (e: Exception) {
            // ignore
        }

        return false
    }
}

