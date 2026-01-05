package com.main.enableusbdebugging

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log


class AdminReceiver : DeviceAdminReceiver() {

    val TAG: String = "AdminReceiver"

    override fun onEnabled(context: Context, intent: Intent) {
        Log.d(TAG, "Device admin enabled. Checking device owner state and attempting to enable ADB if possible.")
        try {
            val adminComponent = getComponentName(context)
            val success = DeviceOwnerHelper.enableAdbIfPossible(context, adminComponent)
            Log.d(TAG, "enableAdbIfPossible result: $success")
        } catch (e: Exception) {
            Log.e(TAG, "Error while attempting to enable ADB in onEnabled", e)
        }
    }

    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {

        Log.d(TAG, "Provisioning complete. Attempting to enable USB debugging.")

        try {
            val adminComponent = getComponentName(context)
            val success = DeviceOwnerHelper.enableAdbIfPossible(context, adminComponent)
            Log.d(TAG, "enableAdbIfPossible result: $success")
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error enabling USB debugging", e)
        }

        // Launch status activity to show results
        val statusIntent = Intent(context, MainActivity::class.java)
        statusIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(statusIntent)

    }

    fun getComponentName(context: Context): ComponentName {
        return ComponentName(context, AdminReceiver::class.java)
    }
}