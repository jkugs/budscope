# Budscope: open checks

Updated Dec 24, 2026. Background is in [FINDINGS.md](FINDINGS.md).

## Not tested yet

- **A full night** with the current version. On Dec 24 it stopped by itself while the buds were worn. That rule is now removed.
- **Ozlo sleep data.** Compare a night with Budscope on to a normal night.
- **Ozlo alarms** with Budscope running. Don't rely on one until this is checked.
- **Stopping by itself after 5 minutes in the case** with the current version. In the Dec 24 case tests, **Stop** was tapped within seconds.
- **Docking nearly full buds.** They may not show as charging, which is the only way Budscope knows they're in the case. If so, it keeps running until **Stop** is tapped.
- **The last left double-tap fix** (14:08) in live use. It has only been checked on recordings.

## Unexplained

- Bluetooth audio stopped reaching the buds around 13:18 on Dec 23, then came back. Budscope hasn't been ruled out.

## Ideas

- **Learn my taps:** a short setup that measures the wearer's own taps. The current settings were tuned on one person.
- **Sleep timer:** stop after a set time to save battery. The buds used about 6.4% an hour overnight with sensors on, and about 6.5% with them off.
