# Offline City

A small city-builder for Android that works **100% offline** — no internet permission, no accounts, no ads.
The city is saved on the device and keeps earning a little while the app is closed.

## How to play

1. Pick a tool at the bottom, then tap the map to build.
2. **Roads** connect everything. Houses, farms and factories only work when a road touches them (a red `!` means "no road").
3. **Houses** hold 4 people each. **Farms** feed the population. **Factories** earn coins but hurt happiness. **Parks** raise happiness.
4. Grow your population to hit the next goal. Starving or unhappy cities shrink.

## Build the APK with GitHub (no Android Studio needed)

1. Create a new empty repository on GitHub.
2. Push this project:
   ```bash
   git init -b main
   git add .
   git commit -m "Offline City"
   git remote add origin https://github.com/<you>/<repo>.git
   git push -u origin main
   ```
3. Open the repo's **Actions** tab → **Build Android APK**. When it finishes, download `OfflineCity-debug-apk` from the run's Artifacts, unzip it, and copy `app-debug.apk` to your phone.
4. On the phone, allow "Install unknown apps" for your file manager/browser and open the APK.

Tip: push a tag like `v1.0` (`git tag v1.0 && git push --tags`) and the workflow also attaches the APK to a GitHub Release.

## Build locally

Open the folder in Android Studio and press Run, or with Gradle 8.7+ and JDK 17: `gradle assembleDebug`.

## Project layout

- `app/src/main/java/com/example/offlinecity/Game.kt` — game rules and local save
- `app/src/main/java/com/example/offlinecity/GameView.kt` — canvas drawing and touch input
- `.github/workflows/build.yml` — cloud APK build
