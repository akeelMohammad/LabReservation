# LabReservation

An Android application for viewing lab and lecture-hall reservations. The app
uses Java, Android Views, and a local SQLite database.

## Features

- Student and lecturer account registration with duplicate-ID checks
- Login with a remember-user-ID option
- Password changes verified against the current password
- Salted, iterated PBKDF2 password hashes; existing SHA-256 password hashes are
  upgraded after the account next logs in
- A home screen and a separate schedule screen
- Course filtering and reservation detail dialogs
- Sample reservations dated from the current day onward
- A custom campus illustration in the welcome and home screens

## Run the app

Open this folder in Android Studio, allow Gradle sync to finish, then run the
`app` configuration on an emulator or connected Android device.

To build a debug APK from a terminal:

```powershell
.\gradlew.bat assembleDebug
```

The APK is written to
`app/build/outputs/apk/debug/app-debug.apk`. If dependencies are already
cached, an offline build can be run with:

```powershell
.\gradlew.bat assembleDebug --offline
```

The preloaded demonstration account is:

| User ID | Password |
| --- | --- |
| `demo` | `123456` |

This account is for coursework demonstration only. Do not use it as a real
account.

## Tests

Run local unit tests:

```powershell
.\gradlew.bat testDebugUnitTest
```

Database integration tests require a running emulator or connected device:

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

The tests cover password policy, date formatting, registration and duplicate
IDs, login, password changes, legacy password-hash upgrades, and preserving
user data during the database upgrade.

## Security and project scope

This is a local coursework demo, not a production reservation service.
Accounts and reservations are stored only on the device; there is no server,
account recovery provider, or email/phone verification. The password-change
flow requires the current password, so a forgotten password cannot be
self-serviced. The demonstration account is seeded on a fresh install.

The sample schedule is illustrative. It does not create, approve, or
synchronize reservations with a real institution.

## Manual smoke test

- [ ] Launch the app and open Login and Register from the welcome screen.
- [ ] Register an account as a student and as a lecturer.
- [ ] Confirm a duplicate user ID is rejected.
- [ ] Confirm incorrect login credentials are rejected.
- [ ] Sign in with valid credentials and check Remember Me.
- [ ] Confirm Home and Schedule display different screens.
- [ ] Filter the schedule by course and restore All Courses.
- [ ] Open a reservation's details.
- [ ] Try changing a password with an incorrect current password.
- [ ] Change the password with the correct current password and confirm it.
- [ ] Log out and sign in with the updated password.
- [ ] Restart the app and confirm the registered account remains available.
