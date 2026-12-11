# ARJAL AI VOICE ASSISTANT

**TALK • LISTEN • RESPOND**

A native Android personal AI voice assistant built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, and Google Gemini via **Firebase AI Logic + App Check**.

## Features

- **Futuristic Obsidian & Crimson UI**: Native Jetpack Compose Canvas 3-state AI Orb (`LISTENING` silk plasma + live audio equalizer, `THINKING` 3D Fibonacci-lattice particle sphere, `SPEAKING` equatorial audio waveform + equalizer) with glassmorphic crimson cards and responsive `NavigationBar` / `NavigationRail` layout.
- **Google Gemini Integration (Zero-Trust Security)**: Powered by Firebase AI Logic (`gemini-4-hydrogen` primary with automatic `gemini-3.5-flash-lite` failover) protected by Firebase App Check. No permanent Gemini API key is hardcoded inside the APK.
- **Multilingual Voice Assistant**: Real-time Android `SpeechRecognizer` input, live audio RMS orb reactivity, multilingual `TextToSpeech` (auto-detecting Hindi, English, and Hinglish), continuous conversation loop, and instant barge-in interruption.
- **Hey ARJAL On-Device Wake Word**: Visible foreground microphone service (`foregroundServiceType="microphone"`) running on-device speech spotting (`EXTRA_PREFER_OFFLINE = true`) with phonetic/Levenshtein fuzzy matching for `"Hey ARJAL"` and Hindi variants, plus a persistent notification with a one-tap **Stop Listening** button.
- **Text Chat & Local History**: Streaming Gemini replies, timestamps, copy, regenerate, read-aloud, voice input, and 100% local Room SQLite conversation storage with live search and clear-all controls.
- **7 Working Quick Tools**:
  1. AI Calculator (instant native math evaluator + Gemini step-by-step word-problem solver)
  2. General Knowledge
  3. Translation (Hindi, English, Hinglish, Marathi, Tamil, Spanish, French)
  4. Text Summarizer
  5. Writing Assistant
  6. AI Question Answering
  7. Language Helper

## Gemini API & Firebase AI Logic Setup

To keep production credentials secure and prevent exposing a permanent API key inside the APK:
1. This app uses **Firebase AI Logic** (`Firebase.ai`) backed by `app/google-services.json` and **Firebase App Check** (`configureAppCheck(this, intent)` in `MainActivity.onCreate()`).
2. In debug builds, App Check uses `DebugAppCheckProviderFactory` with the launch debug token (`FIREBASE_APPCHECK_DEBUG_TOKEN`).
3. In release builds, App Check uses `RecaptchaAppCheckProviderFactory` configured via `recaptcha_site_key` in `app/src/main/res/values/firebase_applet_config.xml`.
4. Open **Settings → Gemini API Configuration** inside the app and tap **Connect & Test AI** to verify live end-to-end connectivity.

## Hey ARJAL Wake-Word & Android OS Notes

- Background listening is **OFF by default** and requires explicit privacy consent plus `RECORD_AUDIO` (and `POST_NOTIFICATIONS` on Android 13+).
- Background audio is processed on-device for wake-phrase detection and is never secretly uploaded to Gemini until `"Hey ARJAL"` is detected.
- **Android OS Restrictions**:
  - Force-stopping the app in Android Settings halts all services and boot receivers until the user manually relaunches the app.
  - Aggressive OEM battery optimization or Doze mode may throttle long-running foreground services; exempt ARJAL in device battery settings for best hands-free reliability.
  - On Android 14+ (API 34+), OS policy restricts starting `microphone` foreground services directly from `BOOT_COMPLETED`. When Auto Start is enabled, ARJAL posts a tap-to-resume notification after reboot.
  - Because wake-word accuracy depends on hardware microphones and device offline speech packs, verify `"Hey ARJAL"` responsiveness on a physical Android device.

## Building Debug & Release APKs

### Debug APK (Testing)
```bash
./gradlew :app:assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

### Run Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest
```

### Signed Release APK / App Bundle
Configure your release keystore environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) or export via Android Studio / AI Studio Settings:
```bash
./gradlew :app:assembleRelease
# or Android App Bundle for Google Play:
./gradlew :app:bundleRelease
```
