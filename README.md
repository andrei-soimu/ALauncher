# ALauncher

A minimalist, text-only Android launcher. Your home screen shows the time, the date, the
weather and the few apps you actually use, by name. No icons, no widgets, no clutter.

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_home.png" width="190" alt="Home screen: clock, date, weather, favourite apps and three shortcut buttons">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_all_apps.png" width="190" alt="All apps list with the A–Z index on the right">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_app_options.png" width="190" alt="Long-press menu: add to favourites, app info, uninstall">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4_settings.png" width="190" alt="Settings: favourites and bottom shortcuts">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5_settings_weather.png" width="190" alt="Settings: clock, weather and accent colour">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6_focus_mode.png" width="190" alt="Editing a focus mode: its schedule (Mon–Fri 9:00 AM–5:00 PM) and who can call">
</p>

## Features

- **Home:** large clock, date, current weather and up to 8 favourite apps, by name.
- **Three shortcut buttons** at the bottom: Phone, Torch and Camera by default. Each one can
  be swapped for Messages, Browser, Alarms, Calendar, Maps, Settings, or left empty.
- **All apps:** swipe left for an alphabetical list with a `#`, A–Z index.
- **Weather** from [Open-Meteo](https://open-meteo.com): type a city, or use your
  approximate location. Celsius or Fahrenheit, or turn it off.
- **Focus modes (optional, off by default):** two modes of your own, for example Focus and
  Sleep. Each one silences the phone except the apps you choose and the people you let
  call; a second call from the same number within 15 minutes always rings. Switch from the
  home screen, or let a mode turn itself on and off on a schedule (for example Sleep,
  every day 22:30–07:00). A mode can also have its own favourite apps on Home.
- 12 or 24-hour clock, four accent colours, black (AMOLED-friendly) background.
- Small (about 1.5 MB), no ads, no tracking, no account, no Google Play Services.

## Install

1. Download `alauncher-<version>.apk` from the
   [latest release](https://github.com/andrei-soimu/ALauncher/releases/latest) on your phone
   and open it. Android asks you to allow installs from your browser or file manager once.
2. Press the Home button and choose **ALauncher**, then **Always**. You can change it any
   time in Settings › Apps › Default apps › Home app.

Updates install over the old version and keep your settings. To check a download, compare
it with the release's `SHA256SUMS`, or with the GitHub CLI:

```bash
gh attestation verify alauncher-1.0.0.apk --repo andrei-soimu/ALauncher
```

## How to use

| To | Do this |
|---|---|
| See all apps | Swipe from right to left. Swipe back or press Home to return. |
| Jump to a letter | Tap the index on the right, or slide your finger along it. |
| Add or remove a favourite, see app info, uninstall | Long-press an app's name. |
| Open settings | Long-press an empty spot on the home screen. |
| Reorder favourites, change the shortcut buttons | Settings. |
| Open alarms / your calendar | Tap the clock / the date. |
| Refresh the weather | Tap it. It also refreshes by itself when you return home and it is over 30 minutes old. |
| Torch on or off | Tap the torch button; it lights up while the torch is on. |
| Switch focus mode | Tap the line under the weather (shown once focus modes are on); a scheduled mode shows when it ends. Long-press it to edit the mode. |

### Focus modes

Turn them on in Settings › Focus modes. Android then asks for two permissions, which
ALauncher only uses while focus modes are on:

- **Do Not Disturb access** silences the phone and lets calls through from the people you
  chose: *starred contacts* (star them in your Contacts app), all contacts, everyone or
  nobody. Alarms and media still play. Your modes also appear in Android's own
  Settings › Modes, where they can be switched too.
- **Notification access** lets your allowed apps still make a sound. Notifications from
  other apps stay silently in the notification shade, or are removed if you pick *Hide*.

**Favourites per mode:** in a mode's settings, turn on *Own favourites*. It starts as a
copy of your usual favourites; change it there, and Home shows that list while the mode is
on. While it's shown, long-pressing an app adds to or removes from that list ("Add to Work
favourites"). Settings › Favourites always edits your usual list. Turning *Own favourites*
off goes back to your usual list and keeps the mode's list for next time.

**Schedules:** in a mode's settings, turn on *Turn on automatically*, pick the days and
the start and end times. An end time earlier than the start means the next morning, so
22:30–07:00 runs overnight. Switching by hand still works and holds until the next
scheduled start or end. If two schedules overlap, the one that started last wins.
Switches happen on time if you allow *Alarms & reminders* when asked; otherwise Android
may run them up to about 10 minutes late. Schedules carry on after a restart.

If you installed ALauncher from a download, Android 13 and newer may call notification
access a *restricted setting*. Open App info for ALauncher, tap ⋮ › *Allow restricted
settings*, then try again.

Good to know: allowed apps make a sound (played at your notification volume) but don't pop
up on screen. Turning focus modes off removes ALauncher's modes from Do Not Disturb.
Focus modes need Android 10 or newer.

## Privacy

ALauncher has no ads, analytics or accounts. The only network traffic is the weather:
the city you search for, or your location rounded to about 1 km, is sent to Open-Meteo.
Location permission is asked for only if you choose *Use my location*, and only
approximate location is used. Turn weather off and the app makes no network requests.
Focus modes read notifications only on your phone, to decide which may make a sound, and
never store or send them.
Details: [docs/PRIVACY.md](docs/PRIVACY.md).

---

## Development

Plan and design notes: [docs/PLAN.md](docs/PLAN.md). Needs JDK 17+ (Android Studio's
bundled JBR works) and the Android SDK. Examples below use
`JAVA_HOME=/opt/android-studio/jbr`.

### Develop

```bash
JAVA_HOME=/opt/android-studio/jbr ./gradlew testDebugUnitTest installDebug
```

Make it the home app on an emulator or device:

```bash
adb shell cmd role add-role-holder android.app.role.HOME dev.andrei.alauncher 0
```

### Install your own build on a phone

#### 1. Create your release key (once)

Keep this file and its passwords safe and backed up: **every future update must be signed
with the same key**, and the same key can later be your Play Store *upload key*.

```bash
mkdir -p ~/keys && /opt/android-studio/jbr/bin/keytool -genkeypair -v -keystore ~/keys/alauncher-release.jks -alias alauncher -keyalg RSA -keysize 4096 -validity 10000
```

Then copy `keystore.properties.example` to `keystore.properties` (git-ignored) and fill in
the path and passwords.

#### 2. Connect the phone

On the phone: Settings › About phone › tap *Build number* 7 times, then
Settings › System › Developer options › enable *USB debugging*. Plug it in and accept the
prompt. Check with:

```bash
adb devices
```

#### 3. Build and install

```bash
JAVA_HOME=/opt/android-studio/jbr ./gradlew installRelease
```

Then press Home on the phone and pick **ALauncher** (or Settings › Apps › Default apps ›
Home app).

### Release builds

| Command | Output | Use |
|---|---|---|
| `./gradlew assembleRelease` | `app/build/outputs/apk/release/` | Signed APK if `keystore.properties` exists, otherwise unsigned (F-Droid builds and signs itself) |
| `./gradlew bundleRelease` | `app/build/outputs/bundle/release/app-release.aab` | Upload to Google Play (signed with your upload key) |

Store listing text lives in `fastlane/metadata/android/en-US/` (the layout both F-Droid
and Play's `fastlane supply` read). Privacy policy draft: [docs/PRIVACY.md](docs/PRIVACY.md).

### GitHub releases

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
