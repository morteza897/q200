# NIGHT BROWSER

A privacy-conscious, lightweight Android browser foundation.

## Compatibility
- Android 7.0 (API 24) and newer
- Designed to run on Huawei/Honor devices as well as other Android phones
- Kotlin + Jetpack Compose + Android System WebView

## Current features
- Address bar with URL detection and unrestricted text search (no in-app keyword blacklist)
- Back, forward, reload and home navigation
- Multi-tab session model
- Bookmarks and browsing history stored locally
- Download handling through Android DownloadManager
- Private mode with non-persistent WebView state, third-party-cookie blocking and cache/history cleanup
- Basic request-level tracker blocking
- Dark Future-inspired interface

## Important privacy limits
This app does not claim to hide the device's public IP address, defeat network-level blocking, or make users anonymous. Websites and network operators may still identify connections through IP address, browser behavior, account login, DNS, TLS and other signals. For network routing, use a trusted VPN or proxy configured on Android; this project does not bundle a VPN service.

The first release uses Android System WebView/Chromium supplied by the device. It is not a new independent browser engine. WebView version and security updates depend on the Android device/vendor.

## Build
Open the repository in Android Studio (JDK 17), sync Gradle, then run the `app` configuration. Minimum SDK is 24. The GitHub Actions workflow builds the debug APK.

## Project status
Early functional foundation. Test on real Huawei devices and multiple Android System WebView versions before public release.