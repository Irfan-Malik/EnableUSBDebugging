package com.main.enableusbdebugging

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log


class AdminReceiver : DeviceAdminReceiver() {

    val TAG: String = "AdminReceiver"

    /**
     * Called when provisioning is complete (device is now in Device Owner mode).
     * Enables USB debugging using DevicePolicyManager (privileged API for Device Owners).
     * Logs the process and handles errors.
     */

//    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
//        super.onProfileProvisioningComplete(context, intent)
//    }
    // The framework expects a non-null Intent parameter here.
    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {

        Log.d(TAG, "Provisioning complete. Attempting to enable USB debugging.")

        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = getComponentName(context)

        try {
            // Enable USB debugging (sets Settings.Global.ADB_ENABLED to 1)
            dpm.setGlobalSetting(adminComponent, Settings.Global.ADB_ENABLED, "1")
            Log.d(TAG, "USB debugging enabled successfully.")
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException: Failed to enable USB debugging. Not Device Owner?", e)
            // Error handling: Could show a toast or dialog, but for simplicity, log and proceed to status
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error enabling USB debugging", e)
        }

        // Launch status activity to show results
        val statusIntent = Intent(context, MainActivity::class.java)
        statusIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(statusIntent)

    }

    /**
     * Helper to get the ComponentName for this receiver.
     */
    fun getComponentName(context: Context): ComponentName {
        return ComponentName(context, AdminReceiver::class.java)
    }
}