# Privacy Policy for ShutApp

Effective date: 2026-03-07

ShutApp is designed to work locally on the device.

## What ShutApp does

ShutApp allows the user to select an installed app and control whether that app can access the Internet. It does this by using a local Android VPN service and, when partial disconnection is enabled, app usage access.

## Data collection

ShutApp does not intentionally collect, sell, or transmit personal data to a remote server.

ShutApp does not require account creation.

ShutApp does not use analytics SDKs, advertising SDKs, or crash reporting services by default in this repository.

## Data processed on device

To function correctly, ShutApp may process the following information locally on the device:

- installed app names and package names
- the app selected by the user
- whether the selected app appears to be in the foreground
- local configuration such as disconnection mode

This information is stored locally on the device using Android DataStore.

## Permissions

ShutApp may request the following permissions or system-level access:

- `VPN permission` to create a local VPN used for blocking traffic
- `Usage Access` to detect foreground usage for partial disconnection mode
- `Notification permission` to keep the foreground service active on supported Android versions

## Network traffic

ShutApp uses a local VPN to route traffic from the selected app through the device. The app is intended to control traffic locally and does not require a remote VPN server to operate.

## Third-party sharing

ShutApp does not intentionally share user data with third parties.

## Security

No method of storage or processing is perfect. If you distribute modified versions of ShutApp, you are responsible for reviewing the security of your own changes.

