# Bravia IR Remote

An offline Android app that turns a phone with a **built-in infrared (IR) blaster** into a remote for a Sony BRAVIA TV.
It needs no Wi-Fi, Bluetooth, internet, pairing, accessories or app on the TV. The phone's IR LED talks straight to the TV's IR sensor using Sony's SIRC protocol.

* Kotlin · Jetpack Compose · Material 3 · MVVM · `ConsumerIrManager`
* minSdk 21 (Android 5.0) · targetSdk 35

## Status: what has and hasn't been verified

| Area | Status |
|---|---|
| Sony code table (39 codes) | Copied verbatim from a published source and cross-checked by `tools/verify_sirc_table.py`: every code decodes to valid SIRC and matches independent references. |
| SIRC encoder (timings, 45 ms frames, repeats) | Covered by JVM unit tests (`SonyIRProtocolTest`). |
| Compiling the project / building the APK | **Not done yet.** Android's build servers were blocked where this was written. The GitHub Actions workflow included here compiles it, runs the tests and produces the APK. |
| Real TV test | **Not done.** No IR phone or Sony TV was available. Use the in-app guided test (see `docs/TESTING.md`). |

## Get the APK without a computer (GitHub, free)

1. Create a free account at github.com and a **new repository**. It can be private.
2. Upload the contents of this folder: **Add file → Upload files**, then drag in every file and folder, including `.github`.
3. Open the **Actions** tab. The *Build APK* workflow starts on its own; if it doesn't, choose it and press **Run workflow**. It takes about 5 minutes.
4. When the run turns green, open **Releases** on the repository's main page and download `BraviaIRRemote.apk` on your phone.
5. If the run turns red, open it and copy the error text so it can be fixed.

## Build with Android Studio

1. Open this folder in Android Studio (Ladybug or newer) and let Gradle sync. It downloads the Android SDK pieces it needs.
2. Plug in the phone with USB debugging on, then press **Run**. Or use **Build → Build APK(s)**; the APK lands in `app/build/outputs/apk/debug/`.

## Install on the phone

1. Open the downloaded `BraviaIRRemote.apk`.
2. Android asks for permission to install unknown apps for the browser or file manager you used. Allow it for that app only.
3. Play Protect may warn that the developer is unknown. That's expected for an app you built yourself; choose **Install anyway**.
4. Open **Bravia IR Remote**. If the phone has no IR blaster, the app says so and doesn't show the remote.
5. Run **IR test mode** (wrench icon) once to confirm which profile your TV responds to.

## Project layout

```
app/src/main/java/app/sonyir/remote/
  MainActivity.kt                 screen switching + "no IR" screen
  ir/SonyIRProtocol.kt            SIRC encoder (pure Kotlin, unit-tested)
  ir/SonyCommandRepository.kt     verified BRAVIA codes + transmission profiles
  ir/InfraredManager.kt           the only class that calls ConsumerIrManager.transmit()
  ir/DeviceCompatibilityChecker.kt  emitter + carrier-frequency detection
  data/RemoteSettingsRepository.kt  profile, haptics, repeat, favorites, layout
  ui/RemoteViewModel.kt           state, long-press repeat, diagnostics log
  ui/RemoteScreen.kt              the remote (portrait + landscape)
  ui/SettingsScreen.kt            profiles, layout, favorites, hardware, log
  ui/TestModeScreen.kt            guided test + per-button test
docs/                             command docs, testing, compatibility
tools/verify_sirc_table.py        code-table cross-check
```

More: [Sony IR commands](docs/SONY_IR_COMMANDS.md) · [Testing](docs/TESTING.md) · [Hardware compatibility](docs/HARDWARE_COMPATIBILITY.md)
