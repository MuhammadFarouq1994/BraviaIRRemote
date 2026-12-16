# Hardware compatibility report

## Requirements

* An Android phone with a **built-in IR emitter** exposed through `android.hardware.ConsumerIrManager`. The app checks `FEATURE_CONSUMER_IR`, `hasIrEmitter()` and `getCarrierFrequencies()`.
* Android 5.0 (API 21) or newer.
* Permission `android.permission.TRANSMIT_IR`. This is a normal permission granted at install, with no prompt.
* Any Sony BRAVIA TV that accepts SIRC infrared, which includes Sony's own remotes. That covers non-smart, Android TV and Google TV models.

## Phones

IR blasters are common on Xiaomi, Redmi and POCO phones and appear on some Huawei and Honor models. Most recent Samsung and Google Pixel phones and all iPhones have none.
Check your own phone with the app's hardware screen rather than relying on a list.

| Check (from the app) | Meaning |
|---|---|
| IR emitter present = No | This phone can't control the TV. The app hides the remote. |
| Carrier ranges include 40 kHz | Ideal for Sony |
| Carrier ranges don't include 40 kHz | The app falls back to the nearest supported frequency. Try the 38 kHz profile. |
| Carrier ranges "not reported" | Common, and harmless. The app sends at the profile frequency. |

## Not yet verified

* No physical test on a phone or TV has been done. Record results here after running `docs/TESTING.md`:

| Phone model | Android | Carrier ranges | TV model | Profile that worked | Notes |
|---|---|---|---|---|---|
| | | | | | |
