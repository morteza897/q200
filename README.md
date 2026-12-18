# NIGHT BROWSER

## Current development: v0.5.0
- Added browser settings to toggle JavaScript and automatic image loading.
- Added a clear-browsing-data action for WebView cache, cookies, form data, history, and site storage while keeping bookmarks.
- Disabled geolocation and local-file cross-origin access; enabled Android Safe Browsing where supported.


A standalone, private-first Android browser app. No account, email, or sign-in is required.

## Features in v0.5 (includes v0.4 features)
- Android 7.0+ (API 24), Kotlin and Jetpack Compose
- Opens web pages inside its own app using Android System WebView
- Address bar: direct URLs and DuckDuckGo web search
- Independent WebView session per open tab, with tab switching and closing
- Back, forward, reload, page loading progress
- Local bookmarks with remove support
- Downloads through Android DownloadManager into the app-specific Downloads folder
- Private-first configuration: no browsing-history recording, cookies disabled, DOM/database storage disabled, form saving disabled, disk cache disabled
- Small local tracker-host denylist
- Dark interface

## Privacy limits
Private mode reduces data retained by this app; it does not make browsing invisible. Websites, the search provider, internet providers and network administrators may still see connection metadata and the IP address. This app does not include a VPN, proxy, or independent search index.

The rendering engine and its security updates come from Android System WebView on the device. A separate browser engine would be a much larger project. Some websites may not work correctly because cookies and site storage are disabled.

## Build
GitHub Actions runs `gradle assembleDebug` and publishes the debug APK as an Actions artifact when the build succeeds. Minimum Android version: 7.0.


## Work in progress (no APK build)
- Added a user-driven Android file picker for website upload fields.
- Website camera, microphone, and other WebView permission requests are denied by default.
- SSL certificate errors are explicitly cancelled; non-HTTP schemes are not loaded inside WebView, with safe handoff for mail and phone links.
- Web pop-up windows are blocked, and WebViews are destroyed with the browser UI to clear in-memory sessions.
- Download names use Android MIME/URL filename detection.
- GitHub Actions APK builds are manual-only (`workflow_dispatch`) while browser development continues; no APK is produced by normal pushes.


## نسخه 0.6.0
- انتخاب موتور جست‌وجو بین DuckDuckGo، Google و Bing (DuckDuckGo پیش‌فرض).
- حالت نمایش دسکتاپ و مدیریت دانلودهای سیستم.
- نمایش خطای بارگذاری صفحه و تلاش دوباره، اشتراک‌گذاری لینک و اجرای جست‌وجو با کلید Go صفحه‌کلید.
- مدیریت بهتر چرخه عمر WebView هنگام بستن تب‌ها و خروج از صفحه.
- فهرست مسدودسازی تبلیغات/ردیاب‌ها گسترش یافته؛ همچنان محدود و غیرجامع است.
- تاریخچه مرور در حافظه دائمی ذخیره نمی‌شود.
