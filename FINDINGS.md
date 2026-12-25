# Ozlo Sleepbuds 2 · tap controls on Android

These are dated working notes, newest first. Each describes what was known at the time, and later notes replace earlier ones. See the [README](README.md) for installation and current controls. Links to local evidence, extracted files, and research tools are retained for the original workspace. Those files are excluded from Git.

## Where things stand (Dec 25)

* **Works without the Ozlo app.** Budscope subscribes to bb6c, c22e and c346, sends the greeting, then turns on both motion sensors at 40 ms (25 readings a second).
* **Default gestures:** double-tap for volume down (left) or up (right), triple-tap for previous (left) or next (right). They can be changed in the app.
* **Detection:** counts pushes in one direction per bud. Both buds use the same strengths and rules by default, and only the direction differs. The default gets 37 of 40 and 36 of 40 on two counted tests, and 90 of 98 on the older scored recordings. All taps came from one person.
* **Tuning:** three saved slots, each starting at the default.
* **Stopping:** the sensors go off 3 s after both buds are docked, and the app stops 5 minutes later. It never stops by itself for lack of movement or data.
* **Motion logging:** full motion packets reach Logcat only while **Log** and **Raw data** are on. Turn both on before recording a test.

Open checks are in [TODO.md](TODO.md).

## Even default and saved slots (Dec 25, 12:30)

Until now each bud had its own strengths and extra rules, fitted to the older recordings. They are now settings (`Feel` in `probe/TapDetector.kt`), and the old numbers replay all 36 recordings exactly as before. The new default is the same for both buds: 24 mg for the first push, later pushes at least 25% of the strongest movement so far in the gesture, 11 readings for the resting level, no extra rules. It was the best even setting tried.

Two counted tests, baseline-1 (11:47) and baseline-2 (12:11, buds taken out and put back in between): 10 doubles and 10 triples per bud, then singles and moving about.

| Setting | baseline-1 | baseline-2 | Older 98 |
| --- | --- | --- | --- |
| Before (fitted to older recordings) | 35 | 36 | 93 |
| Default | 37 | 36 | 90 |
| Default, right later taps at 33% | 37 | 36 | 91 |
| Fitted to baseline-1 only | 40 | 32 | 75 |

The fit to one session turned the left direction by 30° and raised sensitivity. In baseline-2 it got 4 of 10 left doubles, three of them read as triples. **Don't tune to a single session.** The buds probably sit a little differently each time. The 33% setting was chosen partly from the older recordings and isn't shown to be better in the new tests.

With the 33% setting, baseline-2 missed two left doubles (one too soft, one strong and unexplained) and read one left and one right triple as doubles. The head moved right after both. No single caused an action. One false left volume down came during the moving part. In the default, 3 of 24 older right doubles read as triples.

## Full night (Dec 25)

The version from Dec 24 ran from 03:22 to 10:40 without stopping for stillness, then stopped by itself 5 minutes after docking. From 03:44 to 10:31 no gesture was acted on or skipped. A right volume up at 03:44:17 may have been accidental. At 09:09 both buds showed 0% and sent nothing for about 4 minutes, then recovered without help. Battery went from 98/100 to 49/51 in about 7 h 10 min, 6.8% an hour.

## Case tests (Dec 24, 10:30 to 10:55)

With the current version and the buds at 64 to 68%, all three dockings were recognized (10:32:08, 10:38:23, 10:38:53). At 10:38:31 the buds were taken back out, 8 s after the case message, and motion data was back 1.6 s later. After the first and third dockings the user tapped **Stop** within 5 s. Both ended with "sensors off", and the case acknowledged the last off command (status 0).

In a fourth test the buds (74 and 75%) were left in the case. Docking was recognized at 10:49:24, the BLE link closed at 10:49:58, and the app stopped by itself at 10:54:28 with "sensors off". Not covered: nearly full buds.

## Stopped while worn (Dec 24)

Budscope stopped at 02:48:56 and 09:28:40 with "buds weren't in" while the user was wearing the buds and lying still. Android's log shows the phone closed the BLE link both times, and audio stayed connected. No missing-data message was logged before either stop, so motion data was still arriving, under 3 mg for 5 minutes. The rule below (Dec 23, 10:50) was based on short, awake recordings and was wrong. It is removed, as is the stop for missing data: only both charging flags stop the app now.

Battery with sensors off: 96/96 at 02:43 to 54/55 at 09:12, about 6.5% an hour, close to the 6.4% with sensors on the night before. Audio use wasn't compared, so this only suggests that the sensors use little.

## Accidental movement test (Dec 23, 15:40)

During a nose-blowing test, the user reported no response. The app logged no actions and replay agreed. Replaying the same session with both cross-bud movement checks disabled produced four doubles and one triple. The session included other movement, so individual events cannot be attributed to nose blowing. The original accidental volume increase was not reproduced.

## Left doubles read as triples (Dec 23, 14:08)

[left-length-1](evidence/left-length-1.txt): 10 of 10 left triples right. Some doubles acted as triples because the spring back after the second push was counted. A third left push that is weaker than the second, comes within 5 readings (SOON) of it, and sooner than the second came after the first, is now dropped. On the 11 clearest doubles in this recording: 9 right before, 11 after. The older score stays 93 of 98. Ignoring the spring back for longer after every push was worse (86 of 98).

## Left triples read as doubles (Dec 23, 14:01)

Turning the left direction to side -20, up +10 read 63 of 70 left gestures from this afternoon right instead of 54, but older recordings fell from 93 to 83 of 98, and it caused a false double while adjusting ([left-volume-1](evidence/left-volume-1.txt), 14:00:53). The user reset it. The best direction changes between sessions.

Instead, a left double whose strong movement (75 or more between readings) lasts 12 readings or longer is now read as a triple. None of 50 counted left doubles last that long. A cutoff of 11 breaks several. It adds no actions, and only turns some doubles into triples. Fixes 3 of 4 triples known to be read as doubles this afternoon. Not used on the right, where it changed gestures while adjusting and a counted double.

## Left triples thrown out for too many bumps (Dec 23, 13:48)

[left-missed-3](evidence/left-missed-3.txt): 2 of about 6 left triples registered. Two had 4 and 5 bumps, because the bud wobbled between taps. Up to 5 bumps on the left now count as a triple if movement before and after stays under 25. This adds those two and changes no other action in any recording. The other two (13:48:12, 13:48:33) had a middle tap that barely pushed the usual way. Reading long two-push gestures as triples caught them but broke a real double, so it was left out. The right bud ignored all adjusting in this recording.

## Adjusting the right bud changed the volume (Dec 23, 13:43)

[right-adjust-1](evidence/right-adjust-1.txt): three false doubles, 13:43:33 to 13:43:43. Movement around them stayed under the limits. Fingers settling the bud pushed for 3 to 6 readings each time, a tap for 1 or 2. A right group averaging SLOW (3) or more readings above half strength is now ignored and starts the 5 s pause. This removes all three and changes no other action in any recording. The same rule on the left lost real taps, so it is right only.

## Fair check of the installed version (Dec 23, 13:29)

[official-1](evidence/official-1.txt), one press direction, usual tuning, nothing changed beforehand. Counts assume 10 of each, and 11 right doubles were made. Left doubles 9/10, left triples 9/10, right doubles 11/11, right triples 9/10: 38 of 41. Singles that did nothing: left 3/5, right 5/5. No action while adjusting either bud.

Misses: a left double at 13:30:12 read as a triple (cause not confirmed). A left triple (13:30:49) and a right triple (13:31:53) read as doubles, because the first tap pushed the bud the other way. Two left singles (13:32:34, 13:32:38) read as doubles, because the wobble after the press counted. Keep this recording for checking, not tuning.

## Tuning screen (Dec 23, 13:13)

`probe/Tuning.kt`: sensitivity and two direction angles per bud, saved by `Controls`, applied by `TapDetector.tune`. With all at 0, 27 recordings replay the same as before. Replay and Score take `-Dleft=sense,side,up` and `-Dright=`. Streamed audio stopped reaching the buds around 13:18 while the phone kept sending, and came back later. Cause unknown.

## Second press direction for the left bud: tried and removed (Dec 23, 12:53)

In [left-missed-2](evidence/left-missed-2.txt) five left gestures in a row (12:34:42 to 12:35:02, probably triples) were missed because some presses moved the bud another way. Also counting (0.21, 0.79, 0.57) at 0.4 strength, with the smallest press at 21, read all five as triples on replay. In the live test, [second-direction-1](evidence/second-direction-1.txt), it got 8 of 10 doubles and 10 of 10 triples, the same as one direction replayed on that recording, but adjusting caused a false triple (12:56:24). Removed. The two missed doubles had a second tap too weak next to the first.

## Spring back counted as a third tap (Dec 23, 12:30)

[left-triple-2](evidence/left-triple-2.txt): the left double at 12:30:55 acted as a triple. Its second push built up over two readings (32, then 106), so the 5 ignored readings ended just before the spring back (32). They are now counted from the peak when the second reading is stronger. Score stays 93 of 98, one more single is right, and still no false actions while adjusting.

## 20 ms is accepted but changes nothing (Dec 23, 12:24)

[rate20-1](evidence/rate20-1.txt), run with `probe/Rate.kt` (`--es trial rate20`). The case stored `0014` for both motion sensors and read it back, and the connection held. Data still came at 25.1 (left) and 25.0 (right) readings a second, one packet of 25 a second, the same as the 40 ms comparison right after (25.2 and 25.5). This fits the advertised list, which has only 40 ms. The original table was written back and confirmed. 10 and 80 ms were not tried.

## Counting the push, not the bumps (Dec 23, 12:00)

Many taps were missed at 11:28 ([missed-1](evidence/missed-1.txt)). [labelled-2](evidence/labelled-2.txt) is a counted test: from 11:31:55, 10 left doubles, 10 left triples, 10 right doubles, 10 right triples, 5 left and 5 right singles, then adjusting both from 11:36:50. The old detector got 30 of the 40 doubles and triples. Taps were softer and faster than the night before (about 0.24 s apart, was 0.3), so the bud springing back from one tap overlapped the next.

A tap has a direction. The push is a sharp jump along (0.16, -0.97, -0.17) on the left bud and along +x on the right. The spring back mostly goes the other way. The detector now counts pushes: at least 24 mg (left) or 36 mg (right) from the median of the last 11 or 9 readings, reached within two readings, and at least 0.25 or 0.45 of the strongest push in the group. The next 5 readings are ignored. A group needs one hit of 90 mg, gaps up to 0.46 s, and 3 times the other bud's movement. The stillness limits are now 50 before and 50 after. The old bump, rebound and width rules are gone.

Score on 98 counted gestures from four sessions ([labels](evidence/labels.txt), run `test/Score.kt`): 88 before, 93 now. labelled-2: 30 of 40 before, 37 now. False actions in the adjusting and movement stretches: 1 before, 0 now. These recordings were also used for tuning, so expect a bit less in use. Not tuned on: missed-1 (all doubles) goes from 13 to 17, taps-live-4 reads all 7 left triples. In double-as-triple-1 three faint right groups from the night before no longer register.

## Left doubles missed (Dec 23, 11:24)

[double-left-1](evidence/double-left-1.txt): four left doubles rejected. 11:23:52 was a near miss (33 after, limit 32) and started the 5 s wait, which blocked a clean one at 11:23:57. At 11:24:29 and 11:25:20 the hand arriving added two bumps, making four. Changes: limit after a tap is 34; only clear movement starts the wait (over 40 before or 60 after); in a group of four, leading bumps under 0.7 of the strongest are dropped. Three of the four now register. The 11:25:20 one doesn't, because one lead-in bump was nearly as strong as the taps.

## What happens in the case (Dec 23, 10:47)

Both buds stop sending motion as soon as they're docked. The battery message on c22e (`0002020306` + three levels) ends in three charging flags: case, left, right. Worn: 000000 in every message seen. Each bud's flag went to 01 as it was docked (left 10:47:22, right 10:47:23). The case dropped the connection 32 s after that and didn't answer three direct reconnects (147), so it sleeps. Budscope now writes OFF 3 s after both flags are set, stops 5 minutes later, and turns the sensors back on if a flag clears first. Not known: whether a full bud still shows as charging. If not, the 5-minute rule applies and OFF may not reach the case. Events: [case-1](evidence/case-1-events.txt).

Adjusting again (10:44, [adjusting-4](evidence/adjusting-4.txt)): 12 of 13 bursts blocked, one left volume down got through with 38 mg before it. Real taps reach 37, so the limit of 40 stays.

## Left triples missed (Dec 23, 10:40)

[triple-left-1](evidence/triple-left-1.txt), three left triples. The first was skipped because the head moved just after it (38 mg, limit 32). Both buds moved, so that is now allowed: up to 60 mg when the bud was calm before (25) and the other bud moves at least 0.7 times as much. In replay it restores this one and three right-bud groups in adjusting-3 (unlabelled), and changes nothing else. The second read as a double because the first tap peaked at 51 mg (cutoff 55). Lowering the cutoff to 45 turned labelled doubles into triples, so it stays.

## False "previous" while adjusting, and spotting buds that are out (Dec 23, 10:50)

Log of the first night: [night-1](evidence/night-1.txt) (no raw motion kept). False left previous at 10:01:14 (3.2 s after a skipped movement) and 10:08:02 (four bumps, start of a long adjusting spell). Two new rules: more than 3 bumps is ignored, and a bud is ignored for 5 s after it was being moved. By the logged times both would be blocked, and so would the 10:08:08 volume down, but not the 10:01:17 one. In replay labelled-1 keeps all 65 actions. Cost: three calm four-bump groups in pillow-1 and a five-bump one in tap-recording-2 no longer act.

Movement per packet (RMS jolt): in the ears both buds are never under 3 mg for more than about 5 s, pillow included. Both sat under 1.5 mg for over 120 s in adjusting-1 at 01:41:58, apparently out of the ears. Auto stop uses 5 minutes under 3 mg or silent.

Battery overnight with sensors on: 98/98 at 03:46 to 57/59 at 10:07, about 6.4% an hour.

## Double-taps read as triples (Dec 23, 02:55)

[double-as-triple-1](evidence/double-as-triple-1.txt): left doubles at 02:48:36 (user confirmed) and probably 02:48:05 went to previous track. A soft touch before the second hit made that tap start early, so its fading tail (191 then 72) fell outside the 0.22 s rebound window and counted as a third tap. A bump under half the last one's size is now also ignored when its peak is within 0.18 s of the last peak. Both now replay as doubles and labelled-1 is still 32 of 32. It also turns three quadruples (two in adjusting-1, one in pillow-1) into triples. One unlabelled left double in adjusting-3 (01:56:45) no longer registers.

## Pillow test (Dec 23, 02:22)

[pillow-1](evidence/pillow-1.txt): the bud angles show lying down from about 02:20:05 to 02:21:40, on the back and both sides, with several rolls. Movement triggered nothing. Six actions in or just after that time are all clean one-sided taps, including left taps with the right ear in the pillow. No right-bud taps with the left ear in the pillow were seen. This was about 95 s, not a night.

The limit on movement after a tap is now 45 mg when the bud was very still before it (10 or less), otherwise still 32. In replay this restores one likely real tap each in adjusting-3, labelled-1 and pillow-1 and lets no new false one through.

## Counted test and rebounds (Dec 23, 02:20)

[labelled-1](evidence/labelled-1.txt) has a counted sequence from 02:10:12: 8 left doubles, 8 left triples, 8 right doubles, 8 right triples, 5 left singles, 5 right singles, then 30 s of ordinary movement. All 32 doubles and triples were right and the movement triggered nothing. 4 of 10 singles acted as doubles, because one tap can bounce about 0.2 s later. The detector now ignores a bump that starts within 0.22 s of the last one and is under half its size. In replay that stops 2 of the 4 and turns the three quadruples in this log into triples, with no labelled gesture lost in any recording. The other two singles have bounces too strong to tell from a second tap. Two quadruples remain in adjusting-1/2; 3 to 5 bumps still count as a triple, so they act correctly.

## Adjusting a bud vs tapping it (Dec 23, 01:55)

Adjusting a bud set off actions ([adjusting-1](evidence/adjusting-1.txt), unlabelled; [adjusting-2](evidence/adjusting-2.txt), adjusting 51:08 to 51:50, then 12 real taps from 51:57). The detector now also needs the bud to be nearly still around a group: at most 40 mg RMS in the second before and 32 mg in the quarter second after. Real taps reached 37 and 28. In replay all 90 groups in the six tap recordings and the 12 taps in adjusting-2 are kept, and all 7 false actions in adjusting-2 are dropped. In adjusting-1, all 11 false actions after 47:35 are dropped too, but some by a small margin (33/37 and 38/36). It adds no delay. The limits were set on these same recordings. Tapping within a second of moving the bud is ignored on purpose. Skipped groups show in the app's log.

## The Ozlo app is no longer needed (Dec 23, 01:20)

The case sends nothing on bb6c or c22e until the phone has also subscribed to **c346**, the second message channel. Earlier notes below that say the Ozlo app must be connected are out of date: it makes that subscription at startup, and Budscope didn't.

[solo-1.txt](evidence/solo-1.txt) shows it with the Ozlo app force-stopped. The baseline and the MTU/priority step gave no replies and no motion. Replies started 4 ms after the c346 subscription. The tap service then streamed both buds with only that step added, so MTU, priority, device reads and clock setting aren't needed. Nothing is written to c346, which the Ozlo app also uses for firmware updates. The test is [Solo.kt](probe/Solo.kt), run with `--es trial solo`.

Writing ON right after OFF can leave a bud off. The service now waits 2.5 s between them. Of three cold starts after that, two were clean and one lost the right bud until the automatic restart about 14 s after launch.

## Double and triple taps · 23 December 2026

*Older version. The bump rules here were replaced at 12:00 by counting pushes, and left triple-tap is now previous by default.*

Controls at this point: double-tap left/right for volume down/up (one step), triple-tap left for play/pause and right for next track. This replaces the double-tap mapping described below.

[tapcount2.py](tapcount2.py) is the prototype and [TapDetector.kt](probe/TapDetector.kt) the app version. They agree on all three recordings. On [the 20-group recording](evidence/tap-recording-2.txt) (5 doubles and 5 triples per bud) 19 are counted correctly. One left triple reads as a double because its third bump is barely visible. The detector was tuned on these recordings. It misses two of six softer doubles in tap-recording-1. Replay delay is 0.7 to 2.0 s after the last tap.

**Later update:** after [a live session](evidence/taps-live-2.txt) the rule was loosened for light taps. Bumps from 55 mg count if they are at least twice the other bud's movement and the group has one of at least 90 mg. Bumps up to 14 samples wide are allowed. In replay the app now matches 31 of 32 labelled groups in the first three recordings with no extras. The counts above are for the older rule. These are the recordings it was tuned on. In the live session's left miss at 159 s only one clear tap shows in the data.

**Third rule, after [another live session](evidence/taps-live-3.txt):** two left triples had read as doubles because a soft first tap merged into the second. Bumps now merge only when both their starts and their peaks are within 0.18 s. 3 to 5 bumps count as a triple. In replay all five recordings keep their doubles, both misreads become triples, and 31 of 32 labelled groups still match. The exception is the left triple at 51 s in tap-recording-2. The left group at 35 s in taps-live-2 changes from double to triple, and its true count is unknown.

The left bud once stopped streaming when the table was rewritten without switching off first. Writing zeros and then 40 brought it back. The service now does this by itself, up to three times in a row.

## Working tap controls · 00:42 on 23 December 2026

*Older version. The gestures have changed and the Ozlo app is no longer needed.*

**Budscope now runs a background service: left double-tap is play/pause, right double-tap is next track.** The tester reports it working on live taps with music. Code: [TapService.kt](probe/TapService.kt), [TapDetector.kt](probe/TapDetector.kt). `probe/test/Replay.kt` replays a saved log through the same detector. It finds 6 of 6 double-taps with no extras in [the recording it was tuned on](evidence/tap-recording-1.txt). [Live log](evidence/taps-live-1.txt).

Limits: the Ozlo app must be connected, both buds must be streaming, and delay is roughly 0.2 to 1.2 s in replay. Sleep positions, battery use and long sessions are untested. Stopping normally writes zeros to the sensor table. Force-closing does not.

## LIVE ACCELEROMETER DATA · 00:35 on 23 December 2026

*Step 1 is out of date. The missing piece was the c346 subscription, found at 01:20.*

**The left bud streams accelerometer samples to a third-party Android app.** Steps that worked:

1. The Ozlo app is connected over BLE first. Without it the case accepts writes but sends nothing on 1732bb6c or 1732c22e, even after the greeting `0000010100`. What the app does to enable this is not yet known.
2. Budscope subscribes to 1732bb6c and writes the full 27-byte table to 1732ba5e with the left accel at 40.
3. Data arrives about once a second in batches of 10-byte records: ID, 16-bit counter that rises about once a second, three signed big-endian axes, one tail byte. Magnitude is near 1000 at rest, so units are about 1 mg.

Writing zeros to the table stops the stream. [Log](evidence/budscope-with-app.txt). **All earlier "no data" results below, including the case gesture test, were taken without the Ozlo app connected and are not valid negatives.** Batching adds up to about a second of delay.

## Bose AR format match and the four gestures · 23 December 2026

**The FCBC service matches the Bose AR BLE format** documented by the [Bose Frames Web SDK](https://github.com/zakaton/Bose-Frames-Web-SDK) and its [API page](https://zakaton.github.io/Bose-Frames-Web-SDK/default.html). UUIDs differ. This is inferred from matching layouts, not confirmed by Ozlo.

* Sensor information: ID, scaled min/max, raw min/max, sample-period bitmask, sample length. Bitmask bits are 320, 160, 80, 40, 20 ms. Bud accelerometers advertise 0x0008, so **40 ms (25 Hz) only**.
* Sensor data: ID, 16-bit timestamp, sample. The accelerometer sample is probably three signed 16-bit axes and an accuracy byte.
* Gesture configuration: ID plus an enable byte. All four gestures (0x88 to 0x8B) read 0, meaning **disabled**. **Tested 00:29 on 23 December:** writing `880189018a018b01` to 1732bd56 was acknowledged but read back unchanged (all off). No 1732be5a event was logged while the tester tapped and opened/closed the case and tapped both buds. No disconnect was logged, but no other packet arrived in that window to prove delivery. `880089008a008b00` was written afterwards. [Log](evidence/budscope-gestures.txt).
* Bose gesture IDs are 128 + index. Applied to the order in decoded/sources/dd/d.java (skipping UNKNOWN), 0x80 to 0x87 are bud gestures and **0x88 to 0x8B are case single tap, case double tap, case opened, case closed**. This mapping is inferred and untested. No bud gesture is in the list.

Bud firmware 0xF088 (GATT write handler) parses sensor config as 3-byte records, big-endian period, IDs 1, 3, 9 and 0x0B, and ignores other IDs. A nonzero period sets streaming mode 1 through 0x16B80. This confirms the record format we wrote.

QCC image: partition at 0x209458, offset 0xD187D holds the sensor and gesture ID lists. Its code is unencrypted Kalimba. No public disassembler was found, so its forwarding logic remains unread.

## Live sensor-config writes · 23 December 2026

*Out of date from here down: these notes were written before motion data arrived at 00:35. Their conclusions that live data or tap controls are unproven, and their next steps, no longer apply. They are kept for the protocol and firmware details.*

**1732ba5e accepts a full 27-byte table without dropping the link. No motion data has arrived yet.** This supersedes the advice below against any further writes. Logs: [period 40](evidence/budscope-period40.txt), [12-byte](evidence/budscope-buds12.txt).

| Write | Result |
|---|---|
| 3 bytes, left accel 8, 0 (Codex) and 40 (`010028`) | Link dropped about 5 s later each time |
| 27 bytes, left accel 40, sent twice | Acknowledged, reads back as 40, no data in 30 s or more |
| 27 bytes, all zero | Acknowledged, reads back as zero |
| 12 bytes, both accels 40 (`0100280300000900280b0000`) | Acknowledged, table reads back unchanged (all zero), no data in about 35 s |

After the 12-byte test the phone could not reconnect over BLE (status 147), so the final zero write was not sent. The last readback was already all zero.

Firmware (stable build; case offsets are within image_case.bin, bud addresses are file offset minus 0xD50A8):

* Case 0x10872 handles OspMsgHandleIntCommBudSensorConfig (block 0x12, function 0x0C). With operator 0 and more than 2 bytes it sets bit 0 of 0x406F01 and queues job 0xDA3C. 0x406F01 is the forwarding flag tested at 0x7B8A (0x406EB0 + 0x51).
* Job 0xDA3C writes the payload to each connected bud through 0x6640, which refuses payloads over 12 bytes.
* Bud 0x156F0 accepts periods 10, 20, 40 and 80. The sample handler near 0x1529C batches records when the period is nonzero. The threshold seen is 100 bytes, or 10 records.
* Not established: what the QCC Bluetooth chip does with a 1732ba5e write, whether it sends function 0x0C, and whether it relays samples to 1732bb6c.

## Smart Case forwarding trace

**Both Gen 2 builds can forward the original sensor payload between processors inside the case. The last hop to Android remains unconfirmed.** The strongest new finding is that a separate state flag controls the forwarding path. Successful Android notification subscriptions establish only that Android registered for notifications. They do not tell us whether the flag was set.

### Evidence

These offsets are relative to the embedded image_case.bin, unlike the whole-package offsets in the earlier bud analysis. The two image origins are 0x16F280 and 0x16ED9C. See the [verified trace](evidence/hardware/case-check.txt) and [local checker](evidence/hardware/verify_case.py).

| Stage | Stable | Beta | Interpretation |
|---|---|---|---|
| Queue callback | 0xB02A | 0xD23A | A literal callback address and adjacent appSbParseSensorDataNtfJob failure string identify the handler. |
| Handler entry | 0x7B4C | 0x9B20 | Reads the bud index and payload length, then points past those two internal fields. |
| Side and size | 0x7D90 | 0x9D64 | Clearing bit 3 and comparing with 1 matches IDs 1 and 9. The byte count drops by ten per acceleration record. |
| Forwarding decision | 0x7B8A | 0x9B5E | Zero skips the send and releases the buffer. Nonzero passes the original payload and length into an OSP packet builder. |
| Packet builder | 0x1323C | 0x142C0 | The caller selects transport 3. The builder calls the transport dispatcher at 0x15D8 or 0x2100 respectively. |
| SPI registration | 0x94BC | 0xB71C | Both builds register transport 3 in the SPI initialization path. The GATT setup follows separately. |
| Separate collection path | 0x7BAC | 0x9B80 | Collects records in a buffer and calculates an aggregate. The batch reply call is at 0x7D06 or 0x9CDA. |

In stable, the separate collection path is selected by a nonzero sample counter, which the manufacturing accelerometer routine references. It uses signed byte reversal on three 16-bit values, supporting the big-endian signed decoding in [decode_accel.py](decode_accel.py). It accumulates the three values and the final byte, divides by batch size and appends an average record. This path resembles a finite diagnostic capture. It does not establish continuous streaming or historical storage.

The stable forwarding flag is a byte shared by multiple features. I found separate bit updates associated with bud sensor configuration and an internal sensor control routine. The phone-app connection handler can clear a bit. The data path tests the entire byte, so a nonzero value alone would not identify the active feature. None of these observations demonstrates that a phone can set it through supported APIs.

### Is there an Android route?

The firmware package includes phone-facing OSP GATT and LE credit-based channel diagnostics. I could not connect either sender to the internal sensor payload. [Android's decoded OSP dispatcher](decoded/sources/zc/k1.java#L395) has no visible handler for this internal block (18 decimal). The separate GATT sensor parser remains a possible destination after translation. This is an inference boundary. The case may consume, transform, withhold or relay the bytes. No active trial was performed.

[check_case_frames.py](check_case_frames.py) checks for a preserved internal envelope in unfragmented saved OSP traffic. **0 of 10** complete entries from [the saved screenshots](evidence/captures.txt) matched. The captures are partial. This check cannot detect repackaging or traffic sent on another transport. Three [offline tests](test_case_frames.py) cover mixed sides, signed values, a real status packet and malformed records. No firmware or Bluetooth setting was changed during this trace.

**Next useful evidence** would be a capture of a known working, supported Ozlo live-sensor feature, with the characteristic and payload visible on Android, or SDK confirmation that the case can expose that feed. Merely enabling phone notifications again would repeat an already successful subscription. Avoid repeating the earlier sensor setting writes that disconnected audio.
## Offline Gen 2 firmware results · 22 December 2026

**The bud firmware targets a Bosch BMA530 and contains a per-side accelerometer data path.** The unresolved step is whether the Smart Case relays those records to a normal phone connection. No new on-device tests, firmware installations, or contacts with Ozlo staff were made in this phase.

### Product and component identification

The [Ozlo web updater](https://update.ozlosleep.com/) uses the [sleepbuds4 release index](https://releases.firmware.ozloapp.co/dd/sleepbuds4/index.xml). The [saved manifest](evidence/hardware/index.xml) identifies Gen2 as 0x1A42, agreeing with bytes 2–3 in the [phone readback](evidence/budscope-final.txt). I checked the lengths and manifest MD5 values of two unmodified packages. [Local SHA-256 inventory](evidence/hardware/SHA256SUMS). These are comparison builds. The installed firmware revision of this pair is unknown.

| Release | Bud version | Chip comparison | Sensor setup literal |
|---|---|---|---|
| Stable 02.11.2606025 | 02.11.2606011 | 0xEB59C | 0xEF488 |
| Beta 02.11.2610009 | 02.11.2610003 | 0xE8314 | 0xF1A8C |

Offsets above refer to the full download. Both checks occur inside image_bud.eep. The initialization routine compares the chip ID with 0xC2 and checks the read status before reporting success. [Bosch BMA530 header](https://github.com/boschsensortec/BMA530_SensorAPI/blob/d829f0b6787ac358e7a2f8e9aae88f67cdcb38a0/bma530.h#L56) identifies that value. The register map also agrees on suspend, interrupt mapping and acceleration settings. The [left](https://fccid.io/2BAGA010021L/Internal-Photos/internal-photo-9315172) and [right](https://fccid.io/2BAGA010021R/Internal-Photos/internal-photo-9315408) candidate FCC photo listings were found, but the photo PDFs were inaccessible. Identification rests on firmware and Bosch documentation, not a physical inspection.

### Rates and taps

* Both setup paths write bytes 94 98 hex starting at register 0x31. The low nibble of ACC_CONF_1 is 4, which selects **25 Hz** per the [Bosch datasheet, page 94](https://www.bosch-sensortec.com/media/boschsensortec/downloads/datasheets/bst-bma530-ds000.pdf#page=94). This setting is for one initialization path. At that rate a sample occurs nominally every 40 ms. Brief impacts could be missed. Actual delivery rate to Android remains unmeasured.
* The stable sample-period check near 0xEA798 and beta near 0xE7410 recognize 10, 20, 40 and 80. The stable code stores 40 in one path and logs ODR code 4. Milliseconds are a plausible interpretation, giving nominal 100, 50, 25 and 12.5 Hz. **These are not verified phone settings.** The unsupported-value branch logs and rejoins control flow. It does not prove a rate change. The previously tried 8 is outside this set. This cannot establish why Bluetooth disconnected. Do not try these numbers as GATT writes.
* Bosch documents generic motion interrupts. I found no dedicated tap classifier in its BMA530 feature list or named tap routines in the reviewed firmware strings. A software detector remains plausible if a usable live signal becomes available.

### What travels where

In the [stable evidence](evidence/hardware/GEN2_PQ_SmartCaseQCC5171_v02.11.2606025.bin.sensors.txt), the bud image contains separate left and right acceleration diagnostics and a notification failure string. The separate case image references reading bud sensor information and queuing a sensor notification parser. The [beta image](evidence/hardware/GEN2_SOR_SmartCaseQCC5171_v02.11.2610009.bin.sensors.txt) has corresponding paths. This strongly supports bud-to-case transfer. It does not establish forwarding to 1732bb6c on the phone.

The stable packing routine at 0xEA354 assembles 10 bytes. Byte 0 is 1 or 9. Bytes 1–2 are a big-endian word, bytes 3–8 are three big-endian words consistent with axes, and byte 9 is a trailing byte. The Android descriptor independently predicts 3 + 7 bytes. The header meaning, axis order, sign interpretation, scaling and trailing field remain unconfirmed. [decode_accel.py](decode_accel.py) accepts only candidate accelerometer records. Synthetic checks covered both sides, signed values, truncation and unknown IDs. No live sample was used.

[Verification script](evidence/hardware/verify.py) and [selected instruction evidence](evidence/hardware/sensor-check.txt) reproduce the comparisons locally with Python and Capstone. The later Smart Case analysis at the top of this document follows the internal forwarding path.

## Earlier result · direct Kotlin test on the Galaxy

**Tap controls remain unproven.** An ordinary app can connect, read both accelerometer descriptors and subscribe successfully. No usable sample or gesture arrived during observation. The remaining obstacle is obtaining a live signal. The notes below this section record earlier stages under the initial read-only scope.

* I installed [Budscope](probe/out/Budscope.apk), a local diagnostic built from [Kotlin](probe/Main.kt) with [build.sh](probe/build.sh). It uses only BLUETOOTH_CONNECT and existing pairing. It does not send media commands. The final version only writes the standard notification descriptors. The APK hash on the phone matched the local build. Tap Stop to close its GATT client.
* [Baseline](evidence/budscope-baseline.txt) shows both descriptor writes returning success. Subscribing did not change either configuration. No signal was observed. The previous timed tap trial used nRF Connect, not this app.
* **Side effect during the expanded test.** A temporary build attempted a left accelerometer configuration change from zero to the descriptor's unverified value 8. No write acknowledgment arrived. Both the Bluetooth audio and LE links dropped about five seconds later. A restore request for the original zero after reconnect also received no acknowledgment and a second timeout occurred. See [trial log](evidence/budscope-trial.txt). The timing suggests a connection disruption related to the writes. It does not establish their internal effect. Do not repeat or assume the field is a sample rate.
* I stopped the trial, reconnected without further proprietary writes, removed that path from the app and installed the final version. [Final readback](evidence/budscope-final.txt) matched all seven original reads byte for byte, including sensor and gesture configuration before and after subscription. Android again showed Ozlo as the active Bluetooth audio device. No gesture setting was changed and no firmware was flashed.

### External and SDK checks

[ll.s1.N1](decoded/sources/ll/s1.java#L965), [zc.u1](decoded/sources/zc/u1.java) and [im.r1](decoded/sources/im/r1.java#L26) restrict the visible sensor setting to case light, temperature and noise, with values 30 or 0. This is a different path from the tried characteristic. [Ozlo's web updater](https://update.ozlosleep.com/) contains logging and dump routines. The [independent Linux client](https://github.com/ramirc0/ozzzlo/blob/c7c87afb612d09845ec9870e9ab04a39c1fb2418/src/sleep_log.rs) interprets stored records, including durations in seconds. That does not determine physical sampling frequency. [TechCrunch's SDK interview](https://techcrunch.com/2026/01/09/how-the-sleepbuds-maker-ozlo-is-building-a-platform-for-sleep-data/) supports the existence of an SDK. No public live XYZ or per-bud gesture subscription API was located. No logs or APKs were shared with these sources.

The most useful vendor question is whether Sleepbuds 2 support a documented Android subscription for per-side tap callbacks or timestamped accelerometer samples during A2DP playback, including minimum firmware, SDK access and sampling options. A supported callback could feed media keys without continuous streaming. Avoid further speculative device writes given both timeouts.

## Controlled alternating double-tap test

The tester reported six alternating double taps approximately five seconds apart within the minute preceding the 23:38:58 phone clock check. The [address-filtered receive trace](evidence/alternating-taps.txt) brackets the test from 23:37:03 to 23:39:03. The [stack timing excerpt](evidence/latest-trial.txt) includes the playback start. From 23:37:33.309 through 23:39:03.329 only four pairs arrived, separated by 30.015, 30.000 and 30.005 seconds. No five-second sequence, extra event during the reported minute, matching Android media key or disconnect was observed. The link was still delivering traffic. The shape matches earlier periodic status pairs but these logs do not contain payloads.

Earlier single arrivals at 23:37:09.772 and 23:37:18.742 coincide with Android GATT server database hash reads. The pair at 23:37:12.778 followed A2DP playback start at 23:37:12.469. None explains six taps. No exact per-tap timestamps are available. This is strong evidence against immediate tap delivery with the tested subscriptions, not a test of the hardware's physical sensitivity or all possible firmware modes. Further identical trials are unlikely to resolve the remaining access question.
## Passive check of the tap trial and Android input

**No usable live input was found in the tested session.** Android's retained [Ozlo EATT receive timestamps](evidence/ozlo-eatt.txt) cover 23:25:12.053–23:34:33.237. The 51 entries form 26 groups separated by a median 30.008 seconds when grouping consecutive arrivals within 100 ms. Run `python3 summarize_timing.py` to reproduce. These events are filtered by the peripheral's masked address suffix. They show arrival times, not the UUID or bytes. [Stack notification times](evidence/gatt-timing.txt) often occur twice per arrival, so counting individual log lines as samples would overstate activity.

* During A2DP playback from 23:26:00.203 to 23:26:48.518 there are exactly six EATT arrivals. All six match the visible OSP notifications within 2 ms. No additional EATT traffic appears during that interval. The preceding 23:25:57.159 line in the screenshot lacks a UUID, so it cannot be classified with equal confidence.
* Playback restarted at 23:27:51.559. From 23:28:03.038 to 23:33:33.219 all 12 groups were pairs, spaced 30.000–30.032 seconds apart. A later pair at 23:33:57.413 followed a playback stop at 23:33:56.197. Two groups around 23:28:02–03 remain unclassified. No sustained stream or repeated pattern resembling the test appeared. Traffic continued beyond five minutes. These observations do not exclude other Bluetooth transports, missed log entries, or delayed batches.
* The phone's [cached GATT records](evidence/ozlo-gatt-cache.txt) independently match the ten FCBC characteristics. A second service with suffix d102-11e1-9b23-00025b00a5a5 has 1101, 1102 and 1103 characteristics. No matching UUID string was found in the app DEX strings. Its purpose here is unknown. No interaction with it was attempted.
* No Ozlo-named input device or matching media-key dispatch was found in the available Android input and trial logs. Ordinary media callbacks in c8 and d8 have no identified mapping from Ozlo gesture data. This is limited negative evidence because the phone may omit key events from logs.
* The app's dd.a matches gesture IDs by byte equality and advances using the descriptor length. No semantic lookup for 0x88–0x8B was found in the inspected code. In particular, the four IDs cannot be assigned to the four desired tap actions based on count. Bundled demo health records expose sleep metrics and no raw acceleration series.

## Further investigation · activation, sleep tracking and playback

**Recommendation — defer the Kotlin app.** In this build the ordinary notification setup has no demonstrated source of live per-bud input. No direct activation of the two custom configuration characteristics was found. The zero configuration values alone do not establish that an undocumented enable switch exists. Whether stock firmware offers another supported mode remains open.

### What the six complete notifications actually mean

The local parser [zc.k1.a](decoded/sources/zc/k1.java#L1439) routes status to [zc.q1.a](decoded/sources/zc/q1.java#L204) and audio management to [zc.v0.b](decoded/sources/zc/v0.java#L421). The following readings apply to the complete messages in [232647.jpg](evidence/nrf/232647.jpg), not unseen parts of the session.

| Phone time | Parser branch | Interpretation |
|---|---|---|
| 23:26:00.629 | PlayingLoop, zc.v0 lines 421–434 | Loop state 2 means PAUSED per zc.m0. This refers to the local loop, not the phone media player. |
| 23:26:00.637 | NowPlaying, zc.v0 lines 464–478 | Current audio state. Phone streaming began at 23:26:00.203. |
| 23:26:12.083 and 23:26:42.084 | BatteryLevel, zc.q1 lines 204–221 | Case 98, left 99, right 99, in the order named by zc.k.toString(). |
| 23:26:12.086 and 23:26:42.087 | ChargingState, zc.q1 lines 242–257 | False in both reports. |

The 30-second pairs are battery and charging updates. None of the six contains a tap or acceleration report under this parser. The preceding clipped line lacks a UUID. No additional exported log was located in shared Downloads or Documents. The 23:24 connection had no later disconnect callback in available nRF process logs checked at 23:32. The earlier five-minute pattern is not established as a fixed limit. The 300000 ms comparison in ll.z1 line 611 handles repeated bond loss, not periodic disconnection.

### Configuration and consumers

* [Cross-references from both DEX files](evidence/live-refs.txt) show only two references to the live sensor state field xc.i.b0, named f41501b0 by JADX. The constructor initializes it and xc.h.e retrieves it to publish placeholder records. No separate app reader was found. Gesture flow d0 does have a collector, but the event object carries no fields.
* The configuration getters xc.i.g and xc.i.e are used for reads, characteristic matching, notification setup and teardown. The retry in xc.d line 149 is a read. The two direct callers of xc.i.r found in DEX are xc.b0.a and [zc.k1.g](decoded/sources/zc/k1.java#L3213). Tracing hj.b.f18132a and zc.k1.f44815h to [xc.h.h](decoded/sources/xc/h.java#L625) leads to OSP characteristics. No direct write to sensor or gesture configuration emerged. This does not rule out indirect effects of OSP settings or functionality omitted from the release.
* The similarly named [ax.i.d](decoded/sources/ax/i.java#L380) OSP sensor configuration parser has visible enable-state branches for IDs 18, 21 and 22. [ll.m0](decoded/sources/ll/m0.java#L152) labels them case light, temperature and noise. It tests a two-byte value for nonzero. Extrapolating this to the bud IDs on a different characteristic would be speculative. JADX reconstructed incomplete control flow here.

### When I Fall Asleep and historical data

[zc.j](decoded/sources/zc/j.java) places FALL_ASLEEP alongside immediate, case tap and time delay. [ll.s1.h4](decoded/sources/ll/s1.java#L2134) forwards the selected mode via j7 to OSP. [zc.v0.d](decoded/sources/zc/v0.java#L1883) parses an auto-start setting. No activation of a live XYZ stream or phone-side motion classifier appears in this chain. The app describes a two-hour monitoring window followed by an automatic sound transition. The evidence favors processing within the Ozlo system but cannot separate bud processing from case processing. Enabling the feature was not tested.

The sleep history path uses [SleepDataTransferWorker](decoded/sources/com/ozlo/vanwinkle/mysleep/data/workers/SleepDataTransferWorker.java#L172), [ml.x](decoded/sources/ml/x.java#L23) and [w5.f.Z](decoded/sources/w5/f.java#L454) with distinct left and right binary files. The resource sleep_monitoring_collecting_desc describes docking both buds for upload. The preserved com.getdrowsy.sleepwearable.data.osp.HealthMetaData class provides version and total size. These are signs of stored data transfer, with no demonstrated live sample rate or latency.

**Decision point.** A full saved nRF log covering the taps could extend the observed interval. The remaining product question for Ozlo is whether stock Sleepbuds 2 expose supported per-side gesture events or timestamped XYZ samples to Android while streaming, what the four gesture IDs mean, and whether third-party SDK access is available. No firmware requirement can be inferred yet. No new Bluetooth interaction or setting change was performed.

## Follow-up · device reads at 23:17–23:18

**Both accelerometers are advertised. No tap flags are set.** See [decoded output](evidence/decoded-values.txt) and [input hex](evidence/captures.txt) for the three new screenshots. Times are screenshot times.

* [231737](evidence/nrf/231737.jpg) and [231747](evidence/nrf/231747.jpg) show the same 19-byte device value. Sensor mask `0x007A0505` selects exactly the nine sensor IDs found in the descriptor table. Gesture mask `0x00000000` sets none of the SDK's tap, head or case flags. This weakens the native-tap hypothesis. The independent gesture table means the mask alone cannot rule out events.
* [231747](evidence/nrf/231747.jpg) shows 108 bytes of sensor information. IDs 1 and 9 have identical descriptors after the ID, with seven payload bytes each. Under xc.h.e framing each record takes ten bytes including its header. The signed ranges −2 to +2 and −2047 to +2047 are consistent with scaled acceleration. Units and packing remain unknown. The field 00 08 is not established as 8 Hz.
* [231805](evidence/nrf/231805.jpg) lists IDs 0x88–0x8B with one configuration byte each. This resolves the earlier 1732bd56 value as four zero settings. Their meaning is unknown. Neither the IDs nor zeros establish which gestures exist or whether detection is enabled.
* Both **1732bb6c** and **1732be5a** show Notifications enabled on their 0x2902 descriptors. Neither shows an incoming data value in this image. Subscription is confirmed. Event production requires a timed log.

## Answers

| Question | Assessment as of 2026-12-22 |
|---|---|
| Can the hardware detect taps? | Plausible. The observed configuration and Ozlo's sleep motion descriptions support motion sensing on both buds. The protocol models single and double taps per side. Neither establishes detector availability, sensitivity, or accuracy on this firmware. |
| Can an ordinary app obtain enough motion data? | Unproven. nRF Connect received configuration and status on a bonded connection. No raw accelerometer samples, validated axes, sample rate, or gesture events appear in the supplied captures. The Android client contains a generic sensor receiver but no usable XYZ output in the traced path. |
| Can it distinguish sides? | Yes for sensor IDs and gesture capability flags. Whether an actual notification identifies the tapped side remains unknown. |
| Is new firmware required? | Unknown. Existing event delivery could suffice. If a supported SDK can enable a dormant feature, access alone might suffice. If neither events nor useful samples are available to clients, Ozlo would need to expose a path, potentially through firmware. |
| Simplest implementation? | Consume a supported per-side gesture event and send an Android media key. Defer raw-signal classification and app development. |

## Evidence from this pair

Thirteen existing nRF Connect screenshots were copied from the phone's shared Screenshots folder to [evidence/nrf](evidence/nrf). They show the same peripheral, later labeled OZLO SLEEPBUDS 2. The images contain a Bluetooth address. Keep them private. [Selected transcriptions](evidence/captures.txt) omit the address. Times below are as shown in nRF Connect.

* **22:46:40.784, 224733.jpg** — Sensor configuration on `1732ba5e` is 27 bytes. Following the client's three-byte grouping, the first bytes are hex `12 13 14 15 16 01 03 09 0B`. The SDK labels these as case light, humidity, pressure, temperature, mic, left accelerometer, left RRI, right accelerometer and right RRI. Each has two zero bytes after it. This directly connects the pair to the left/right accelerometer model. Zero could indicate inactive configuration. The units and meaning are unverified.
* **22:40:56.441, 224400.jpg and 224312.jpg** — Gesture configuration on `1732bd56` is `88 00 89 00 8A 00 8B 00`. It is tempting to assign four gestures to four pairs. The later gesture table confirms four pairs. No verified mapping to taps or sides. This is a configuration notification.
* **22:48:36.519, 224920.jpg** — Device features on `1732c446` start with `0F 63`. In `xc.v`, the first four bits cover extended OSP lengths for left, right and two case components. Byte 1 bit 0 indicates When I Fall Asleep. These bits are set. This parser supplies no tap flag.
* **22:52:04 and 22:52:34, 225251.jpg** — The same two OSP messages repeat about 30 seconds apart. That interval measures OSP traffic only. It cannot establish the sensor sampling rate.
* **223705, 223752, 223808, 223815.jpg** — Service and property listings. These first four images show no read values for device, sensor or gesture information. The screenshots do not show a controlled tap trial or establish which data notifications stayed enabled. A filtered read of existing Ozlo app logs yielded no matching device-info value.

## Bluetooth map

The installed code supplies the mapping. [r3.u.q()](decoded/sources/r3/u.java#L2473) constructs the UUIDs. [xc.r](decoded/sources/xc/r.java#L50) assigns them and its `toString()` at line 90 names them. [fl.g](decoded/sources/fl/g.java#L65) passes this specification to [xc.l](decoded/sources/xc/l.java#L109), which creates `xc.i`. This ties the specification to the app. It is internal implementation evidence, not a published contract.

Service `0000fcbc-0000-1000-8000-00805f9b34fb` serves both the device and OSP roles. Append `-048b-11ee-be56-0242ac120002` to each prefix. Properties reflect the screenshots. R means read, N notify, W write, WNR write without response.

| Prefix | Properties | Role |
|---|---|---|
| 1732b6a8 | N R | Device information, including two capability masks |
| 1732b93c | R | Sensor information |
| 1732ba5e | N R W | Sensor configuration |
| 1732bb6c | N | Sensor data |
| 1732bc66 | R | Gesture information |
| 1732bd56 | N R W | Gesture configuration |
| 1732be5a | N | Gesture data |
| 1732c22e | N R W WNR | OSP messages |
| 1732c346 | N R W WNR | OSP firmware update |
| 1732c446 | N R | Device supported features |
| 1732c546 | Unseen | Host supported features in app specification only |

## What the Android code actually does

Paths below are relative to [decoded/sources](decoded/sources). Names are obfuscated and build-specific.

**Capabilities.** [xc.h.e](decoded/sources/xc/h.java#L162) requires at least 19 device-info bytes. [xc.d0(byte[])](decoded/sources/xc/d0.java#L22) uses Java ByteBuffer's default big-endian order. Offsets are zero-based. [fd.e.b](decoded/sources/fd/e.java) numbers bits from the least significant bit. [dd.g](decoded/sources/dd/g.java) and [yo.a.E](decoded/sources/yo/a.java#L96) map sensor IDs. [dd.d](decoded/sources/dd/d.java#L38) names gesture types.

| Field | Left | Right | Case |
|---|---|---|---|
| Sensor mask at bytes 5–8, accelerometer bit | 0 | 8 | 16 |
| Sensor record ID, decimal | 1 | 9 | 17 |
| Gesture mask at bytes 9–12, single / double tap bits | 0 / 1 | 8 / 9 | 16 / 17 |
| Other gesture bits | 2 shake, 3 nod | 10 shake, 11 nod | 18 opened, 19 closed |

These are **capability bits**, not event IDs or enum ordinals. The parser builds temporary lists. A set bit would indicate advertised support, not an enabled detector. Bytes 17–18 bit 3 mean sensors suspended in `xc.u.toString()`. `xc.t` includes possible reasons such as multipoint and firmware update. Status 0x0006 has suspension clear.

**Initialization.** [xc.i.e–h](decoded/sources/xc/i.java#L325) resolve gesture config, gesture data, sensor config and sensor data. `m` reads and `p` requests notifications. [xc.h.e](decoded/sources/xc/h.java#L235) handles a secured read with bonding/error branches. The successful path reads sensor information and configuration and requests sensor data notifications. [xc.h.g](decoded/sources/xc/h.java#L498) chains notification setup through sensor configuration, gesture information, gesture configuration and gesture data, then configuration notifications. See also `xc.h.e` lines 389–476. Registration alone gives no guarantee of events. OSP has separate initialization in `xc.h.h` and dispatch at lines 401–420. None of that traffic was replayed.

**Gesture receiver.** [dd.c](decoded/sources/dd/c.java) groups information in triples. [dd.a](decoded/sources/dd/a.java#L18) matches byte 0 by ID and uses byte 1 as configuration length. Byte 2 is unresolved. [xc.h.e](decoded/sources/xc/h.java#L453) sends gesture data to [w8.f0.invokeSuspend, case 19](decoded/sources/w8/f0.java#L500). It reads a byte at offset 0 and a short at 1. Three bytes is a minimum, not a proven packet size. It discards both values and emits a fieldless `dd.b`. The DEX confirms the ignored return values and empty class in [classes2 disassembly](evidence/classes2.dex.selected.txt#L807) and [classes disassembly](evidence/classes.dex.selected.txt). `xc.i` lines 256–258 exposes the flow internally. [ll.s1](decoded/sources/ll/s1.java#L2437) collects it through [survey.e case 14](decoded/sources/com/ozlo/vanwinkle/betaprogram/survey/e.java#L570) into state V. No side, tap count or media action was recovered from that object. Optimization of unused code is possible. The on-air packet might still contain such information.

**Sensor receiver and rates.** [dd.f](decoded/sources/dd/f.java) uses 12-byte sensor descriptors and reads shorts at offsets 1, 3, 5 and 7 without retaining meaningful units. [xc.h.e lines 323–385](decoded/sources/xc/h.java#L323) matches a sensor ID, uses descriptor byte 11 for payload length, reads a short at data offset 1 and advances by three bytes plus payload length. It builds placeholder objects and updates `xc.i.f41501b0`. No XYZ unpacking, scale, timestamp semantics or sample frequency was established. The configuration handler trims incomplete three-byte records. [zc.j2](decoded/sources/zc/j2.java) and `ml.x` separately distinguish left/right sleep data and events. Historical transfers do not demonstrate live access. Notification cadence can also differ from sample frequency if data is batched.

**Processing location.** [App strings](decoded/resources/res/values/strings.xml) named `how_wifa_works_description` and `sleep_sensors_description` describe bud motion sensing for sleep. Case tapping has independent evidence in `connection_help_four_description` and `AutoStartModel.CaseTapStart`. A gesture arriving via BLE would be generated upstream of Android. The code cannot place that classifier on a particular bud or case processor or establish its input sensor. No Android tap classifier was found in this path. Phone sensor lookups in `r6.m` and `dg.s` use types 15, 11 and 8, not bud samples.

**Developer access.** [AndroidManifest.xml](decoded/resources/AndroidManifest.xml) declares Bluetooth permissions and companion, notification and audio services. No exported sensor/gesture interface, SDK documentation or supported third-party API was identified in the installed files. A private SDK is consistent with these classes. External SDK availability remains unverified under the local-only scope. A bonded GATT connection in nRF Connect demonstrates some third-party access. It does not establish simultaneous operation with Ozlo, continuous background availability, or permission for all characteristics.

## Next decision

1. Keep the current subscriptions and capture the timestamped nRF Connect log for a quiet baseline and left then right double taps five seconds apart. Repeat. Check 1732be5a and 1732bb6c for incoming data. A silent trial would indicate no delivery under these conditions.
2. In an already authorized capture with gesture notifications active, compare timestamped isolated left/right singles and doubles with untouched intervals, head movement, reseating and case handling. Verify repeatability, wrong-side errors, duplicate events and latency while streaming. A silent trace without verified subscription and sensor state is inconclusive. Enabling notifications normally changes a descriptor and was excluded from this read-only investigation.
3. If side-specific events work, use a small Kotlin listener with duplicate suppression. Start with one action per side, such as left double for play/pause and right double for next. Local Android 36 SDK stubs contain `AudioManager.dispatchMediaKeyEvent` with key down/up and `KEYCODE_MEDIA_PLAY_PAUSE` or `KEYCODE_MEDIA_NEXT`. Volume could use `adjustStreamVolume` on the music stream. Test actual player and lock-screen behavior before expanding.
4. If gestures fail, consider raw detection only after confirming side-labeled samples, units, effective rate, timing, background delivery and battery cost. Otherwise ask Ozlo whether Sleepbuds 2 firmware exposes per-bud taps or an authorized sensor stream, and whether its SDK supports third-party access. No undocumented writes are warranted.

## Scope and reproducibility

ADB 35.0.2 used the existing wireless connection to the Galaxy phone. [extract-ozlo.sh](extract-ozlo.sh) used package paths and pulls. Package `com.ozlo.vanwinkle` version **2.71.1 (4050)** contains two DEX files in base plus arm64-v8a, English and xxhdpi splits. All four passed ZIP checks, [hash verification](ozlo-apks.lUSqavCF/SHA256SUMS) and [signer comparison](evidence/signatures.txt). The native split contains AndroidX graphics and DataStore libraries. The installed app version is not a firmware version.

[install-jadx.sh](install-jadx.sh) fetched JADX 1.5.7 from its upstream release and verified the release digest. Java 17 and Android Build Tools 36.0.0 were present. The local command `tools/jadx/bin/jadx -j 8 -d decoded ozlo-apks.lUSqavCF/base.apk` reported **323 errors** in [jadx.log](jadx.log). Critical paths were checked against selected Android dexdump output. Missing code cannot prove a feature absent. In the initial static phase only existing files and filtered logs were read. That phase involved no APK upload, app installation on the phone, BLE command, firmware modification, security bypass or application development.

## BLE connection lifetime

Two nRF Connect sessions ended at almost exactly five minutes. Screenshot 224400.jpg shows 22:36:10.030 to 22:41:10.043 (300.013 s), status 19, terminated by peer. Android BluetoothGatt logs for nRF Connect show 23:16:17.757 to 23:21:17.812 (300.055 s), also status 19. Reconnection attempts at 23:22:06 and 23:23:13 returned 147 (GATT_CONNECTION_TIMEOUT). A2DP playback was logged at 23:23:26. A peripheral timer is plausible. Its purpose and any supported way to maintain a session are unknown. Test early in the next connection and verify sustained operation before assuming continuous media controls are viable.

## Tap trial · 23:24 session

Android logged a successful nRF Connect BLE connection at 23:24:11.421 and local notification registration for both 1732bb6c and 1732be5a at 23:24:13.035. These local calls do not establish remote descriptor acknowledgement or packet delivery. The tester reported no apparent notifications on tapping. ADB subsequently became unavailable, which alone says nothing about the separate BLE link.

### Follow-up after ADB reconnected

[232647.jpg](evidence/nrf/232647.jpg) shows the device connected and bonded. From 23:25:57.159 to 23:26:42.087, six fully visible notification headers all identify 1732c22e (OSP). An earlier partial line lacks a visible UUID. No 1732be5a gesture or 1732bb6c sample is visible. Android A2DP logs put music playback at 23:26:00.203–23:26:48.518. The two different OSP messages at 23:26:00.629 and .637 arrived about 0.43 seconds after playback began. The follow-up parser trace identifies both as audio updates. Neither has a verified tap interpretation. The pairs at 23:26:12 and 23:26:42 repeat the periodic pattern. See [transcription](evidence/captures.txt).

This negative observation applies to the visible interval. It rules out a total BLE outage during those deliveries. The screenshot does not establish exact tap times or show the full session. Prioritize reviewing a complete nRF Connect log before any Kotlin work. If both channels remain silent, seek supported access information from Ozlo.

## SDK access follow-up

The [Ozlo partnerships page](https://ozlosleep.com/pages/partners) lists partners@ozlosleep.com for inquiries. It does not promise developer access. [Ozlo's contact page](https://ozlosleep.com/policies/contact-information) lists support@ozlosleep.com as a fallback. A [draft inquiry](Ozlo-SDK-request.eml) is saved locally and has not been sent. It excludes personal identifiers and attachments.

Sonatype Central searches for ozlo, getdrowsy and sleepwearable each returned zero results. GitHub's public repository search for ozlo sdk also returned zero. This does not rule out distribution under another name, a partner portal or a private AAR. The installed app's developer settings resource strings include MTU, sleep data and sync options but no recognizable live accelerometer or tap interface. No developer settings were changed.
