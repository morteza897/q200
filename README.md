# NIGHT BROWSER

A small, private-first Android browser app. No account, email, or sign-in is required.

## Current implementation
- Android 7.0+ (API 24), Kotlin and Jetpack Compose
- Uses Android System WebView for rendering pages; it does not launch another browser app
- Address bar with direct URL opening and web search
- Back, forward, reload, simple tabs, bookmarks and downloads
- Private-first settings: no browsing-history recording, cookies disabled, DOM/database storage disabled, form saving disabled, disk cache disabled
- Basic third-party tracker denylist
- Dark interface

## Privacy limits
Private mode reduces data retained by this app; it does not make browsing invisible. Websites, search providers, internet providers and network administrators may still see connection metadata and IP address. This app does not include a VPN, proxy, or independent search index. Use a trusted VPN separately if you need network-level IP masking.

The rendering engine and its security updates come from Android System WebView on the device. A separate browser engine would be a much larger project.

## Build
GitHub Actions runs `gradle assembleDebug` and publishes the debug APK as an Actions artifact when the build succeeds. Minimum Android version: 7.0.

Build fixes are being validated in CI.
