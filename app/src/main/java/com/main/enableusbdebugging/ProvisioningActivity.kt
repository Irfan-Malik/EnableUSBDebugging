package com.main.enableusbdebugging

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.util.Base64
import android.util.Log
import android.widget.TextView
import androidx.activity.ComponentActivity
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

/**
 * Activity invoked by the system during QR-code provisioning.
 * It validates the APK checksum (if provided in the provisioning extras) and
 * attempts to enable USB debugging once Device Owner is confirmed.
 *
 * Notes:
 * - The system starts this activity with action "android.app.action.PROVISION_MANAGED_DEVICE".
 * - The provisioning extras may include the checksum under
 *   "android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_CHECKSUM".
 */
class ProvisioningActivity : ComponentActivity() {

    private val TAG = "ProvisioningActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val tv = TextView(this)
        tv.setPadding(16, 16, 16, 16)
        setContentView(tv)

        Log.d(TAG, "ProvisioningActivity started with intent: ${intent?.action}")

        val extras = intent?.extras
        val packageNameFromExtras = extras?.getString("android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_NAME")
        val componentNameFromExtras = extras?.getString("android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME")
        val checksumExtra = extras?.getString("android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_CHECKSUM")
        val downloadUrl = extras?.getString("android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION")

        val targetPackage = packageNameFromExtras ?: packageName

        val sb = StringBuilder()
        sb.append("Provisioning started\n")
        sb.append("Target package: $targetPackage\n")
        sb.append("Component: ${componentNameFromExtras ?: "(none)"}\n")
        sb.append("Download URL: ${downloadUrl ?: "(none)"}\n")

        // If checksum is provided, validate installed APK checksum
        if (!checksumExtra.isNullOrEmpty()) {
            sb.append("Checksum provided: $checksumExtra\n")
            try {
                val ok = validateInstalledApkChecksum(targetPackage, checksumExtra)
                if (!ok) {
                    val msg = "Checksum mismatch - aborting provisioning"
                    Log.e(TAG, msg)
                    sb.append(msg)
                    tv.text = sb.toString()

                    // Kill the process to make provisioning fail early.
                    // The Setup Wizard should see the provisioning activity crash and abort provisioning.
                    Process.killProcess(Process.myPid())
                    return
                } else {
                    sb.append("Checksum matched\n")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error validating checksum", e)
                sb.append("Error validating checksum: ${e.message}\n")
                tv.text = sb.toString()

                // Abort provisioning by killing process
                Process.killProcess(Process.myPid())
                return
            }
        } else {
            sb.append("No checksum provided in provisioning extras\n")
        }

        tv.text = sb.toString()

        // Try to enable USB debugging if we're already device owner (in some flows system sets owner before calling)
        try {
            val dpm = getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val adminComponent = ComponentName(this, AdminReceiver::class.java)
            if (dpm.isDeviceOwnerApp(packageName)) {
                Log.d(TAG, "App is already device owner — enabling ADB now.")
                dpm.setGlobalSetting(adminComponent, Settings.Global.ADB_ENABLED, "1")
            } else {
                Log.d(TAG, "Not device owner yet. Enabling ADB will be attempted later by AdminReceiver.")
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException while enabling ADB (likely not device owner yet)", e)
        } catch (_: Exception) {
            Log.e(TAG, "Unexpected error while trying to enable ADB")
        }

        // Done; show provisioning status and exit (system continues provisioning flow)
        // We keep the activity short-lived; Setup Wizard will continue.
    }

    /**
     * Validates the installed APK's SHA-256 checksum against the value from provisioning extras.
     * Supports both hex (64 chars) and base64 checksum formats. The provisioning checksum may be
     * prefixed with "sha256:".
     */
    private fun validateInstalledApkChecksum(pkg: String, checksumExtra: String): Boolean {
        val provided = checksumExtra.removePrefix("sha256:")
        val pm = packageManager
        val ai = pm.getApplicationInfo(pkg, 0)
        val apkFile = File(ai.sourceDir)
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(apkFile).use { fis ->
            val buffer = ByteArray(16 * 1024)
            var read: Int
            while (fis.read(buffer).also { read = it } > 0) {
                digest.update(buffer, 0, read)
            }
        }
        val actual = digest.digest()

        // Try base64 decode
        try {
            val decoded = Base64.decode(provided, Base64.DEFAULT)
            if (decoded.contentEquals(actual)) return true
        } catch (_: IllegalArgumentException) {
            // Not base64
        }

        // Try hex
        if (provided.length == 64) {
            val hexBytes = hexStringToByteArray(provided)
            if (hexBytes != null && hexBytes.contentEquals(actual)) return true
        }

        // No match
        Log.d(TAG, "Actual SHA-256: ${bytesToHex(actual)}")
        return false
    }

    private fun hexStringToByteArray(s: String): ByteArray? {
        return try {
            val len = s.length
            val data = ByteArray(len / 2)
            var i = 0
            while (i < len) {
                data[i / 2] = ((Character.digit(s[i], 16) shl 4) + Character.digit(s[i + 1], 16)).toByte()
                i += 2
            }
            data
        } catch (_: Exception) {
            null
        }
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val sb = StringBuilder()
        for (b in bytes) sb.append(String.format("%02x", b))
        return sb.toString()
    }
}
