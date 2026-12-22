# VetroOS v2 — Full iOS Experience Launcher for Android & Virtual Master

**VetroOS v2** turns your Android phone or **Virtual Master** VM into a working iOS-style phone:

- **Real installed apps** loaded from Android `PackageManager` inside iOS squircles
- **Real swipe gestures:** pull down **top-right** for Control Center, pull down **middle** for Spotlight Search, swipe **right** for App Library
- **Real hardware Control Center:**
  - Drag the **Brightness slider** -> actually adjusts screen brightness immediately
  - Drag the **Volume slider** -> actually adjusts real media volume (`AudioManager`)
  - Tap **Flashlight** -> toggles real torch (`CameraManager`) with safe emulator fallback
  - Tap **Wi-Fi / Bluetooth / Cellular / Airplane** -> toggles state & opens real Android system settings panels
- **Dynamic Island + Live Activities:** live morphing pill for Music, Timer countdown, Charging %, and **real notifications**
- **Lock Screen + StandBy Night Clock:** bold iOS clock, weather/battery widgets, and red-on-black StandBy mode
- **Built-in iOS apps:** working **Calculator**, **Timer** (synced with Dynamic Island), **Notes**, and **Settings** (wallpapers, default Home app button, Notification Access button)

## Build APK from your phone (zero PC needed)

Upload to a public GitHub repo and run **Actions -> Build VetroOS APK -> Run workflow**. Download `app-debug.apk`, import into Virtual Master under **Apps**, and set **VetroOS** as your default **Home app**.
