# NIGHT MATH Android app

## App variants
The shared Android application module creates six independent APK variants:
- NIGHT MATH 7 (`grade7`)
- NIGHT MATH 8 (`grade8`)
- NIGHT MATH 9 (`grade9`)
- NIGHT MATH 10 (`grade10`)
- NIGHT MATH 11 (`grade11`)
- NIGHT MATH 12 (`grade12`)

Each variant uses the same `:calculator-engine` library. Grade-specific lesson and formula assets will be packaged locally in each flavor as reviewed content is completed.

## Offline by design
- The manifest intentionally does not request `android.permission.INTERNET`.
- Calculation, angle-mode preference and calculation history run locally.
- Preferences/history use Android local app storage only.
- No account, server, remote API, analytics, ads SDK or runtime content download is included.

## Build
From the `night-math` directory:
```sh
gradle :calculator-engine:test
gradle :app:assemble
```
The second command builds all six debug APK variants. APKs are generated under `app/build/outputs/apk/`.

## Current UI status
The current activity is a functional starter calculator screen with keyboard input, on-screen keys, RAD/DEG selection, exact fraction mode and locally stored history. It is not the final visual design. The supplied full-screen background image and floating-button design will be applied when the artwork is provided.
