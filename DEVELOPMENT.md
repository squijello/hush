## Device checks still needed

- Repeat with the display on, locked, then after ten minutes asleep. Try a tabletop, a tilted stand and walking with the phone in a pocket. Check a flat lift as well as a tilt.
- With a separate mode already active, flip and lift. Confirm the separate mode stays active. Test calls and alarms using non-critical alerts. Hush sends its own rule state, and the system determines the resulting interruption policy. App status reports detection, not a guarantee that all alerts are muted.
- Pause while active, restart the device with both startup preferences, and check battery use overnight. If the app is force-stopped or loses mode access during a flip, check Android Modes and switch Hush off manually if needed.

## Operation

The foreground service prefers a wake-up accelerometer and otherwise uses the default accelerometer. It requests roughly 10 Hz. A near proximity event or candidate flip briefly holds the CPU awake. Deep sleep may still interrupt delivery. No continuous wake lock. The detector requires near-horizontal gravity and a stable delay. Pickup uses sustained tilt or acceleration, or uncovering the proximity sensor with Pocket guard enabled. Without proximity a perfectly level lift may require tilting the phone. The reboot receiver starts after unlock when enabled. Existing schedules remain managed by Android.

## Build and test

Use Bash, JDK 21, zip, and the Android SDK with platform android-35 and build-tools 35.0.0. Export ANDROID_HOME and run `./build.sh`. It runs detector assertions, compiles resources and Java, creates DEX, aligns and signs the APK under out/, and verifies the signature. D8 uses its supported API 34 bytecode floor. The manifest requires API 35. To test just the detector, run these from the project root.

    mkdir -p out/tests
    javac -d out/tests app/src/main/java/com/squijello/hush/Flip.java tests/Test.java
    java -ea -cp out/tests com.squijello.hush.Test

The supplied APK uses a temporary alpha signing key. No private key is included. Local builds create a separate development key at ~/.hush-alpha.jks using the standard debug password. Keep it for your own subsequent test builds. Switching keys requires uninstalling the other build, which clears preferences. Pause Hush first. Use a dedicated protected release key before distributing updates.

## 0.1.1 layout verification

The viewport excludes system bars and cutouts. Vertical weights distribute extra height to the moon and gaps while retaining a 72 dp minimum illustration and 48 dp or larger choice targets. In portrait, check that the footer is visible without scrolling at default text size. Test setup, paused and enabled states. With enlarged text or a short window, confirm every control remains reachable by scrolling. These visual checks require a device.
