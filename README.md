# VetroOS v4 — Debugged iOS 27 & iOS 28 Liquid Glass Edition

## What's New & Fixed in v4

- **Real Continuous iOS Squircle Shape (`ContinuousSquircleShape`):** Mathematical superellipse corners matching Apple's smooth icon curvature instead of plain rounded rectangles.
- **Built-in iOS Icon Pack (`VetroIconPack`):** Automatically re-skins 20+ popular Android apps (WhatsApp, Instagram, Telegram, Discord, YouTube, TikTok, Chrome, Play Store, Camera, Photos, Spotify, Phone, Messages, Files/ZArchiver, Maps, Termux, GitHub, Magisk, Clock, Calculator, Settings, Notes) into cohesive iOS gradient squircles — with live **Classic**, **Clear Glass**, and **Tinted Glass** styles.
- **Real Gliding Liquid Glass Droplet Physics:** Fixed the mid-glide stretch animation in `LiquidGlassTabBar` so the glass lens stretches horizontally (`1.24x`) and squishes vertically (`0.88x`) while gliding between tabs, then spring-settles with overshoot.
- **Real iOS Press-Bounce & Screen Transitions:** Every app icon and Control Center tile squishes smoothly on press (`bounceClick`), and switching tabs or opening apps uses animated spring slide + scale + fade transitions instead of hard cuts.
- **Debugged Icon Imports:** Fixed `ArrowBackIos` compatibility across Material Icons Extended versions by switching to `Icons.AutoMirrored.Rounded.ArrowBack`.
- **Full Prior Features Kept:** iOS 27 Liquid Glass slider, Extra-Large Home Widget, iOS 28 Multitask window deck & Notification Center, Dynamic Island Live Activities, Control Center real Brightness/Volume/Torch/Settings panels, Lock Screen + StandBy, and `aosp-rom-blueprint/`.
