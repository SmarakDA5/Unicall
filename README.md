# Unicall — Phone, Contacts & Telecom Dialer

Native phone dialer, T9 smart search, Contacts Provider manager, call history, and Android Telecom `InCallService` built with **Kotlin + Jetpack Compose + Rust (JNI/NDK)**.

Part of the **Uni Ecosystem** (`com.smarak.unicall`).

## Features
- **T9 Smart Dialer**: Instant Rust-powered numeric & T9 name matching, phone display formatting, haptic keypad
- **Contacts Manager**: Android Contacts Provider list, search, create, delete, star favorites
- **Call History**: Incoming, outgoing, missed, and rejected calls with durations
- **Telecom `InCallService`**: Full incoming & ongoing call screen (answer, decline, end, mute, speaker, hold, DTMF keypad) when granted `ROLE_DIALER`
- **Uniland Integration**: Explicitly broadcasts active call status to `com.smarak.uniland`

## Build
```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-rust.ps1
.\gradlew.bat :app:assembleDebug
```
Test Rust core:
```bash
cd rust && cargo test
```
