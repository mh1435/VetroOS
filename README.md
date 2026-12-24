# VetroOS 19.0.1 — repaired source bundle

VetroOS is a native Android launcher built with Kotlin and Jetpack Compose. This revision focuses on real system state, dependable launcher interactions, Dynamic Island lifecycle handling, and Yume AI connectivity.

## Main repairs

- Yume is available as a first-class launcher app and a permanent dock shortcut.
- Yume chat now calls the included `jarvis-web` `/api/chat` service using the same Groq / Hugging Face model IDs used by that project. Provider selection, actionable API errors, local conversation history, and a Yume system prompt are included.
- Control Center reads Wi-Fi, Bluetooth, cellular transport, airplane mode, and Do Not Disturb state rather than starting with fabricated `On` values.
- Flashlight uses Android `CameraManager` and requests camera permission when needed. Rotation lock applies to the launcher activity. Focus uses Android Do Not Disturb access when granted.
- Brightness and media volume sliders apply to the launcher window and Android media stream.
- Wi-Fi, Bluetooth, airplane mode, hotspot, VPN, and Battery Saver remain subject to Android's protected-setting rules. VetroOS uses the compact system panels or the required permission page instead of pretending an app-only toggle changed the device.
- Settings now uses in-app panels for display, sound, accessibility appearance, and informational system sections. Protected permissions explain the required Android grant.
- Dynamic Island prioritizes active timers and media sessions over passive notifications, and removes notification banners when the underlying Android notification is dismissed.
- Removed misleading static home-screen weather and refresh-rate claims.

## Build

Open the `VetroOS` directory in Android Studio with JDK 17 and Android Gradle Plugin 8.7.3 / Gradle 8.10.2. Build `app:assembleRelease`. The included GitHub Actions workflow also builds a release APK on `workflow_dispatch` or pushes to `main`.

The uploaded APK was treated as a reference artifact; this environment did not contain Gradle, Android SDK build tools, or network access to download them, so a newly compiled APK could not be verified here.

## Yume AI setup

See `YUME_SETUP.md` in the bundle root.
