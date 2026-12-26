# Zakirni

Zakirni is an Android-first personal reminder and daily-planning app built with Kotlin and Jetpack Compose.

## What works today

- Create, check off, and delete reminders with a selected date and time.
- Save reminders on-device and restore scheduled alarms after a device restart.
- Use Android speech recognition for voice entry, requested in the device's preferred language.
- Receive scheduled notifications. Android 13+ notification permission and Android 12+ exact-alarm access are requested as needed; without exact-alarm access, Android may deliver reminders inexactly.
- Localized interface strings and Android per-app language selection for English, Spanish, French, Arabic, German, Portuguese, Hindi, Japanese, and Chinese; other device locales currently fall back to English.

## Build

Install JDK 17 and the Android SDK Command-line Tools. Then install the pinned SDK packages and build the debug APK:

```sh
export ANDROID_HOME="$HOME/Android/Sdk"
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"

sdkmanager --sdk_root="$ANDROID_HOME" --licenses
sdkmanager --sdk_root="$ANDROID_HOME" \
  "platform-tools" \
  "platforms;android-35" \
  "build-tools;35.0.0"

./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The project targets Android 8.0 (API 26). Android Studio can also open the project and install the same SDK packages through SDK Manager.

## Continuous integration

GitHub Actions runs Gradle checks and assembles the debug APK on pushes, pull requests, and manual dispatches. Successful runs publish `app-debug.apk` as the `zakirni-debug-apk` workflow artifact.

## Multilingual assistant integration

The app currently uses the Android system speech recognizer and a structured reminder form. `AiAssistant` defines the provider boundary for a future OpenAI-backed, free-form assistant, but no provider is connected or called. Supporting arbitrary-language conversation requires implementing a secure backend/authentication path and reviewing its data-handling policy; API secrets should not be embedded in the Android app.