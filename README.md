# EyeCare

<div align="center">

**A modern medication and eye-care reminder app for Android**

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](#requirements)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![License](https://img.shields.io/badge/License-Not%20specified-lightgrey)](#license)

</div>

EyeCare helps you organize medications and eye-care treatments, schedule exact dose times, and keep track of taken, missed, and skipped doses. The app is built with a fully local-first architecture and includes a polished dark Material 3 interface.

## Screenshots

| Home Dashboard | Daily Agenda |
|---|---|
| ![EyeCare home dashboard](screenshots/home.png) | ![EyeCare daily agenda](screenshots/agenda.jpeg) |

| Calendar | Statistics |
|---|---|
| ![EyeCare calendar](screenshots/callender.jpeg) | ![EyeCare statistics](screenshots/statue.jpeg) |

| Settings |
|---|
| ![EyeCare settings](screenshots/settings.jpeg) |

## Features

- **Medication management** — add medications with custom names, instructions, colors, photos, and dose schedules
- **Flexible treatments** — choose fixed-day, fixed-week, fixed-month, or open-ended durations
- **Exact reminders** — receive timed notifications with take, snooze, and skip actions
- **Dose tracking** — mark doses as taken, missed, or skipped
- **Daily agenda** — view, complete, and manage every scheduled dose
- **Calendar overview** — see dose activity across the month
- **Adherence statistics** — track completion, missed doses, skipped doses, and progress per medication
- **Medication history** — archive treatments and review recorded dose history
- **Custom appearance** — switch between system, light, and dark themes
- **Localization** — English, French, Arabic, and Moroccan Darija, with RTL support
- **Flexible formatting** — use 12-hour or 24-hour time
- **Configurable reminders** — enable or disable notifications and vibration, and choose snooze duration
- **Local storage** — medications and dose history remain on the device

## Tech Stack

| Area | Technology |
|---|---|
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose, Material 3 |
| Architecture | MVVM, repository pattern, dependency container |
| Navigation | Jetpack Navigation Compose |
| Local database | Room 2.8.5 |
| Async state | Kotlin Coroutines, StateFlow / Flow |
| Preferences | Jetpack DataStore |
| Background work | WorkManager |
| Notifications | Android exact alarms, notification actions, and boot receivers |
| Images | Coil 3 and Android FileProvider |
| Build | Android Gradle Plugin 9.4.1 |
| Tests | JUnit and kotlinx-coroutines-test |

## Requirements

- Android Studio with Android SDK 35
- JDK 17
- An Android device or emulator running Android 8.0 (API 26) or newer

## Getting Started

1. Clone the repository:

   ```bash
   git clone https://github.com/marouane-code/reminder.git
   cd reminder
   ```

2. Open the repository in Android Studio.

3. Allow Gradle to sync and install the required SDK components.

4. Select the `app` configuration and run it on a device or emulator.

On first launch, EyeCare may request notification, exact-alarm, camera, and vibration permissions depending on your Android version and selected features.

## Permissions

| Permission | Purpose |
|---|---|
| `POST_NOTIFICATIONS` | Display medication reminders |
| `SCHEDULE_EXACT_ALARM` | Schedule dose notifications at exact times |
| `RECEIVE_BOOT_COMPLETED` | Restore reminders after device restart |
| `VIBRATE` | Vibrate when a reminder appears |
| `WAKE_LOCK` | Keep scheduled reminders reliable |
| `CAMERA` | Capture medication photos |

## Project Structure

```text
app/src/main/java/com/eyecare/app/
├── data/
│   ├── local/          # Room database, DAOs, entities, and migrations
│   ├── mapper/         # Entity/domain model mapping
│   ├── media/          # Medication image storage
│   ├── preferences/    # DataStore-backed app settings
│   └── repository/     # Repository implementations
├── domain/
│   ├── model/          # Core app models and enums
│   ├── repository/     # Repository contracts
│   └── util/           # Adherence, treatment, date, and color utilities
├── notifications/      # Alarms, receivers, notification actions, and maintenance
├── ui/
│   ├── components/     # Reusable Compose components
│   ├── localization/   # English, French, Arabic, and Darija strings
│   ├── navigation/     # Navigation graph and routes
│   ├── screens/        # Dashboard, agenda, calendar, stats, and settings
│   └── theme/          # App theme and typography
└── di/                 # Application dependency container
```

## Testing

Unit tests are located in `app/src/test`. They cover adherence calculations, treatment calculations, and color utilities.

Run the tests from Android Studio using the Gradle test runner, or use a Gradle wrapper once one is configured for the project.

## Privacy

EyeCare stores medication schedules, dose history, settings, and optional medication photos locally on the device. The app does not include a remote account or cloud-sync service.

## License

No license has been specified for this repository. Copyright for the source and assets remains with the repository owner unless a license is added.

---

<div align="center">
Built for consistent medication routines and better daily adherence.
</div>
