# Budscope

Control media volume and playback by tapping your Ozlo Sleepbuds 2. Budscope is an unofficial Android app that recognizes taps from the motion sensors in both buds.

**[Download Budscope 0.1 for Android](probe/out/Budscope.apk?raw=true)** · 805 KiB · Android 13 or later

If GitHub shows the APK file page, choose **Download raw file**. No computer or developer tools are needed to try it.

## Try it

1. Pair your Sleepbuds 2 with the phone. The app looks for a paired device named `Ozlo Sleepbuds 2`.
2. Open the downloaded APK and follow Android’s installation prompts. If prompted, allow installs from the browser or file manager you used. You can turn that permission off again afterward.
3. Put both buds in, keep the case nearby, and open Budscope. Allow **Nearby devices** and notifications when prompted.
4. Tap **Start** and wait for **Listening for taps**. Start audio at a comfortable volume and try a double tap on the left bud.

| Gesture | Left bud | Right bud |
| --- | --- | --- |
| Double tap | Volume down | Volume up |
| Triple tap | Previous track | Next track |

Tap an action under **Controls** to change it, assign play/pause, or turn it off. Tap **Stop** when finished. Budscope also stops by itself 5 minutes after both buds go in the case and start charging. It keeps running while you lie still.

Turn on **Start when buds come out of the case** to skip opening the app. Budscope then starts when the buds connect to the phone. If you tap **Stop**, it stays off until the next time they connect. After a force stop in Android's settings, open Budscope once so it can start by itself again.

The notification shows whether Budscope is listening. Taps only show in the app.

Turn on **Tap sound** to hear when a gesture counts: one soft click for a double tap, two for a triple. It means Budscope read the taps and sent the action, even if the music app had nothing to do, such as at the end of a playlist. It comes about 1 to 2 seconds after the last tap, because the buds send motion once a second.

**Tuning** has three slots, 1 to 3, and changes are saved to the one you pick. Each starts at the default, with every slider in the middle and the same settings for both buds. **Reset to default** puts the chosen slot back. **Sensitivity** is the softest first tap that counts, in mg (thousandths of a g, not milligrams). **Later taps** is how strong the second and third taps must be, as a share of the strongest so far.

## Before you try it

This experimental, debug-signed build includes developer test commands. Budscope requests no internet permission.

Budscope does a good job of distinguishing intentional taps from natural movement, though accidental triggers are still possible. In my own overnight testing, I haven't noticed any significant impact on battery life. I recommend trying it while awake first. Compatibility with Ozlo alarms and sleep tracking hasn't been verified.

Budscope is an independent project and is not affiliated with Ozlo.

## Logging and diagnostics

Both switches start off on a fresh launch. Tap detection works the same in every mode.

| Setting | In the app | Android Logcat |
| --- | --- | --- |
| Log off | Log panel hidden | Service events only |
| Log on | Connections, taps, skipped gestures and actions | Service events only |
| Log and Raw data on | Events and packet previews | Events and full motion packets under `BudTaps` |

Budscope also saves the log to a file in its private storage, whether **Log** is on or not. It holds times, connections, battery levels, taps and actions, but no motion data. Entries older than 7 days are deleted when Budscope starts, and uninstalling deletes the file. The app shows the last 200 lines. To read all of it with ADB, run

```sh
adb shell run-as local.budscope cat files/log.txt
```

To record a test, turn on **Log**, then **Raw data**. Logging can continue while Budscope is in the background. With ADB connected, run this command and press Ctrl+C when finished.

```sh
adb logcat -b main -v time -T 1 BudTaps:V '*:S' > recording.txt
```

**Turn off either switch after the test** to stop new raw logs and clear the in-app packet history. Turning off **Log** also resets **Raw data**, so reopening the log won't resume packet recording. Existing Logcat entries and saved recordings remain. Keep them private.

## Build and test

The included [build script](probe/build.sh) uses Bash, Kotlin via asdf, JDK 17, zip, Android SDK Platform 36, Build Tools 36.0.0, and a local debug key at `~/.android/debug.keystore`. Set `ANDROID_HOME` if your SDK is outside `~/Android/Sdk`.

```sh
bash probe/build.sh
adb install -r probe/out/Budscope.apk
```

Building replaces the tracked APK in your checkout. Android requires the same signing key for an in-place update. Uninstalling an existing build to switch keys clears its saved settings.

Run the offline frame tests with `python3 -m unittest test_case_frames`. To replay your own BudTaps log through the [detector](probe/TapDetector.kt), run

```sh
kotlinc probe/TapDetector.kt probe/test/Replay.kt -include-runtime -d probe/out/replay.jar
java -jar probe/out/replay.jar /path/to/recording.txt
```

## Research notes

[Findings](FINDINGS.md) covers the Bluetooth protocol, tap detection, and test results. [Open questions](TODO.md) include overnight use and battery impact. The original recordings, third-party binaries, and decoded files referenced in the notes stay local. The full scoring suite requires those private recordings.

## How it was made

Developed with Claude Code and OpenAI Codex.
