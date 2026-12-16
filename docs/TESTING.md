# Testing

## 1. What software checks prove (already done)

* `python3 tools/verify_sirc_table.py`: all 39 codes are valid 12/15-bit SIRC, every frame is exactly 45 ms, and reference values match: Power = cmd 21 dev 1; discrete Power On = Sony's cmd 0x2E dev 0x01; Volume, Mute and digits.
* `./gradlew testDebugUnitTest` (also run by the GitHub workflow): `SonyIRProtocolTest` checks header and bit timings, frame length, repeats and field decoding.

These show the app builds the **correct Sony signal**. They can't show that a particular phone's LED emits it well, or that the TV receives it.

## 2. Real hardware test (to be done on the phone and TV)

> A successful `transmit()` (shown as "Sent" in the app) only means Android accepted the pattern and fired the IR LED.
> It does **not** prove the TV received or understood the command. Only the TV's reaction proves that.

Open the app and tap the **wrench icon** for IR test mode → **Guided test**.

| # | Test | How | Pass when |
|---|---|---|---|
| 1 | IR hardware detection | Step 1 of the guided test | "IR emitter: Found" |
| 2 | Carrier frequency | Step 1 | "40 kHz supported: Yes" (if No, the 38 kHz profile is used) |
| 3 | Power | Step 2: send POWER with each profile, from 1–3 m, top edge aimed at the TV | The TV turns on or off; answer **Yes** to save that profile |
| 4 | Volume | Checklist: Vol +, Vol −, Mute | One step per tap; mute toggles |
| 5 | Navigation | Checklist: Home, then Down/Up/Right/Left, OK | The highlight moves one step per tap; OK opens the item |
| 6 | Home and Back | Checklist | The home screen opens; Back returns |
| 7 | Input | Checklist | The input list appears |
| 8 | Long-press | Checklist: hold Vol + for 2 s | Volume keeps rising while held and stops on release |

**Every button** tab: send any single code and check the TV's reaction. It's also useful for media keys and HDMI 1–4.

**Transmission log** (Settings): each send's time, code, decoded cmd/device, carrier, frames and the Android result.

### If nothing reacts

1. **Camera check:** point the phone's top edge at another phone's camera (front cameras often work best) and send Power. A faint purple flash means the LED fires.
2. Aim straight at the TV's sensor (lower front, often behind the Sony logo) from 1–2 m.
3. Try the other profiles.
4. Compare with the phone maker's own remote app (Mi Remote etc.). If that works and this app doesn't, note the phone model and the log lines.
