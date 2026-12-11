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

**Focus modes** (milestone 9, optional, off by default): Default plus two custom modes that allow only chosen apps' notifications and chosen callers.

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
8. 🔶 **Release** — done: R8 release build, optional signing from git-ignored `keystore.properties` (unsigned without it, as F-Droid wants), Play bundle (`bundleRelease`), no Google dependency-info blob, fastlane listing text (F-Droid + Play), privacy policy draft, weather coordinates rounded to ~1 km. Version 1.0.0 (code 1) released; 1.1.0 (code 2) adds focus modes; 1.2.0 (code 3) adds favourites per mode.
   - **You:** create your release key and install on your phone (README).
   - **Before F-Droid:** ~~choose a free licence~~ AGPL-3.0-only (`LICENSE`, as KumoKeep; use `License: AGPL-3.0-only` in the F-Droid metadata); public source repo; screenshots in `fastlane/.../images/phoneScreenshots`.
   - **Before Play:** developer account; 512×512 icon PNG, 1024×500 feature graphic, screenshots; host the privacy policy at a URL and fill in date + contact; Data safety form (location optional, shared with Open-Meteo for weather).
9. 🔶 **Focus modes**: see §9. Steps 1–4 and 6–8 (schedules) done; step 5 (real-phone pass) left.
10. ✅ **Favourites per mode**: see §10.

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

## 9. Milestone 9: Focus modes

Three modes: **Default** (the phone behaves normally) and two **custom modes**. Each custom
mode lets through notifications from the apps you pick, plus calls from the contacts you
pick; everything else is silenced. A second call from the same number within 15 minutes
always gets through (optional, on by default). Alarms always ring.

### 9.0 Opt-in: off unless the user turns it on

Focus modes are **off by default**. A user who never turns them on sees nothing new and
grants no new permissions, and ALauncher behaves exactly as it did before milestone 9.

- **Settings › Focus modes › "Use focus modes"** switch, default off. The rest of the
  Modes settings and the Home mode line appear only when it is on.
- **Nothing system-wide while off:** no DND rules exist, and the
  `NotificationListenerService` component ships **disabled** in the manifest
  (`android:enabled="false"`). The system never binds it, and ALauncher doesn't appear in
  *Notification access* until the user opts in. The switch enables it with
  `PackageManager.setComponentEnabledSetting`.
- **Permissions only on demand:** turning the switch on explains what the two
  permissions are for, then opens each system screen. Notification access can be skipped:
  modes then silence everything apart from the allowed calls, and the app list is greyed
  out with a *Grant* button.
- **Turning it off** switches back to Default, removes all of ALauncher's DND rules,
  disables the listener component, and offers buttons to the two system screens so the
  user can revoke the permissions (an app can't revoke them itself). Mode settings are
  kept in case it is turned on again.
- **Store builds:** the same opt-in applies, so the store description can say
  "optional".

### 9.1 How it works

Two layers, because Do Not Disturb (DND) alone can't allow individual apps chosen by
another app, and a notification listener alone acts only after the sound has played.

| Layer | Android API | Permission (user grants once in system settings) | Does |
|---|---|---|---|
| Silence + calls | `NotificationManager` DND: an `AutomaticZenRule` per custom mode with a `ZenPolicy` (API 29+). Android 8–9 don't get focus modes (settings say so): their only option is overwriting the user's global DND policy | *Do Not Disturb access* (`ACCESS_NOTIFICATION_POLICY`) | Silences all notifications. Lets calls through from **starred contacts** (`PRIORITY_SENDERS_STARRED`), and **repeat callers** (`PRIORITY_CATEGORY_REPEAT_CALLERS`, the system's 15-minute rule). Alarms allowed. |
| Per-app allow list | `NotificationListenerService` | *Notification access* | For an allowed app: plays the default notification sound / vibration itself (respecting ringer mode and silent updates such as `FLAG_ONLY_ALERT_ONCE`, rate-limited). For any other app: leaves it silent in the shade (**Silent**, default) or removes it (**Hide**, `cancelNotification`). Ongoing notifications (music, navigation, calls) are never touched. |

On Android 15+ the rules also appear under the system's **Settings › Modes**, so they can
be seen and switched off there too. Nothing leaves the phone; the listener keeps no history.

**Calls, "selected contacts":** v1 uses the phone's **starred contacts**. The mode's
settings show how many are starred and open the Contacts app to change them. A separate
ALauncher-only contact list would need the launcher to hold the call-screening role
(`CallScreeningService` + `ROLE_CALL_SCREENING`) and its own repeat-caller logic; this is
deferred to a later version (§9.5).

Call options per mode: *Nobody* · *Starred contacts* · *All contacts* · *Everyone*, plus the
*Repeat callers* switch.

### 9.2 Settings and data

- `FocusMode` in `data/focus/`: `id` (1, 2), `name` (user-editable, default "Focus" / "Sleep"),
  `allowedApps: Set<String>` (package names; covers all user profiles), `calls`,
  `repeatCallers`, `others: Silent | Hide`.
- Active mode stored in DataStore (`launcher_settings`); encoded with the existing
  `SettingsCodec` approach and unit-tested like it.
- Settings screen: new **Modes** section with one row per custom mode, opening a sub-screen
  that has the name, app picker (all apps, checkboxes, A–Z like the drawer), calls,
  repeat callers, Silent/Hide, and permission status rows with *Grant* buttons.

### 9.3 Home

- Only when focus modes are turned on (§9.0): a small line under the weather showing
  the active mode, with a dim "Default" when no custom mode is active.
- Tap: a small menu with the three modes. Long-press: that mode's settings.
- If a needed permission is missing when switching, show what is needed and open the
  right system screen; don't switch until it is granted.
- Stays in sync when DND is turned off from Quick Settings or system Modes
  (`ACTION_INTERRUPTION_FILTER_CHANGED` and the rule's state); the line then returns to
  Default. Survives reboots (the system keeps the rule; the listener rebinds itself).

### 9.4 Steps (one commit each)

1. **Mode model + storage + settings UI** (no system effect yet), including the
   opt-in switch (§9.0); unit tests.
2. **DND layer**: opt-in/opt-out flow (rules removed on opt-out), permission flow, create/update/remove `AutomaticZenRule`s, apply the call
   policy, external-change sync, Home mode line. Done: verified on API 37 (switch from Home, on/off from system Modes followed on Home, opt-out removes the rules).
3. **Notification listener**: shipped disabled, enabled/disabled by the opt-in switch; allow/silence/hide logic as a pure, unit-tested
   `decide(notification, mode)` function; re-alert for allowed apps. Done. Findings: DND
   mutes notification-usage sound from any app, so the re-alert plays on the **alarm** stream
   scaled to the notification volume; `AudioManager.getRingerMode()` reports Silent while DND
   is on, so the user's ringer is read from `Settings.Global.MODE_RINGER`. Sideloaded installs
   on Android 13+ must *Allow restricted settings* (App info › ⋮) before notification access
   can be granted; settings explain this. Allowed apps make a sound but don't pop up
   (DND hides peeking for all silenced notifications).
4. **Polish**: TalkBack labels, landscape, large font; README (user section + privacy),
   `docs/PRIVACY.md`, fastlane description, screenshots. Done. Found: disabling the listener
   component on opt-out also makes Android withdraw notification access (API 37), so
   opting back in asks for it again; full-screen dialogs now draw behind the system bars.
5. **Real-phone pass**: sound/vibration, starred and repeat calls, reboot with a mode on,
   opt out with a mode active (DND must turn off and stay off); a schedule switching on and
   off on time with and without *Alarms & reminders*, and across a real overnight.

Testing on the emulator: incoming calls with `adb emu gsm call <number>`; test
notifications with `adb shell cmd notification post`.

### 9.5 Later / not in v1

- ALauncher-only contact list via call screening (see §9.1).
- A third custom mode, or per-mode wallpaper/accent.

### 9.6 Store notes

- **Play:** notification-listener use must be declared and justified in the store listing
  and Data safety form (processed on device, not collected). DND access needs no review.
- **F-Droid:** no new anti-features.

### 9.7 Schedules (steps 6–8)

Each custom mode can turn itself on and off on chosen **days of the week** between a
**start** and an **end** time, e.g. Sleep, Mon–Fri 22:30–07:00. Optional, off per mode.

**Behaviour**
- An end time at or before the start time means "the next day" (22:30–07:00 runs
  overnight). The days are the days it *starts* on: Friday 22:30–07:00 ends Saturday 07:00.
- **Manual wins until the next boundary:** switching mode by hand (Home line, system Modes,
  Quick Settings) is respected until the next scheduled start or end of any mode.
- **Overlaps:** the mode that started most recently is on. When it ends, a mode whose
  window is still running comes back; otherwise Default.
- If ALauncher wasn't running at a boundary (phone off, reboot), it catches up: on boot and
  on time/timezone changes, the mode that *should* be on now is applied.
- Schedules do nothing while focus modes are off or Do Not Disturb access is missing.
- The Home line shows the end time, e.g. "Sleep on · until 07:00".

**How**
- Keep our own rules as they are and drive them from `AlarmManager` at each next boundary
  (rather than Android's built-in schedule rules, which need a system-owned condition
  provider apps can't use). One alarm at a time, for the nearest boundary across all modes.
- **Timing:** exact if the user allows *Alarms & reminders* (`SCHEDULE_EXACT_ALARM`,
  optional, Android 12+; asked from the schedule screen, explained). Without it,
  Android may run the switch up to ~10 minutes late (`setWindow` with the 10-minute minimum; a plain inexact alarm got a 1-hour window on API 37). `USE_EXACT_ALARM` is
  not used (Play restricts it to alarm/calendar apps).
- Receivers: the alarm, `BOOT_COMPLETED` (`RECEIVE_BOOT_COMPLETED`), `TIME_SET`,
  `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`. Each recomputes and reschedules.
- Pure, unit-tested `FocusSchedule` logic: `activeAt(modes, now)` and
  `nextBoundary(modes, now)` with `java.time` (midnight crossing, week wrap, DST gaps and
  overlaps, overlapping modes, empty day sets).
- Stored with the mode (`FocusCodec`, extra fields; old data decodes as "no schedule").
- On Android 15+ the rule's trigger description shows the schedule in system Modes.

**UI** (mode editor, new "Schedule" section)
- "Turn on automatically" switch; day chips M T W T F S S (FlowRow, multi-select);
  Start and End rows opening Material 3 time pickers (12/24 h follows the clock setting).
- Settings row summary gains the schedule, e.g. "2 apps · Starred · Mon–Fri 22:30–07:00".
- If exact alarms aren't allowed: a hint "May start a few minutes late" + *Allow* button.

**Steps**
6. Schedule model, storage, editor UI, `FocusSchedule` logic + unit tests. Done (no system effect yet).
7. Scheduler: alarms, receivers, catch-up, manual-override rule, Home "until" text,
   exact-alarm permission flow. Done; verified on API 37 by moving the clock: exact switch
   at 09:00:00, manual Default held until the next boundary, end at 17:00, state kept and
   alarm re-armed after reboot, clock change re-applies the schedule. A schedule edit only
   switches a mode on if now is inside its window, or off if the running scheduled mode is
   now outside it (a mode turned on by hand is otherwise kept).
8. Emulator verification (set the clock around boundaries, reboot), README/privacy/store
   text. Real-phone check joins step 5. Done.

## 10. Milestone 10: Favourites per mode

Each custom focus mode can have its own list of favourite apps on Home, e.g. Work shows
Gmail, Slack, Calendar; Sleep shows Alarms and Podcasts. Default keeps today's list.

### 10.1 Behaviour

- **Opt-in per mode:** a mode starts with **"Same as Default"**. Turning on *Own favourites*
  copies the Default list as a starting point, then the two lists are independent.
  Turning it off again goes back to Default's list (the mode's own list is kept, so turning
  it on again restores it).
- **Home shows the active list:** the favourites of the mode that is on (by hand or by
  schedule); Default's list when no mode is on, when the mode uses "Same as Default", or
  when focus modes are turned off.
- **Editing follows what you see:**
  - Home: long-press a favourite › *Remove from favourites* removes it from the list shown.
  - All apps: long-press › *Add to favourites* / *Remove* acts on the list shown on Home.
    While a mode with its own list is on, the menu says so ("Add to Work favourites").
  - Settings › Favourites edits Default's list, as now.
  - Mode editor: a new **Favourites** section with the *Own favourites* switch and the same
    reorder / remove / *Add app* controls as Settings, for that mode's list.
- Max 8 per list, as now. Apps that get uninstalled disappear from every list.
- Independent of *Allowed apps* (notifications): a mode can show apps on Home whose
  notifications stay silent, and the other way round.

### 10.2 Data

- One extra DataStore key per mode, `favourites_mode_<id>`: absent = "Same as Default",
  present = own list (same newline-separated encoding as today's `favourites`). An
  *own list* switch key per mode so turning it off keeps the list.
- `LauncherSettings.favouritesFor(focus)` (pure): the list Home shows; unit-tested.
- Repository: `updateFavourites(target, transform)` where target is Default or a mode id;
  existing callers become "the list shown" (resolved from the active mode).
- Nothing changes for users who don't use focus modes; no migration needed.

### 10.3 Steps (one commit each)

1. Data + resolution logic + unit tests (which list is shown, own-list switch keeps data). Done.
2. Home, All apps and Settings wiring: Home shows the active list; long-press menus edit
   it; mode editor Favourites section. Done; tried on API 37: copy on first use, Home/All apps
   follow Work's list (menu says "Add to Work favourites"), Home remove edits Work's list,
   Settings › Favourites stays Default's with a hint while Work is on, a mode without its own
   list shows Default's, own list kept when switched off and on.
3. Emulator check (switch modes by hand and by schedule, add/remove/reorder in each list),
   README/store text, screenshot if useful. Done (emulator check folded into step 2;
   screenshot kept, the schedule shot still fits).
