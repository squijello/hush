# Hush for Android

One of the things I missed when I moved to GrapheneOS was being able to put my Pixel face down on the table and have it go quiet. I put Hush together so I could do that again without having to reach for the Do Not Disturb tile every time I sat down.

Leave your phone face down for two seconds and you’ll feel a short pulse. Pick it up and Hush switches off its own mode. If you already had Do Not Disturb on, it stays on.

[Install](#install) · [First launch](#first-launch) · [Settings](#settings) · [Troubleshooting](#troubleshooting) · [Build from source](DEVELOPMENT.md#build-and-test)

<p align="center">
  <img src="docs/screenshots/day.png" width="320" alt="Hush in Day mode, ready to flip">
  &nbsp;
  <img src="docs/screenshots/night.png" width="320" alt="Hush in Night mode, ready to flip">
</p>

*Day and Night shown with simulated sensor and permission states. These screenshots use the Android app’s actual views, rendered with Robolectric.*

## Install

Hush is a native Android app designed for the Pixel 8 Pro running GrapheneOS. It requires Android 15 or newer and an accelerometer. Sensor behaviour can vary between devices, especially while the screen is off.

Download the APK from [Releases](https://github.com/squijello/hush/releases). In Obtainium, enable prereleases to receive alpha builds. The package name is `com.squijello.hush`. The current build is an alpha.

**Moving from 0.1.1 or 0.1.2** requires a one-time reinstall because 0.1.3 uses a new release signing key. Pause Hush, note your preferences, uninstall the older build, then install the new APK and grant access again. Uninstalling clears app settings. See [the signing fingerprint](DEVELOPMENT.md#build-and-test).

## First launch

1. Open Hush and grant it Do Not Disturb access. On GrapheneOS, leave the Sensors permission enabled.
2. Return to Hush and tap **Enable Hush**. Allow notifications if you’d like a **Pause** shortcut in the notification shade.
3. Open **Do Not Disturb** in Hush to review the calls, messages and alarms Android will allow through.
4. Put the phone face down on a flat surface. Check that the Hush mode appears in Android, then lift the phone and check that it clears.

## Settings

Tap the appearance button beside the status in the top right. **System** follows Android’s light and dark settings. Choose **Day** or **Night** to keep Hush in one theme. Your choice is saved on the device.

| Setting | What it does |
| --- | --- |
| Activation delay | Choose how long the phone has to stay face down. The options are 1, 2, 3 and 5 seconds. |
| Haptics | Choose a soft or firm pulse, or turn vibration off. Android may suppress vibration in some modes. |
| Pocket guard | If a proximity sensor is available, require it to be covered before activating Hush. |
| Start after reboot | When enabled, Hush can show a waiting notification during boot and resume detection after the first unlock. |

## Privacy

Hush processes motion and proximity readings on your phone. It has no internet permission, account, analytics or Google Play services dependency. A foreground service runs while detection is enabled. For Direct Boot, Hush keeps a restart flag and a short local startup report in device-protected storage. The report contains startup events and elapsed times, with no sensor readings. Your other preferences and mode ID stay in credential-protected storage. You can pause it from the app or notification.

## Troubleshooting

**I only see the Hush notification after opening the app.** With detection enabled, Hush should resume after an app update. For a reboot, turn on **Start after reboot** and unlock the phone once. Check that notifications are allowed. In Android’s app info for Hush, check **App battery usage** and allow background usage. A restricted app can miss the boot broadcast. If you force-stop Hush, open it again to resume. Pausing Hush intentionally leaves it paused across both updates and reboots.

Tap **Startup report** at the bottom of Hush. The times are seconds since restart. Look above the first “App opened” line.

- “Detection ready · boot” means the service reached sensor registration before you opened Hush. Check notification settings if the card was missing.
- “Waiting for first unlock” means Hush received the early boot signal and was waiting for Android to unlock storage.
- “Request failed” or “Start failed” identifies the stage and exception type.
- If “App opened” is first, Hush had recorded no earlier startup activity for this boot. Include the report and your Android build in any issue.

**Nothing happens when I flip the phone.** Check Sensors and Do Not Disturb access. Try a flat, opaque surface. If your case holds the proximity sensor too far from the table, try turning off Pocket guard. This can increase accidental activations.

**The phone stays quiet when I pick it up.** Tilt it slightly. A level lift can be hard to detect without proximity readings. Check Android’s Modes screen for another active mode or schedule. If Hush was force-stopped while active, you may need to switch its mode off manually.

**It works with the screen on but misses a flip while locked.** Some devices suspend sensor delivery during deep sleep. If you [open an issue](https://github.com/squijello/hush/issues), please include your device, Android version, how long the screen was off and whether Pocket guard was enabled.

Hush is an independent project developed with AI assistance. It’s unaffiliated with Google and GrapheneOS.

## Licence

Hush and its original artwork are distributed under [`GPL-3.0-only`](LICENSE).
