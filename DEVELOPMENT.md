## Device checks still needed

- Repeat with the display on, locked, then after ten minutes asleep. Try a tabletop, a tilted stand and walking with the phone in a pocket. Check a flat lift as well as a tilt.
- With a separate mode already active, flip and lift. Confirm the separate mode stays active. Test calls and alarms using non-critical alerts. Hush sends its own rule state, and the system determines the resulting interruption policy. App status reports detection, not a guarantee that all alerts are muted.
- Pause while active, restart the device with both startup preferences, and check battery use overnight. If the app is force-stopped or loses mode access during a flip, check Android Modes and switch Hush off manually if needed.

## Operation

The foreground service requests about 10 Hz from a wake-up accelerometer when available and otherwise uses the default accelerometer. The proximity sensor reports changes independently. Both use monotonic event time. With Pocket guard on, samples older than the latest proximity transition cannot contribute to placement. A gap over 600 ms restarts the settling timer and preserves an established pocket block.

- With proximity available, activation requires a covered sensor and a steady face-down interval. A shallow approach can take time. A steep covered posture lasting 200 ms or repeated acceleration changes above 0.8 m/s² spanning 600 ms with gaps of at most 400 ms block activation. Uncover for at least 350 ms to clear the block.
- Without a proximity sensor or with Pocket guard disabled, the original gravity and tilt checks apply. A registered sensor that never reports coverage cannot authorize a guarded placement.
- Pickup uses sustained tilt or acceleration for 200 ms, or 350 ms of uncovering with Pocket guard. A short timer handles a level lift even when accelerometer delivery pauses. A covered tilt blocks immediate reactivation. A level lift without proximity may require a tilt.
- Placement wake locks expire after the configured delay plus 1.5 seconds. A further second of cooldown prevents repeated candidates from renewing a lock continuously. A level pickup requests at most 650 ms per far edge. Mode transitions release the lock. Deep sleep may still interrupt delivery. Actual battery cost and sensor timing need device measurements.
- Haptics follow sensor-driven mode changes only. Activation uses two 38 ms pulses separated by 75 ms. Release uses one 22 ms pulse. Off suppresses both. Android can suppress vibration.

These thresholds are heuristics. A horizontal pocket with no observed movement can resemble a tabletop. Test both slow placement and walking followed by sitting with the display locked.

## Build and test

Use Bash, JDK 21, zip, and the Android SDK with platform android-35 and build-tools 35.0.0. Export ANDROID_HOME and run `./build.sh`. It runs detector assertions, compiles resources and Java, creates DEX, aligns and signs the APK under out/, and verifies the signature. D8 uses its supported API 34 bytecode floor. The manifest requires API 35. To test the detector and restart policy, run these from the project root.

    mkdir -p out/tests
    javac -d out/tests app/src/main/java/com/squijello/hush/Flip.java app/src/main/java/com/squijello/hush/Startup.java app/src/main/java/com/squijello/hush/Haptics.java tests/Test.java
    java -ea -cp out/tests com.squijello.hush.Test

Starting with 0.1.3, published builds use the Hush release signing certificate. The SHA-256 fingerprint is `00c7222e36a3cc846ffb27c28286ddbd06887d1fca24638925ce403db09bc65c`.

The default build creates `out/Hush-local.apk` with a separate development key under your home directory. A release build requires both `HUSH_KEY` and `HUSH_PASS_FILE` pointing to files outside the checkout. It fails on a missing key or mismatched certificate. Never commit signing material.

## Layout verification

Home and Settings share a single portrait activity. Android may override the orientation request. Only Settings registers a system back callback. The two screens use the same system bar and cutout insets, a 520 dp width cap and a scrollable viewport. Spare height expands the orbital artwork and spacing.

Run `NavigationTest` with the Android tests described below. Its `screenSizes` test renders both screens in Day and Night at 412 × 840, 360 × 640 and 320 × 480 dp of usable space. The reference captures are `day.png`, `night.png`, `settings-day.png` and `settings-night.png`. The smallest Settings view scrolls to expose the version footer. The tests also check preference persistence, warning visibility, the back button and the callback used by Android Back.

On a phone, check gesture navigation, larger system text and the appearance menu. Confirm that returning from Android’s Do Not Disturb settings preserves the current screen and that the home screen reflects the latest detection state.

## Startup checks

1. Enable detection and allow notifications. Install an update signed by the same key while Hush is in the background. Verify that the Ready notification returns before opening the launcher activity. Repeat with Start after reboot off.
2. On GrapheneOS, enable detection and Start after reboot. Confirm that enabling Hush does not request notification permission. Run the following checks twice using **Settings → Status notification**, once with notifications allowed and the Flip detection channel on, then with app notifications blocked. Confirm the shade follows the setting. Place the phone face down for the configured delay and check that the Hush mode activates. Pick it up and check that Hush releases its mode. Reboot, unlock once and repeat the flip and pickup before opening Hush. Use the mode or haptics to check detection even when the notification is hidden. Repeat with the restart switch off and verify detection stays off.
3. Pause from the notification. Updating or restarting should leave detection paused.
4. If a check fails, inspect the app’s notification channel and background restrictions. Check for a foreground Monitor service with `adb shell dumpsys activity services com.squijello.hush` before opening Hush. Opening the activity can restart the service and hide a missed broadcast.


## Direct Boot

The early receiver and service are Direct Boot aware. The early service only posts a waiting notification and watches for unlock. It checks the unlocked state again after registering the receiver to cover the registration race. Normal boot completion remains a second path. The regular preferences, notification policy and sensor listeners are used after unlock.

The optional Android framework tests in `tests/android/` use JUnit 4.13.2 and Robolectric 4.15.1 with SDK 35, native graphics, the packaged Android resources and the merged manifest. These tests are separate from `build.sh`. They simulate the Android lifecycle and do not measure real broadcast timing or device power management.

To check on a phone, update and open Hush once. Verify both detection and restart are enabled. Reboot with a screen lock, wait at the lock screen, then unlock and check the notification shade before opening Hush. Repeat with an immediate unlock and compare notification timing. No sensors should be registered while waiting for the first unlock.
