# NIGHT BROWSER

A private-first Android browser built with Kotlin, Jetpack Compose and the Android System WebView. No account or sign-in is required.

## Current version: 0.6.1

The home screen opens as a single full-screen search field; after navigation, the web page takes the available screen.

- Android 7.0+ (API 24); rendering and engine security updates are supplied by Android System WebView on the device.
- Address bar supports direct HTTP/HTTPS URLs and web searches.
- Search engine selection: DuckDuckGo (default), Google or Bing.
- Multiple tabs, independent WebView instances, tab switching and closing.
- Back, forward, reload, loading progress and main-page error/retry feedback.
- Local bookmarks with remove support.
- Desktop-site mode, link sharing and system download manager integration.
- Website file-upload picker; WebView camera, microphone and other protected permissions are denied by default.
- JavaScript, automatic image loading, search engine and desktop mode preferences are saved locally.
- SSL certificate errors are cancelled; non-HTTP schemes are not opened inside WebView, with safe handoff for mail and phone links.
- Pop-up windows are blocked; mixed content, local file access, geolocation and third-party cookies are disabled.
- Small local tracker-host denylist; dark interface.

## Privacy and limitations

The app does not intentionally save a browsing history. Cookies, DOM/database storage, form saving and WebView disk cache are disabled by default. Bookmarks and browser preferences are stored locally on the device.

Private mode reduces data retained by this app; it does not make browsing anonymous. Websites, search providers, internet providers and network administrators may still see connection metadata and the device IP address. NIGHT BROWSER does not include a VPN, proxy or independent search index. The tracker denylist is limited and is not a complete ad/tracker blocker.

Android System WebView is the rendering engine. Its version and security updates depend on the Android device. Some websites may not work correctly when cookies or site storage are disabled. Desktop mode changes the user agent and viewport but cannot guarantee that every site offers a desktop layout.

## Development and checks

Normal pushes and pull requests run the source-only check:

`gradle compileDebugKotlin`

This checks Kotlin compilation and does not create an APK. The separate APK workflow is manual-only (`workflow_dispatch`) and must not be run unless an APK build is explicitly requested.

## Device testing still required

The GitHub Actions source check is not a substitute for installing and testing on physical devices. Before release, test on current Android System WebView versions and representative devices, including Huawei devices, for navigation, tabs, uploads, downloads, file permissions, keyboard behavior, rotation, memory pressure and site compatibility.
