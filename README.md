# ALauncher

A minimalist, text-only Android launcher. See [docs/PLAN.md](docs/PLAN.md).

## Build & run

Needs JDK 17+ (Android Studio's bundled JBR works) and the Android SDK.

```bash
JAVA_HOME=/opt/android-studio/jbr ./gradlew installDebug
```

Make it the home app on a device/emulator:

```bash
adb shell cmd role add-role-holder android.app.role.HOME dev.andrei.alauncher 0
```
