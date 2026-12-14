# LiveSub

Real-time translated floating subtitles for Android (API 29+) built with Kotlin, Jetpack Compose, Hilt, Coroutines/Flow, AudioPlaybackCapture, Whisper.cpp, and ML Kit.

## Prerequisites
- Android Studio Ladybug (2024.2.1) or newer
- JDK 17
- Android SDK 35, NDK 26+, CMake 3.22.1

## 1. Clone whisper.cpp for Offline STT
```bash
git clone --depth 1 [https://github.com/ggerganov/whisper.cpp.git](https://github.com/ggerganov/whisper.cpp.git) feature/stt/src/main/cpp/whisper.cpp
