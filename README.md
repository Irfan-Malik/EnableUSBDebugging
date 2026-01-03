EnableUSBDebugging

What this project does

This app is a Device Owner (DPC) helper that is meant to be installed/set as Device Owner during Android Enterprise QR-code (managed device) provisioning. When successfully provisioned as Device Owner it will automatically enable USB debugging (ADB) using DevicePolicyManager.setGlobalSetting.

Files changed/added

- app/src/main/java/com/main/enableusbdebugging/ProvisioningActivity.kt  (new)
  - Handles the PROVISION_MANAGED_DEVICE intent from the Setup Wizard
  - Validates APK checksum provided in the provisioning extras
  - Attempts to enable ADB if already Device Owner
  - Aborts provisioning if checksum validation fails

- app/src/main/java/com/main/enableusbdebugging/AdminReceiver.kt  (modified)
  - onProfileProvisioningComplete now enables ADB and launches MainActivity

- app/src/main/java/com/main/enableusbdebugging/MainActivity.kt  (modified)
  - Shows status: Device Owner? and USB Debugging?

- app/src/main/AndroidManifest.xml  (modified)
  - Registers ProvisioningActivity for android.app.action.PROVISION_MANAGED_DEVICE

How the QR payload should look

The QR content is a small JSON object which must follow Android Enterprise rules. Typical keys used by the Setup Wizard (system) are:

- android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_NAME  : package name of the DPC (e.g. com.main.enableusbdebugging)
- android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME : component name (package/class) for the Device Admin receiver (optional)
- android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_CHECKSUM : SHA-256 checksum of the APK (hex or base64). May be prefixed with "sha256:".
- android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION : https URL where the device can download the APK (optional if the app is preinstalled)

Example minimal QR JSON (this project as DPC):

{
  "android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_NAME": "com.main.enableusbdebugging",
  "android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME": "com.main.enableusbdebugging/.AdminReceiver",
  "android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_CHECKSUM": "sha256:REPLACE_WITH_SHA256_HEX_OR_BASE64"
}

Notes on the checksum

- The app verifies the installed APK's SHA-256 checksum when a checksum is provided in the provisioning extras.
- The checksum may be given as 64-character hex or as base64 of the 32-byte digest. The code accepts both, and also accepts an optional "sha256:" prefix.

How to compute the checksum (Windows PowerShell)

1. Build your APK (e.g. assembleRelease or assembleDebug) and locate the APK file (app/build/outputs/apk/.../app-release.apk).

2. Open PowerShell and run:

$hash = Get-FileHash -Algorithm SHA256 .\\path\\to\\app-release.apk
$hash.Hash

This prints the 64-character hexadecimal SHA-256 digest which you can paste into the QR JSON (optionally prefixed with "sha256:").

If you prefer base64 of the 32-byte digest (also accepted), you can run:

$hex = (Get-FileHash -Algorithm SHA256 .\\path\\to\\app-release.apk).Hash
$bytes = for ($i=0; $i -lt $hex.Length; $i+=2) { [Convert]::ToByte($hex.Substring($i,2),16) }
[Convert]::ToBase64String($bytes)

Use the output as the checksum value in the QR (or prefix with "sha256:").

Generating the QR image (Python example)

You can generate a QR PNG using Python and the 'qrcode' library. Example script:

#!/usr/bin/env python3
# generate_qr.py
import qrcode
import json

payload = {
  "android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_NAME": "com.main.enableusbdebugging",
  "android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME": "com.main.enableusbdebugging/.AdminReceiver",
  "android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_CHECKSUM": "sha256:REPLACE_WITH_SHA256_HEX"
}

img = qrcode.make(json.dumps(payload))
img.save("provision_qr.png")

Then show the PNG on another device or print it for scanning during device setup.

Provisioning / testing steps (summary)

1. Factory-reset the target device (QR provisioning requires first-run/setup wizard flow).
2. On the welcome/setup screen, choose to set up the device and when offered, use the QR code scanner.
3. Point the camera at the generated QR code (provision_qr.png). The system will parse the JSON and begin managed provisioning.
4. If the APK download location is provided, the device will fetch the APK and verify checksum. If checksum fails provisioning will abort.
5. If the app becomes Device Owner, the system will call Device Admin provisioning APIs. The AdminReceiver and ProvisioningActivity handle final steps and attempt to enable USB debugging.
6. After provisioning completes the app's MainActivity will show:
   - Device Owner: Yes / No
   - USB Debugging: Enabled / Disabled

Important error handling implemented

- Invalid QR JSON: system setup will typically show an error; if ProvisioningActivity is launched but checksum is invalid the activity kills the process to abort provisioning.
- Checksum mismatch: provisioning aborts; the app logs an error and kills the process so the Setup Wizard stops provisioning.
- Device Owner not set: MainActivity will display an error and logs will show why enabling ADB failed.
- Policy not applied: logs include stack traces and clear messages.

Limitations and notes

- This only works in Device Owner (managed device) mode; normal apps cannot programmatically enable USB debugging.
- The device must support QR / managed provisioning and be in the OOBE/setup flow (factory reset required).
- Some OEMs may change provisioning behavior; test on your target devices.
- Enabling USB debugging via DevicePolicyManager requires privileged Device Owner privileges and may be restricted on some OEM implementations.
- Do not use this approach on devices you don't control; enabling ADB grants powerful access.

What I ran and why (brief)

- I inspected and updated source files to add a provisioning activity, checksum validation, and ADB enabling logic.
- I fixed minor lint/compile warnings reported by the project's error checker.

Next steps / optional improvements

- Add unit tests for checksum parsing and validation (local tests).
- Add a small server example to host the APK (if you prefer installing from a download URL).
- Integrate a QR generator into the repo (optional) and embed the computed checksum automatically.

If you'd like, I can:

- Add the Python QR generator script to the repo and a small PowerShell helper to compute base64 checksum automatically on Windows.
- Help generate a QR PNG for your built APK if you provide the APK path or paste the checksum string.


