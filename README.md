# LifePocket

A personal life assistant for remembering everyday commitments: tasks, reminders, appointments, shopping, and payments/deadlines.
This is an Android mini-project for the Mobile Application Development Lab, built with **Java + XML** in a standard Android Studio (Gradle) layout.

> **Status: final build (Second Review).** A complete, working offline app: all PRD screens, real scheduled reminders, and smart capture.

## Why LifePocket is different (USPs)

1. **Smart capture: one sentence, fully filled in.** Type *"Pay hostel fee friday 6pm urgent"* and LifePocket detects the type (Payment/Deadline), the date and time, the priority, and switches the reminder on. It understands today / tomorrow / weekdays / "in 2 hours" / "in 3 days" / "8:30am" / "at 5". It's rule-based and fully offline, with no AI service or internet. Covered by unit tests.
2. **Reminders you can act on without opening the app.** Each reminder notification has **Done** and **Snooze 1h** buttons, and tapping it opens the item. Reminders are scheduled with WorkManager, one per item, and are cancelled automatically when the item is completed, deleted or edited (and restored on Undo).
3. **A dashboard that only shows what needs attention.** Overdue (red, with an icon so it isn't colour-only), Today, and Coming up, with a "things need attention" summary.
4. **Privacy by design.** No account, no analytics, no network and no location. All data stays on the device.
5. **Polished and accessible.** Material 3, light/dark/system theme, 48dp touch targets, labelled controls, and status not conveyed by colour alone.

## Screens

| Onboarding | Today | Today (dark) | Smart capture |
|---|---|---|---|
| ![](docs/screenshots/01_onboarding.png) | ![](docs/screenshots/02_today.png) | ![](docs/screenshots/09_today_dark.png) | ![](docs/screenshots/08_smart_capture.png) |

| All Items | Add item | Item detail | Settings |
|---|---|---|---|
| ![](docs/screenshots/03_all_items.png) | ![](docs/screenshots/04_add_item.png) | ![](docs/screenshots/05_detail.png) | ![](docs/screenshots/06_settings.png) |

## Features

- First-run onboarding (2 pages) with **Load sample items**
- **Today** dashboard: summary card, then Overdue (red), Today, and Coming up sections
- **Don't forget** button opens the quick-add form: title validation, 5 type chips, notes, Material date/time pickers, priority, and a reminder switch that only turns on for a future date and time
- **All Items**: live search (title and notes), type chips, a filter bottom sheet (status and date group), swipe left to delete (with confirmation), and an empty state with **Clear filters**
- Tick the checkbox to complete an item, with **Undo** in a Snackbar
- **Item detail**: Mark complete/active, edit, delete
- **Settings**: notification permission (Android 13+), send a test reminder (tapping it opens the item), load/clear demo data, replay onboarding
- **Smart capture** preview card with Apply (auto-applied on Save for fields you did not set by hand)
- **Real reminders** (WorkManager) with Done / Snooze actions; permission requested when you switch a reminder on
- **Theme**: System / Light / Dark (Settings)
- Data persists across app restarts. No internet or login is needed.

## Run it

**Requirements:** JDK 17 or newer and the Android SDK (API 35). Android Studio installs both.

### Android Studio (recommended)
1. **File → Open** and pick the `LifePocket` folder.
2. Wait for Gradle sync to finish. Android Studio creates `local.properties` for you.
3. Choose an emulator or a USB device and press **Run ▶**.

### Antigravity / VS Code / terminal
1. Point the build at your Android SDK, either by setting `ANDROID_HOME` or by creating `local.properties` in the project root:
   ```
   sdk.dir=/path/to/Android/Sdk
   ```
   (Windows: `sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk`; macOS: `/Users/<you>/Library/Android/sdk`)
2. Build the APK:
   ```bash
   ./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug
   ```
3. With an emulator running or a phone connected over USB debugging:
   ```bash
   ./gradlew installDebug
   ```
   Then open **LifePocket** from the app drawer.

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. You can also copy it to a phone and install it directly.

### Regenerate the screenshots / smoke test
```bash
./gradlew testDebugUnitTest
```
Runs 20 tests: smart-capture parser rules, the reminder pipeline (save → WorkManager job → notification with Done/Snooze, cancel on complete/delete), and a render of every screen to `docs/screenshots/`.

## Project structure

```
app/src/main/java/com/example/lifepocket
├── data/ItemStore.java            local store (JSON in SharedPreferences, behind a repository-style API)
├── model/                         LifeItem, ItemType, Priority
├── notifications/                 ReminderScheduler/Worker (WorkManager), NotificationHelper, action receiver
├── ui/                            MainActivity, Today/AllItems/Settings fragments,
│                                  AddEditActivity, DetailActivity, OnboardingActivity, ItemAdapter
└── util/                          SmartParser, DateUtils, Prefs
```

**Tech:** Java 17, AGP 8.9.1, Gradle 8.11.1 (wrapper), minSdk 24, target/compile SDK 35, Material Components 3, WorkManager 2.9.1.

**Known limits (be upfront in the viva):** reminders use WorkManager, so delivery is approximate (not exact-to-the-minute); storage is a local JSON store rather than Room; there is no cloud sync, recurring reminders, calendar view or widget (listed as future scope in the PRD).
