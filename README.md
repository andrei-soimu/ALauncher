# ALauncher

A minimalist, text-only Android launcher: clock, date, weather, favourite apps by name,
three shortcut buttons, and an A–Z list of all apps. See [docs/PLAN.md](docs/PLAN.md).

Needs JDK 17+ (Android Studio's bundled JBR works) and the Android SDK. Examples below
use `JAVA_HOME=/opt/android-studio/jbr`.

## Develop

```bash
JAVA_HOME=/opt/android-studio/jbr ./gradlew testDebugUnitTest installDebug
```

Make it the home app on an emulator or device:

```bash
adb shell cmd role add-role-holder android.app.role.HOME dev.andrei.alauncher 0
```

## Install on your phone

### 1. Create your release key (once)

Keep this file and its passwords safe and backed up: **every future update must be signed
with the same key**, and the same key can later be your Play Store *upload key*.

```bash
mkdir -p ~/keys && /opt/android-studio/jbr/bin/keytool -genkeypair -v -keystore ~/keys/alauncher-release.jks -alias alauncher -keyalg RSA -keysize 4096 -validity 10000
```

Then copy `keystore.properties.example` to `keystore.properties` (git-ignored) and fill in
the path and passwords.

### 2. Connect the phone

On the phone: Settings › About phone › tap *Build number* 7 times, then
Settings › System › Developer options › enable *USB debugging*. Plug it in and accept the
prompt. Check with:

```bash
adb devices
```

### 3. Build and install

```bash
JAVA_HOME=/opt/android-studio/jbr ./gradlew installRelease
```

Then press Home on the phone and pick **ALauncher** (or Settings › Apps › Default apps ›
Home app).

## Release builds

| Command | Output | Use |
|---|---|---|
| `./gradlew assembleRelease` | `app/build/outputs/apk/release/` | Signed APK if `keystore.properties` exists, otherwise unsigned (F-Droid builds and signs itself) |
| `./gradlew bundleRelease` | `app/build/outputs/bundle/release/app-release.aab` | Upload to Google Play (signed with your upload key) |

Store listing text lives in `fastlane/metadata/android/en-US/` (the layout both F-Droid
and Play's `fastlane supply` read). Privacy policy draft: [docs/PRIVACY.md](docs/PRIVACY.md).

## GitHub releases

Pushing a version tag builds a release-signed APK on GitHub Actions and publishes it,
with `SHA256SUMS` and build provenance, as a GitHub release
([`.github/workflows/release.yml`](.github/workflows/release.yml)). Every push and pull
request also runs tests, lint and a debug build ([`ci.yml`](.github/workflows/ci.yml)).

**Once:** add your release key as repository secrets (same names as KumoKeep). Run these
yourself; each `gh secret set` without `--body` prompts for the value so it never lands
in your shell history:

```bash
base64 -w0 ~/keys/alauncher-release.jks | gh secret set ANDROID_KEYSTORE_BASE64 --repo andrei-soimu/ALauncher
```

```bash
gh secret set ANDROID_KEYSTORE_PASSWORD --repo andrei-soimu/ALauncher
```

```bash
gh secret set ANDROID_KEY_ALIAS --repo andrei-soimu/ALauncher
```

```bash
gh secret set ANDROID_KEY_PASSWORD --repo andrei-soimu/ALauncher
```

**Each release:** set `versionName` (and bump `versionCode`) in `app/build.gradle.kts`,
commit, then tag and push. The tag must match `versionName` or the release stops;
`v1.2.3-rc.1` makes a pre-release.

```bash
git tag v1.0.0 && git push origin main v1.0.0
```

The APK is checked to be signed with your key (not the debug key) and the release notes
include the certificate's SHA-256, so people can confirm updates come from you.

**Note on signatures:** Play (with Play App Signing) and F-Droid each sign the app with
their own key. Android won't update an app across different signatures, so moving your
phone from a sideloaded build to the Play or F-Droid version needs one uninstall
(your launcher settings reset).

## License

AGPL-3.0. See [LICENSE](LICENSE).
