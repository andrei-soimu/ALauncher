# ALauncher — Development Plan

A minimalist, text-first Android home screen. Design reference:
https://claude.ai/artifact/GkwYEdC4bkzos7Afn316zU (Home + App drawer).

## 1. Scope (v1)

**Home**
- Clock (`HH:mm`, 12/24h follows system setting), date `EEE, d MMM yyyy`.
- Weather: icon + temperature + city.
- Favourite apps: names only, user-chosen, user-ordered.
- Bottom dock: 3 icon-only shortcuts, default **Phone**, **Torch** (toggle), **Camera**; each replaceable.
- Swipe right → left opens the drawer. Back / swipe left → right returns.

**App drawer**
- All launchable apps, names only, sorted alphabetically (locale-aware).
- Right-side index rail `# A…Z`; tap or drag across it to jump; empty letters dimmed.
- Long-press an app: add/remove favourite, app info, uninstall.

**Settings** (long-press on empty Home area)
- Pick / reorder favourites, pick the 3 dock shortcuts, 12/24h override, °C/°F, weather on/off, accent colour.

**Out of scope for v1:** widgets, icon packs, folders, notifications badges, search bar, wallpaper picker, work-profile apps (v1.1).

## 2. Tech stack

| Area | Choice | Why |
|---|---|---|
| Language / UI | Kotlin + Jetpack Compose (Material 3, custom dark theme) | Text-only UI is trivial in Compose; fast iteration |
| Min / target SDK | minSdk 26 (Android 8), target 36, compile 37.1 (required by current AndroidX) | `CameraManager.setTorchMode`, adaptive icons; covers ~97% of devices |
| Architecture | Single activity, MVVM, `StateFlow` + Compose | Small app, no need for more |
| DI | Manual (an `AppContainer`) | Avoid Hilt overhead at this size |
| Persistence | Jetpack DataStore (Preferences) | Favourites, dock config, settings |
| Weather | Open-Meteo API (free, no key) via `HttpURLConnection` + `org.json` | No API key, no extra dependencies |
| Location | Coarse location (`ACCESS_COARSE_LOCATION`) via platform `LocationManager` (no Play Services), or a typed city | City name via Android `Geocoder` |
| Weather refresh | On Home resume when older than 30 min | A launcher is in front constantly; no background job |
| Build | Gradle 9.5 wrapper, Kotlin DSL + version catalog, AGP 9.3 (built-in Kotlin), Kotlin 2.5 | Standard |

## 3. Key Android mechanics

- **Being a launcher:** activity with `ACTION_MAIN` + `CATEGORY_HOME` + `CATEGORY_DEFAULT`; `launchMode="singleTask"`, `stateNotNeeded`, `excludeFromRecents`. Prompt user to set as default via `RoleManager.ROLE_HOME` (API 29+) or `Settings.ACTION_HOME_SETTINGS`.
- **App list:** `LauncherApps.getActivityList(null, user)` (handles profiles, no `QUERY_ALL_PACKAGES` needed). Requires a `<queries>` entry for `MAIN`/`LAUNCHER` in the manifest, otherwise Android 11+ hides most apps. Listen with `LauncherApps.Callback` for install/remove/update.
- **Launching:** `LauncherApps.startMainActivity(component, user, …)`.
- **Phone / Camera shortcuts:** `Intent.ACTION_DIAL`; `MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA`.
- **Torch:** `CameraManager.setTorchMode(cameraId, on)` + `TorchCallback` to keep the button state in sync. No CAMERA permission needed.
- **Clock:** recompose on `ACTION_TIME_TICK` / `TIME_CHANGED` / `TIMEZONE_CHANGED` broadcasts (not a 1 s timer).
- **Gestures:** `HorizontalPager` (2 pages: Home, Drawer) or a custom `draggable` — pager is simplest and gives the swipe for free. Home button press while in drawer → back to Home page.
- **Edge-to-edge**, transparent system bars, black background (AMOLED).

## 4. Project structure

```
app/src/main/java/.../alauncher/
  MainActivity.kt
  AppContainer.kt
  data/
    apps/       AppRepository (LauncherApps wrapper), AppEntry model
    prefs/      SettingsRepository (DataStore)
    weather/    WeatherRepository, OpenMeteoApi, LocationProvider, WeatherWorker
    torch/      TorchController
  ui/
    theme/      Colors, Type (Inter), Theme
    home/       HomeScreen, ClockBlock, WeatherRow, FavouritesList, Dock, HomeViewModel
    drawer/     DrawerScreen, AlphabetRail, DrawerViewModel
    settings/   SettingsScreen, FavouritesPicker, DockPicker
    pager/      LauncherPager
```

## 5. Milestones

1. ✅ **Skeleton** — Gradle project, Compose theme (black, Inter, accent), HOME intent filter, installs and can be set as default launcher on the emulator.
2. ✅ **App drawer** — load/sort apps, launch on tap, live updates on install/uninstall, `#A–Z` rail with tap + drag scrolling.
3. ✅ **Home** — clock + date with broadcast updates (tap clock → alarms, tap date → calendar), favourites defaulting to the system's default Messaging / Calendar / Maps / Email / Music / Browser apps. (Swipe pager and Home-button behaviour already landed with milestone 2.)
4. ✅ **Dock** — Phone, Torch (with state sync), Camera.
5. ✅ **Persistence + settings** — DataStore; long-press in drawer/Home to add/remove favourites (max 8); settings screen (long-press empty Home) for favourites order, the 3 dock shortcuts (Phone, Torch, Camera, Messages, Browser, Alarms, Calendar, Maps, Settings, Empty), 12/24h, accent colour. °C/°F and weather on/off land with milestone 6.
6. ✅ **Weather** — both sources: typed city (Open-Meteo geocoding search) or device location (approximate, permission asked only when chosen). Open-Meteo fetch, on-disk cache of the last reading, refresh when Home resumes and data is >30 min old (no WorkManager needed), tap to refresh, °C/°F, on/off.
7. ✅ **Polish** — Home adapts (favourites scroll when they don't fit; two-column landscape), A–Z rail shrinks to fit short screens, TalkBack headings/roles/labels, settings wrap at large font, launcher handles font/locale/density changes without restarting and always (re)starts on Home, Home presses during startup aren't lost. Release build with R8 verified (1.5 MB). Not done: bundling the Inter font from the design (uses the system font).
8. 🔶 **Release** — done: R8 release build, optional signing from git-ignored `keystore.properties` (unsigned without it, as F-Droid wants), Play bundle (`bundleRelease`), no Google dependency-info blob, fastlane listing text (F-Droid + Play), privacy policy draft, weather coordinates rounded to ~1 km. Version 1.0.0 (code 1).
   - **You:** create your release key and install on your phone (README).
   - **Before F-Droid:** ~~choose a free licence~~ AGPL-3.0-only (`LICENSE`, as KumoKeep; use `License: AGPL-3.0-only` in the F-Droid metadata); public source repo; screenshots in `fastlane/.../images/phoneScreenshots`.
   - **Before Play:** developer account; 512×512 icon PNG, 1024×500 feature graphic, screenshots; host the privacy policy at a URL and fill in date + contact; Data safety form (location optional, shared with Open-Meteo for weather).

## 6. Testing

- Unit: sorting/grouping (incl. accents, digits → `#`), settings repository, weather parsing.
- Compose UI tests: rail jump, pager swipe, torch toggle state.
- Manual on emulator (`Medium_Phone_API_37.0`) + one real device (torch needs real hardware).

## 7. Environment notes

- Android SDK found at `~/Android/Sdk` (platforms 34–37, build-tools 36). Set `ANDROID_HOME`.
- `java` on PATH is **JDK 8** — AGP 9 needs **JDK 17+**. Build with Android Studio's bundled JBR: `JAVA_HOME=/opt/android-studio/jbr ./gradlew assembleDebug`.
- AGP 9.5 needs Gradle 9.6; staying on AGP 9.3.1 with the cached Gradle 9.5.0 for now.
- Emulator AVD: `Medium_Phone_API_37.0`.

## 8. Open decisions

- Package name / applicationId (proposed: `dev.andrei.alauncher`).
- ~~Weather: automatic location vs. manual city~~ → both; user picks in settings.
- Distribution: Play Store, F-Droid, or personal sideload.
