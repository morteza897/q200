# NIGHT HIDE

NIGHT HIDE is an Android private-file vault presented as a working compass.

## Included

- Dark black/purple compass interface using the rotation-vector sensor, with an orientation-sensor fallback.
- Hidden entry gesture: point the compass near north, then swipe from left to right.
- First-run password creation (minimum four characters) with a salted PBKDF2-HMAC-SHA256 password verifier.
- AES-256-GCM file encryption using a key held by Android Keystore.
- Import files through Android's system document picker; encrypted copies are stored in the app-private directory.
- Restore or permanently delete encrypted vault copies.
- Persistent failed-password counter and timestamped attempt history (last 100 attempts).
- Lock after three consecutive failed attempts; reset the counter after successful password or system biometric/device-credential authentication.
- BiometricPrompt delegates fingerprint/face eligibility to Android. Face unlock is available only if the device and Android report an eligible strong biometric.

## Important privacy and platform notes

- Optional failed-attempt photos: the user explicitly enables the feature and grants Android camera permission. A visible front-camera preview is shown on the PIN screen; a photo is captured only after an incorrect PIN while the app is in the foreground. Captures are encrypted into the vault and can be reviewed or deleted there. The feature can be disabled at any time.
- Importing a file creates an encrypted copy. The original remains where it was; verify the vault copy before manually deleting the original.
- File names, MIME types and timestamps are stored as app-private metadata. File contents are encrypted.
- The system picker and biometric prompt are provided by Android; supported authentication methods vary by device.
- A device without a supported orientation sensor cannot reliably perform the compass gesture.

## Build

Requires JDK 17 and Gradle 8.9 or newer compatible with Android Gradle Plugin 8.7.3.

```bash
gradle assembleDebug
```
