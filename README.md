# My AI Assistant

Android app project for the voice-controlled accessibility assistant.

## Build

Open this directory in Android Studio and sync the Gradle project. The project
uses Android Gradle Plugin 8.1.0 and requires JDK 17.

## Gemini API key

Gemini requests require a Gradle property named `GEMINI_API_KEY`. Set it in
your user-level Gradle properties file (`~/.gradle/gradle.properties`) rather
than committing a key to this repository:

```properties
GEMINI_API_KEY=your-key
```

The key is still embedded in a built APK and can be extracted. For a published
app, route Gemini requests through a backend instead of distributing a key in
the app.

## Device setup

Grant microphone permission and enable **My AI Assistant** under Android
Accessibility settings. The service uses accessibility access to read screen
content, click controls, and perform gestures; enable it only if you understand
and trust those capabilities.
