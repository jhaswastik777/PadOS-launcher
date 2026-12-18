# PadOS Launcher — Stage 2 (Android)

A native Android launcher project inspired by the iPadOS home-screen experience. It supports portrait and landscape layouts, English labels, installed-app discovery and launching, app search, and a translucent dock.

## Stage 2 additions

- Press and hold a home-screen area for about 2.2 seconds to enter Home Screen edit mode.
- App icons and dock icons gently wiggle while editing.
- A **+** button opens the Add to Home Screen menu.
- **Customize** offers Default, Clear, Dark, and Tinted appearances.
- Icon size can be set to Small, Default, or Large.
- Appearance and icon-size selections are saved on the device.
- Includes a starter Add Widget menu; actual persistent/resizable Android widgets are not implemented yet.

## Build an APK

1. Install Android Studio on a computer and open this `PadOSLauncher` folder.
2. Allow Gradle sync and install Android SDK Platform 35 if prompted.
3. Choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Android Studio creates the debug APK at `app/build/outputs/apk/debug/app-debug.apk`.
5. Transfer the APK to the Android device, install it, then choose **PadOS Launcher** as the Home app when prompted. You can also select it in Android Settings → Apps → Default apps → Home app.

## Important limitations

- This is an independent Android launcher inspired by iPadOS; it is not Apple's iPadOS and cannot reproduce Apple's private system features.
- The Clear appearance is a translucent-color treatment, not true system-wide Liquid Glass blur.
- The widget menu is currently a placeholder. Native Android widget hosting, drag-and-drop icon placement, editable dock pinning, folders, wallpaper picker, and a full Control Center are future work.
- The project targets API 35 and supports Android 6.0+ (API 23).
