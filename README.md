# ShutApp

ShutApp is a native Android app built in Kotlin that can block or restore Internet access for a selected installed app without root.

It uses a local VPN (`VpnService`) and app usage heuristics (`UsageStatsManager`) to support two modes:

- `Desconexion Parcial`: blocks Internet when the selected app leaves the foreground and restores it when the app returns to the foreground
- `Desconexion Completa`: blocks Internet for the selected app all the time

Everything runs locally on the device.

## Status

This project is intended for direct APK distribution outside the Play Store.

Current app identity:

- App name: `ShutApp`
- Application ID: `app.shutapp`
- Minimum Android version: `Android 8.0 (API 26)`

## Main features

- Lists installed user apps
- Lets the user choose a target app
- Blocks network access without root by using a local VPN
- Supports manual full blocking and foreground-based partial blocking
- Persists the selected app and configuration with DataStore
- Shows a foreground notification with current network state

## Permissions and why they are needed

ShutApp needs system permissions that are expected for this type of app:

- `VPN permission`: required to create the local VPN used to route and block traffic
- `Usage Access`: required only for `Desconexion Parcial` so the app can detect whether the selected app is in the foreground
- `Notifications`: required so the VPN foreground service can stay active on modern Android versions
- `QUERY_ALL_PACKAGES`: used to list installed apps so the user can choose the target app

## Technical notes

- No root is required
- No private APIs are used
- Internet blocking is implemented through a local VPN tunnel
- Foreground detection is heuristic-based because Android does not provide a perfect "app closed" event

## Build

Open the project in Android Studio and sync Gradle.

For release APK generation, see [RELEASE_APK.md](RELEASE_APK.md).

## Privacy

This app is designed to work locally on the device. See [PRIVACY.md](PRIVACY.md).

## Repository transparency

This repository is public so anyone can inspect how permissions, VPN handling, and app usage detection are implemented.