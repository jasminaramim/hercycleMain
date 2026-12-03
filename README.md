# herCycle

HerCycle is an offline-first Android menstrual cycle & wellness tracker built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, and optional Firebase cloud sync.

## Features
- Dynamic cycle & period prediction with phase insights (Menstrual, Follicular, Ovulation, Luteal)
- 2-day Safety Prep Alarm & 1-day Upcoming Period Alarm with discreet privacy options
- Full English (`en`) & Bangla (`bn`) localization with live language switching and Hind Siliguri typography
- Pink Light Mode & high-contrast Dark Mode with instant home screen toggle
- Interactive Calendar, Daily Symptom & Mood Journal, Analytics Trends, and Curated Wellness Tips

## Run Locally (Android Studio / PC)
1. Open the project folder in **Android Studio**.
2. Wait for Gradle sync to finish (JDK 11+ / Android SDK 36).
3. Connect an Android device (USB Debugging enabled) or start an Android Emulator, then click **Run** (`app`).
4. Optional CLI commands from the project root:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ./gradlew assembleDebug
   ```

## Publish to GitHub
If pushing from your local machine after exporting the project:
```bash
git init
git add .
git commit -m "first commit"
git branch -M main
git remote add origin https://github.com/jasminaramim/herCycle.git
git push -u origin main
```
