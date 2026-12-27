# Focus Sync (v1.0)

Open your laptop and your phone goes quiet. Focus Sync turns on **Do Not Disturb** on your Android phone while your Windows laptop is nearby and in use.

It needs no internet, account or server. It doesn't need the phone and laptop to be paired.

## How it works

1. The laptop broadcasts a small Bluetooth Low Energy (BLE) signal containing your 6-character code.
2. The phone scans for that code.
3. Signal found: DND turns on (priority mode).
4. Signal missing for the chosen delay: DND turns off.

## Features

**Android app**
- One switch to start and stop focus
- DND-off delay of 30, 45, 60 or 90 seconds (default 45)
- Pause for 15 or 30 minutes
- Approximate focus time for the last 7 days
- Resumes after a phone restart
- Warnings for Bluetooth off and battery saving
- Leaves alone a DND mode you switched on yourself

**Windows app**
- Runs in the system tray
- Creates a unique laptop code on first run
- Menu to view the signal status, copy the code, pause or exit
- Stops the signal when the screen turns off

## Requirements

| Device | Requirement |
|---|---|
| Phone | Android 12 or newer |
| Laptop | Windows 10 (version 2004) or newer, with Bluetooth that supports BLE advertising |
| Build tools | Android Studio and the .NET 11 SDK |

## Project structure

```
FocusSync/
├── android/    Android app (Kotlin, Jetpack Compose)
└── windows/    Laptop beacon (C#, Windows Forms)
```

## Setup

### 1. Laptop

```
cd windows
dotnet publish -c Release -o C:\FocusBeacon
```

Run `C:\FocusBeacon\FocusBeacon.exe` and note the code shown in the notification. You can also copy it from the tray icon menu.

To start it when you sign in, press **Win + R**, type `shell:startup`, and place a shortcut to `FocusBeacon.exe` in that folder.

### 2. Phone

1. Open the `android` folder in Android Studio.
2. Enable **USB debugging** on your phone and connect it.
3. Press **Run**.
4. Grant DND access and the Bluetooth permissions.
5. Enter the laptop code and switch **Focus** on.
6. If asked, allow the app to run without battery restrictions.

## Troubleshooting

| Problem | What to check |
|---|---|
| Stays on "Looking for your laptop" | Code matches, Bluetooth is on for both, tray status is `Started` |
| DND turns off while you work | Choose a longer delay, or a longer screen timeout on the laptop |
| Focus stops in the background | Set the app's battery usage to **Unrestricted** |
| Doesn't resume after a phone restart | Allow **Auto-start** if your phone has that setting |

## Privacy and security

No data leaves your devices. The laptop code is broadcast openly, so someone nearby could copy it. It prevents accidental matches but is not a security feature.

## Known limitations

- Android only (no iPhone version)
- Windows only
- Some phones restrict background scanning, so DND may react late
- Priority mode still lets through calls and apps you allow in your DND settings

## Download

- [Android app (APK)](https://github.com/Santhosh0130/FocusSync/releases/latest/download/FocusSync.apk)
- [Windows app (ZIP)](https://github.com/Santhosh0130/FocusSync/releases/latest/download/FocusBeacon-win-x64.zip)

## Roadmap ideas

- Pairing by QR code
- Active days and hours
- Choice of DND mode
- Longer focus history

## License

MIT (see `LICENSE`).
