# Siddiq Gas Cutting Equipments & Regulators - Repair Inventory

Offline Android app (Kotlin + Jetpack Compose + SQLite) to record customers' items
coming in for repair and going out.

- Splash screen with shop name and background
- Home: list of entries, colour coded (orange = in shop, green = out), search by name or mobile (choose in Settings)
- Add/Edit: name, mobile, one or more items (Gas Cutter, Gas Regulator [Oxygen/CO2/Nitrogen/Acetylene/LPG], Welding Torch, Cutting Machine [Straight/Profile], Other), date & time in
- "Inventory out" form: tick the items going out + date & time. Card colour: orange = in shop, blue = partial out, green = completed (all out)
- Settings: search mode, **Save backup file / Restore from backup file** (for a new phone)

## Get the APK
Every push builds the APK in GitHub Actions: open the repo's **Actions** tab, pick the latest run,
download the **SiddiqGas-apk** artifact, unzip, and install `app-debug.apk` on the phone
(allow "install unknown apps").

## Build locally
Open the folder in Android Studio and run, or `gradle :app:assembleDebug`.
