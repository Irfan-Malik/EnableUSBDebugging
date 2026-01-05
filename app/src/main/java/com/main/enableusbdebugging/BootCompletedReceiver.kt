package com.main.enableusbdebugging

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log

class BootCompletedReceiver : BroadcastReceiver() {

    private val TAG = "BootCompletedReceiver"

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d(TAG, "Received boot action: $action")

        try {
            val adminComponent = ComponentName(context, AdminReceiver::class.java)
            val success = DeviceOwnerHelper.enableAdbIfPossible(context, adminComponent)
            Log.d(TAG, "enableAdbIfPossible result: $success")
        } catch (e: Exception) {
            Log.e(TAG, "Error while attempting to enable ADB on boot", e)
        }
    }
}
