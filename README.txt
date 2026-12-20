SimpleGallery - minimal Android gallery (Java 21, no dependencies)

Build:
  Android Studio: File > Open this folder, then Run (needs JDK 21 as Gradle JDK).
  Command line:   gradle wrapper --gradle-version 8.9   (once)
                  ./gradlew assembleDebug
  APK:            app/build/outputs/apk/debug/app-debug.apk

Needs: Android SDK 35 installed, JDK 21.
Features: 3-column grid of photos and videos (newest first), tap to view,
          registers as a viewer so it can be set as the default gallery.
No delete, edit, albums, zoom or settings by design.
