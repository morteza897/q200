# NIGHT HIDE

Android-first private file vault disguised as a functional compass.

## MVP
- Real compass using Android rotation-vector sensor.
- Secret entry gesture: swipe left-to-right while pointing near north.
- First-run password setup with PBKDF2-HMAC-SHA256 verifier.
- AES-GCM encrypted private file storage using Android Keystore.
- Import and restore arbitrary files through Android's system document picker.
- Failed-attempt timestamps and counters persisted across app restarts/reboots.
- Lock after three failed password attempts; unlock with device biometric or device credential.

## Privacy and platform limits
Android does not permit silent background camera capture without user-visible camera access/permission. This MVP records failed attempts and timestamps instead; it does not request camera permission or capture images.
BiometricPrompt uses the device's supported strong biometric or device credential. Face authentication is available only when Android reports it as eligible.
Devices without a suitable orientation sensor cannot use directional entry.
Files are copied into encrypted app-private storage. Verify the imported copy before deleting any original file.

## Build
Requires JDK 17 and Gradle 8.9: `gradle assembleDebug`
