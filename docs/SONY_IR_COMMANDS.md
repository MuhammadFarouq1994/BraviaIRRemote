# Sony BRAVIA IR command documentation

## Protocol: Sony SIRC

Source: SB-Projects, "Sony SIRC protocol" — https://www.sbprojects.net/knowledge/ir/sirc.php
(See also Ken Shirriff, "Understanding Sony IR remote codes" — https://www.righto.com/2010/03/understanding-sony-ir-remote-codes-lirc.html)

| Property | Value |
|---|---|
| Carrier | 40 kHz |
| Time unit T | 600 µs |
| Start | 2400 µs mark + 600 µs space |
| Bit 1 / bit 0 | 1200 µs / 600 µs mark, each followed by a 600 µs space |
| 12-bit frame | 7 command bits + 5 device bits, LSB first |
| 15-bit frame | 7 command bits + 8 device bits, LSB first |
| Frame period | 45 ms; Sony remotes send each frame at least 3 times |

The app stores each code as published (hex in transmitted bit order plus the bit length) and sends the bits MSB first. `SonyIRProtocol.command()` and `device()` decode the Sony fields for diagnostics.

## Code source

All codes are copied verbatim from **Tasmota, "Codes for IR Remotes", section Sony KDL-EX540 TV**,
protocol `SONY` — https://tasmota.github.io/docs/Codes-for-IR-Remotes/ (the page notes the common buttons work across Sony models).
Discrete Power On is also confirmed by Sony support, as quoted on the Home Assistant forum: SIRCS category 0x01, data 0x2E, which equals `0x750`
(https://community.home-assistant.io/t/emit-sirc-s-infrared-code/726024).

| App command | Hex | Bits | Sony cmd | Device |
|---|---|---|---|---|
| Power (toggle) | 0xA90 | 12 | 21 | 0x01 |
| Power on (discrete) | 0x750 | 12 | 46 | 0x01 |
| Power off (discrete) | 0xF50 | 12 | 47 | 0x01 |
| Volume + | 0x490 | 12 | 18 | 0x01 |
| Volume − | 0xC90 | 12 | 19 | 0x01 |
| Mute | 0x290 | 12 | 20 | 0x01 |
| Channel + | 0x090 | 12 | 16 | 0x01 |
| Channel − | 0x890 | 12 | 17 | 0x01 |
| Up | 0x2F0 | 12 | 116 | 0x01 |
| Down | 0xAF0 | 12 | 117 | 0x01 |
| Left | 0x2D0 | 12 | 52 | 0x01 |
| Right | 0xCD0 | 12 | 51 | 0x01 |
| OK / Enter | 0xA70 | 12 | 101 | 0x01 |
| Home | 0x070 | 12 | 96 | 0x01 |
| Back (Return) | 0x62E9 | 15 | 35 | 0x97 |
| Menu (Options / Action Menu) | 0x36E9 | 15 | 54 | 0x97 |
| Input | 0xA50 | 12 | 37 | 0x01 |
| Info / Display | 0x5D0 | 12 | 58 | 0x01 |
| Guide | 0x6D25 | 15 | 91 | 0xA4 |
| Play / Pause | 0x2CE9 | 15 | 26 | 0x97 |
| Stop | 0x0CE9 | 15 | 24 | 0x97 |
| Rewind | 0x6CE9 | 15 | 27 | 0x97 |
| Fast forward | 0x1CE9 | 15 | 28 | 0x97 |
| Previous | 0x1EE9 | 15 | 60 | 0x97 |
| Next | 0x5EE9 | 15 | 61 | 0x97 |
| HDMI 1 / 2 / 3 / 4 | 0x2D58 / 0x6D58 / 0x1D58 / 0x5D58 | 15 | 90 / 91 / 92 / 93 | 0x1A |
| Digits 1–9, 0 | 0x010 0x810 0x410 0xC10 0x210 0xA10 0x610 0xE10 0x110 0x910 | 12 | 0–9 | 0x01 |

### Not included, and why

* **Settings key**: the verified table has no dedicated Settings code, so none was invented. On Android BRAVIA sets, open settings through **Home** (gear icon) or **Menu (Options)**.
* **Separate Pause**: the source lists one Play/Pause code (`0x2CE9`), so the app uses it for both.

## Profiles

Every BRAVIA set uses the same code set. What varies is the phone's IR hardware, so the profiles change how the burst is sent:

| Profile | Carrier | Frames per press | Use when |
|---|---|---|---|
| BRAVIA – standard | 40 kHz | 3 | Default. Matches Sony's own remote. |
| BRAVIA – long burst | 40 kHz | 5 | Presses are sometimes missed, or the phone's LED is weak or far away. |
| BRAVIA – 38 kHz carrier | 38 kHz | 4 | The phone can't produce 40 kHz cleanly. |

If the phone reports carrier ranges that don't include the profile's frequency, the app uses the nearest frequency the phone supports and shows it in the status line and log.
