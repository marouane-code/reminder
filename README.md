<div align="center">

# EyeCare

### Stay on track with every dose.

An Android medication and eye-care companion for building reliable routines.
Create treatment plans, get dose-time reminders, and see your progress at a glance.

[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](#requirements)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)

</div>

---

## At a glance

- Build a medication plan with custom schedules, treatment duration, notes, photos, and colors.
- Get scheduled reminders with quick actions to **take**, **snooze**, or **skip** a dose.
- Review your daily agenda, monthly calendar, dose history, and adherence statistics.
- Make the app yours with dark, light, or system themes; 12/24-hour time; and four languages.
- Keep your medication plans and dose history stored locally on your device.

## Screenshots

<div align="center">

| Home | Agenda | Calendar |
|:---:|:---:|:---:|
| <img src="screenshots/home.png" alt="EyeCare home dashboard" width="220"> | <img src="screenshots/agenda.jpeg" alt="EyeCare daily agenda" width="220"> | <img src="screenshots/callender.jpeg" alt="EyeCare calendar" width="220"> |

| Statistics | Settings |
|:---:|:---:|
| <img src="screenshots/statue.jpeg" alt="EyeCare adherence statistics" width="220"> | <img src="screenshots/settings.jpeg" alt="EyeCare app settings" width="220"> |

</div>

## Features

### Your treatment plan

- Add medications with instructions, a photo, and a personal color.
- Set dose times and choose a fixed treatment length or an open-ended plan.
- Pause, resume, complete, or archive treatments.

### Timely reminders

- Schedule dose notifications and restore them after a device restart or time change.
- Mark doses taken, snooze reminders, or skip a dose from the notification.
- Configure reminder notifications, vibration, snooze duration, and overdue timing.

### Understand your progress

- View upcoming doses and daily completion in the home dashboard and agenda.
- Browse dose activity by date in the calendar.
- See adherence totals and per-medication treatment progress.
- Review recorded doses and archived medications in history.

### Made for you

- Choose system, light, or dark appearance.
- Use 12-hour or 24-hour time.
- Select English, French, Arabic, or Moroccan Darija, including right-to-left layouts.

## Technology

| | |
|---|---|
| **Language and UI** | Kotlin, Jetpack Compose, Material 3 |
| **App structure** | MVVM, repositories, Navigation Compose |
| **Local data** | Room, DataStore |
| **Reminders and background work** | Android alarms, notifications, WorkManager |
| **Images** | Coil |
| **Tests** | JUnit, kotlinx-coroutines-test |

## Requirements

- Android 8.0 (API 26) or later
- Android SDK 35
- JDK 25 is selected in the checked-in Gradle daemon JVM configuration

## Build status

The repository currently contains the Android app module, but is missing the root Gradle project files (`settings.gradle.kts` and `build.gradle.kts`) and Gradle wrapper launch scripts. As a result, a clean checkout cannot currently be synced or built from Android Studio or the command line.

Unit test sources are in `app/src/test`; they cover adherence calculations, treatment calculations, and color utilities. They cannot be run until the root Gradle build configuration is restored.

## Project layout

```text
app/
├── schemas/       # Room database schema
└── src/
    ├── main/
    │   ├── java/  # App, data, domain, notifications, and Compose UI
    │   └── res/   # Android resources and translations
    └── test/      # Unit tests
gradle/            # Version catalog and wrapper configuration
screenshots/       # App screenshots used above
```

## Privacy

Medication schedules, dose history, app settings, and optional medication photos are stored locally on the device. The app does not provide accounts or cloud synchronization.

## License

No license has been specified for this repository.
