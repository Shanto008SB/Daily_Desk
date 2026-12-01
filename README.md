# Daily Desk

**Daily Desk** is a personal Android productivity application for managing daily tasks, task reminders, notes, weather, and quick web searches.

<p align="center">
  <img src="app/src/main/res/drawable/icon.png" alt="Daily Desk Icon" width="120">
</p>

## Download

[Download Daily Desk APK](https://github.com/Shanto008SB/Daily_Desk/blob/main/app/build/outputs/apk/debug/app-debug.apk?raw=1)

## Features

- Light and dark themes (defaults to dark mode)
- Live clock and date
- Current temperature for Dhaka (via Open-Meteo)
- Quick Google web search
- Add, complete, and delete to-do tasks with date and time scheduling
- Task reminders 5 minutes before and at the exact scheduled time (with fallback alarm support)
- Create, edit, and delete notes (with auto-save on back and automatic removal of empty notes)
- Persistent local storage using `SharedPreferences` (JSON format with legacy data migration)
- Clean Material 3 interface

## How to Use

### Home Screen
- View the live clock and date.
- Toggle between light (`MODE_NIGHT_NO`) and dark (`MODE_NIGHT_YES`) themes.
- Tap the weather card to refresh the temperature.
- Type in the search box to search on Google.
- Open **To-do** or **Notes** from their respective cards.

### To-do Tasks
1. Enter a task description and optionally pick a date and time.
2. Tap **Add** to save the task.
3. Check a task to mark it complete, or use the delete icon to remove it.
4. Tap **Clear Done** to remove completed tasks.
5. Scheduled tasks can trigger reminders **5 minutes before** and **at the exact time**. Completing or deleting a task cancels its scheduled reminders.

### Notes
1. Tap **+ New Note**, write your content, and tap **Save**.
2. Tap an existing note to edit it, or use the delete button to remove it.
3. Pressing back auto-saves the note; blank notes are deleted automatically.

## Technology Stack

- **Language:** Kotlin
- **Platform:** Android (Min SDK 24 / Android 7.0, Target & Compile SDK 34)
- **UI & Design:** XML layouts with Material 3
- **Build & Runtime:** Java 17, Gradle 8.7, AGP 8.5.2, Kotlin 1.9.24
- **Dependencies:** AndroidX Core KTX `1.13.1`, AppCompat `1.7.0`, Material Components `1.12.0`

## Project Structure

```text
MyHomeSimple
├── app
│   ├── build.gradle.kts
│   └── src
│       └── main
│           ├── AndroidManifest.xml
│           ├── java/com/example/myhome
│           │   ├── MainActivity.kt
│           │   └── TaskNotificationReceiver.kt
│           └── res
│               ├── drawable
│               ├── layout
│               ├── values
│               └── values-night
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── gradle/wrapper/gradle-wrapper.properties
