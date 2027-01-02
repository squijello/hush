# Hush for Android

One of the things I missed when I moved to GrapheneOS was being able to put my Pixel face down on the table and have it go quiet. I put Hush together so I could do that again without having to reach for the Do Not Disturb tile every time I sat down.

Leave your phone face down for two seconds and you’ll feel two short pulses. Pick it up and Hush switches off its own mode with one pulse. If you already had Do Not Disturb on, it stays on.

[Install](#install) · [First launch](#first-launch) · [Settings](#settings) · [Troubleshooting](#troubleshooting) · [Build from source](DEVELOPMENT.md#build-and-test)

<p align="center">
  <img src="docs/screenshots/day.png" width="320" alt="Hush in Day mode, showing Enable Hush">
  &nbsp;
  <img src="docs/screenshots/night.png" width="320" alt="Hush in Night mode, showing Enable Hush">
</p>

*Day and Night shown with simulated sensor and permission states. These screenshots use the Android app’s actual views, rendered with Robolectric.*

## Install

Hush is a native Android app designed for the Pixel 8 Pro running GrapheneOS. It requires Android 15 or newer and an accelerometer. Sensor behaviour can vary between devices, especially while the screen is off.

[Download Hush 1.0.7](https://github.com/squijello/hush/releases/download/v1.0.7/Hush-1.0.7.apk) · [Release notes and checksum](https://github.com/squijello/hush/releases/tag/v1.0.7)

For automatic updates, add `https://github.com/squijello/hush` to Obtainium. Leave prereleases off for stable builds. The package name is `com.squijello.hush`.

**Upgrading from 0.1.3, 1.0.0, 1.0.1, 1.0.2, 1.0.3 or 1.0.4** works in place with the same signing certificate. Your preferences carry over.

**Moving from 0.1.1 or 0.1.2** requires a one-time reinstall because the release signing key changed in 0.1.3. Pause Hush, note your preferences, uninstall the older build, then install the new APK and grant access again. Uninstalling clears app settings. See [the signing fingerprint](DEVELOPMENT.md#build-and-test).

## First launch

1. Open Hush and grant it Do Not Disturb access. On GrapheneOS, leave the Sensors permission enabled.
2. Return to Hush and tap **Enable Hush**. Hush won’t ask for notification permission. To show the **Pause** shortcut, open **Settings → Status notification** and allow notifications.
3. Open **Settings → Do Not Disturb** in Hush to review the calls, messages and alarms Android will allow through.
4. Put the phone face down on a flat surface. Check that the Hush mode appears in Android, then lift the phone and check that it clears.

## Settings

Tap the cog at the bottom centre of the home screen to open **Settings**. Changes are saved as you make them. Use the back arrow or Android’s back gesture to return. Permission prompts and operational warnings stay on the home screen.

<p align="center">
  <img src="docs/screenshots/settings-day.png" width="320" alt="Hush Settings in Day mode">
  &nbsp;
  <img src="docs/screenshots/settings-night.png" width="320" alt="Hush Settings in Night mode">
</p>

To change the theme, open **Settings → Appearance** and select a theme. **System** follows Android’s light and dark settings. Choose **Day** or **Night** to keep Hush in one theme. Your choice is saved on the device.

| Setting | What it does |
| --- | --- |
| Activation delay | Choose how long the phone has to stay face down. The options are 1, 2, 3 and 5 seconds. |
| Haptics | Choose soft or firm feedback, or turn vibration off. Two pulses indicate activation and one indicates release. Android may suppress vibration in some modes. |
| Pocket guard | Helps prevent accidental activation. Uses proximity and motion history when proximity is available. |
| Start after reboot | When enabled, Hush can show a waiting notification during boot and resume detection after the first unlock. |
| Status notification | Opens Android’s notification controls for Hush. Hiding the notification removes the shade shortcut. Detection and pickup still use the same foreground service. |

## Privacy

Hush processes motion and proximity readings on your phone. It has no internet permission, account, analytics or Google Play services dependency. A foreground service runs while detection is enabled. For Direct Boot, Hush keeps only a restart flag in device-protected storage. Your other preferences and mode ID stay in credential-protected storage. You can pause it from the app or notification.

## Troubleshooting

**Hush switches on in a pocket.** Pocket guard looks for upright insertion and repeated movement while the proximity sensor is covered. If monitoring starts with the phone already flat and still in a pocket, it can look exactly like a tabletop. Try a longer activation delay for brief movements.


**I only see the Hush notification after opening the app.** With detection enabled, Hush should resume after an app update. For a reboot, turn on **Start after reboot** and unlock the phone once. To see the notification, allow Hush notifications and enable the **Flip detection** channel. In Android’s app info for Hush, check **App battery usage** and allow background usage. A restricted app can miss the boot broadcast. If you force-stop Hush, open it again to resume. Pausing Hush intentionally leaves it paused across both updates and reboots.

**Nothing happens when I flip the phone.** Check Sensors and Do Not Disturb access. Try a flat, opaque surface. If Pocket guard has detected a pocket, uncover the sensor for half a second before placing the phone face down again. If your case holds the proximity sensor too far from the table, try turning off Pocket guard. This can increase accidental activations.

**The phone stays quiet when I pick it up.** Tilt it slightly. A level lift can be hard to detect without proximity readings. Check Android’s Modes screen for another active mode or schedule. If Hush was force-stopped while active, you may need to switch its mode off manually.

**It works with the screen on but misses a flip while locked.** Some devices suspend sensor delivery during deep sleep. If you [open an issue](https://github.com/squijello/hush/issues), please include your device, Android version, how long the screen was off and whether Pocket guard was enabled.

Hush is an independent project developed with AI assistance. It’s unaffiliated with Google and GrapheneOS.

## Licence

Hush and its original artwork are distributed under [`GPL-3.0-only`](LICENSE).
