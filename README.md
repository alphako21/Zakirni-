Zakirni

Zakirni is an Android-first personal reminder and daily-planning app built with Kotlin and Jetpack Compose.

What works today

- Create, check off, and delete reminders with a selected date and time.
- Save reminders on-device and restore scheduled alarms after a device restart.
- Use Android speech recognition for voice entry.
- Receive scheduled notifications.
- Localized interface strings and Android per-app language selection.

Build

Install JDK 17 and Android SDK Command-line Tools.

Run:

./gradlew :app:assembleDebug

The APK is written to "app/build/outputs/apk/debug/app-debug.apk".

Continuous integration

GitHub Actions runs Gradle checks and assembles the debug APK.

Multilingual assistant integration

The app currently uses Android system speech recognition and a structured reminder form. A secure backend is required for future OpenAI integration. API secrets should not be embedded in the Android app.