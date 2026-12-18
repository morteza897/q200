<h1 align="center">NIGHT BROWSER</h1>
<p align="center">A fast, lightweight Android browser with a Future-inspired interface.</p>

## Project

NIGHT BROWSER is an Android-first browser project built with Kotlin, Jetpack Compose and AndroidX WebKit. The first release uses Android System WebView as its rendering engine; it does not claim to implement a new HTML/CSS/JavaScript engine.

## Initial architecture

- `app`: Android application and browser UI
- `BrowserScreen`: address/search bar and web content
- `BrowserViewModel`: navigation state
- `BrowserSettings`: preferences (planned)
- `TabManager`, downloads, bookmarks, history and privacy center: planned modules

## Build

Open this repository in Android Studio, allow Gradle sync, then run the `app` configuration on an Android 8.0+ device (API 26+).

## Design

Future: dark surfaces, subtle glass-like panels, restrained blue/violet accents, clean typography and responsive layouts.

## Status

Foundation scaffold. Features will be implemented and tested incrementally.