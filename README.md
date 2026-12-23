# Budscope

Control media volume and playback by tapping your Ozlo Sleepbuds 2. Budscope is an unofficial Android app that recognizes taps from the motion sensors in both buds.

**[Download Budscope 0.1 for Android](probe/out/Budscope.apk?raw=true)** · 797 KiB · Android 13 or later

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

Tap an action under **Controls** to change it, assign play/pause, or turn it off. Leave **Tuning** at zero to start. Each bud already has its own defaults. Tap **Stop** when finished.

## Before you try it

This is an experimental, debug-signed build. It includes developer test commands. For diagnostics, turn on **Log**, then **Raw data**. This shows packet previews in the app and writes full motion packets to Android Logcat under `BudTaps`, including while the app is in the background. Turning either switch off stops recording new packets and clears the in-app raw buffer. Raw data starts off on a fresh launch. It requests no internet permission. Keep diagnostic logs private.

Movement can trigger unintended actions, and the sensor stream uses battery. Test while awake first. Compatibility with Ozlo alarms and sleep tracking hasn't been verified. Budscope is independent of Ozlo.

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
