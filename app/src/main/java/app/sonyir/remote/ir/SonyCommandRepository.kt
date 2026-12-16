package app.sonyir.remote.ir

/** A Sony SIRC code in "transmitted bit order" hex, exactly as published by the source. */
data class SonyCode(val data: Int, val bits: Int) {
    val hex: String get() = "0x" + data.toString(16).uppercase().padStart(if (bits > 12) 4 else 3, '0')
}

enum class SonyCommand(val label: String, val glyph: String, val repeatable: Boolean = false) {
    POWER("Power", "⏻"),
    POWER_ON("Power on", "ON"),
    POWER_OFF("Power off", "OFF"),
    VOLUME_UP("Volume up", "VOL +", true),
    VOLUME_DOWN("Volume down", "VOL −", true),
    MUTE("Mute", "MUTE"),
    CHANNEL_UP("Channel up", "CH +", true),
    CHANNEL_DOWN("Channel down", "CH −", true),
    UP("Up", "▲", true),
    DOWN("Down", "▼", true),
    LEFT("Left", "◀", true),
    RIGHT("Right", "▶", true),
    OK("OK / Enter", "OK"),
    HOME("Home", "HOME"),
    BACK("Back", "BACK"),
    OPTIONS("Menu (Options)", "MENU"),
    INPUT("Input", "INPUT"),
    INFO("Info / Display", "INFO"),
    GUIDE("Guide", "GUIDE"),
    PLAY_PAUSE("Play / Pause", "▶❙❙"),
    STOP("Stop", "■"),
    REWIND("Rewind", "◀◀", true),
    FAST_FORWARD("Fast forward", "▶▶", true),
    PREVIOUS("Previous", "⏮"),
    NEXT("Next", "⏭"),
    HDMI_1("HDMI 1", "HDMI 1"),
    HDMI_2("HDMI 2", "HDMI 2"),
    HDMI_3("HDMI 3", "HDMI 3"),
    HDMI_4("HDMI 4", "HDMI 4"),
    DIGIT_1("1", "1"), DIGIT_2("2", "2"), DIGIT_3("3", "3"),
    DIGIT_4("4", "4"), DIGIT_5("5", "5"), DIGIT_6("6", "6"),
    DIGIT_7("7", "7"), DIGIT_8("8", "8"), DIGIT_9("9", "9"),
    DIGIT_0("0", "0"),
}

/**
 * A transmission profile. All Sony BRAVIA sets share one SIRC code set, so the profiles differ in
 * how the burst is sent (carrier, number of frames), which is where phone IR blasters differ.
 */
data class SonyProfile(
    val id: String,
    val name: String,
    val description: String,
    val carrierHz: Int,
    val frames: Int,
    val codes: Map<SonyCommand, SonyCode>,
)

object SonyCommandRepository {

    const val SOURCE =
        "Tasmota \"Codes for IR Remotes\", section Sony KDL-EX540 TV (protocol SONY): " +
            "https://tasmota.github.io/docs/Codes-for-IR-Remotes/"

    /**
     * Verified BRAVIA code table. Every value is copied verbatim from [SOURCE] (hex, bit length).
     * Discrete power-on is also confirmed by Sony support as SIRCS category 0x01, data 0x2E
     * (= 0x750 in transmitted bit order).
     * No code is invented. There is no dedicated "Settings" key in the verified table: on Android
     * BRAVIA sets, open settings with Home or Options (Action Menu).
     */
    val BRAVIA_CODES: Map<SonyCommand, SonyCode> = mapOf(
        SonyCommand.POWER to SonyCode(0xA90, 12),
        SonyCommand.POWER_ON to SonyCode(0x750, 12),
        SonyCommand.POWER_OFF to SonyCode(0xF50, 12),
        SonyCommand.VOLUME_UP to SonyCode(0x490, 12),
        SonyCommand.VOLUME_DOWN to SonyCode(0xC90, 12),
        SonyCommand.MUTE to SonyCode(0x290, 12),
        SonyCommand.CHANNEL_UP to SonyCode(0x090, 12),
        SonyCommand.CHANNEL_DOWN to SonyCode(0x890, 12),
        SonyCommand.UP to SonyCode(0x2F0, 12),
        SonyCommand.DOWN to SonyCode(0xAF0, 12),
        SonyCommand.LEFT to SonyCode(0x2D0, 12),
        SonyCommand.RIGHT to SonyCode(0xCD0, 12),
        SonyCommand.OK to SonyCode(0xA70, 12),
        SonyCommand.HOME to SonyCode(0x070, 12),
        SonyCommand.BACK to SonyCode(0x62E9, 15),
        SonyCommand.OPTIONS to SonyCode(0x36E9, 15),
        SonyCommand.INPUT to SonyCode(0xA50, 12),
        SonyCommand.INFO to SonyCode(0x5D0, 12),
        SonyCommand.GUIDE to SonyCode(0x6D25, 15),
        SonyCommand.PLAY_PAUSE to SonyCode(0x2CE9, 15),
        SonyCommand.STOP to SonyCode(0x0CE9, 15),
        SonyCommand.REWIND to SonyCode(0x6CE9, 15),
        SonyCommand.FAST_FORWARD to SonyCode(0x1CE9, 15),
        SonyCommand.PREVIOUS to SonyCode(0x1EE9, 15),
        SonyCommand.NEXT to SonyCode(0x5EE9, 15),
        SonyCommand.HDMI_1 to SonyCode(0x2D58, 15),
        SonyCommand.HDMI_2 to SonyCode(0x6D58, 15),
        SonyCommand.HDMI_3 to SonyCode(0x1D58, 15),
        SonyCommand.HDMI_4 to SonyCode(0x5D58, 15),
        SonyCommand.DIGIT_1 to SonyCode(0x010, 12),
        SonyCommand.DIGIT_2 to SonyCode(0x810, 12),
        SonyCommand.DIGIT_3 to SonyCode(0x410, 12),
        SonyCommand.DIGIT_4 to SonyCode(0xC10, 12),
        SonyCommand.DIGIT_5 to SonyCode(0x210, 12),
        SonyCommand.DIGIT_6 to SonyCode(0xA10, 12),
        SonyCommand.DIGIT_7 to SonyCode(0x610, 12),
        SonyCommand.DIGIT_8 to SonyCode(0xE10, 12),
        SonyCommand.DIGIT_9 to SonyCode(0x110, 12),
        SonyCommand.DIGIT_0 to SonyCode(0x910, 12),
    )

    val profiles: List<SonyProfile> = listOf(
        SonyProfile(
            id = "bravia_standard",
            name = "BRAVIA – standard",
            description = "40 kHz carrier, 3 frames per press (same as Sony's own remote).",
            carrierHz = 40_000, frames = 3, codes = BRAVIA_CODES,
        ),
        SonyProfile(
            id = "bravia_long",
            name = "BRAVIA – long burst",
            description = "40 kHz, 5 frames per press. Try if presses are missed or the phone's IR LED is weak.",
            carrierHz = 40_000, frames = 5, codes = BRAVIA_CODES,
        ),
        SonyProfile(
            id = "bravia_38k",
            name = "BRAVIA – 38 kHz carrier",
            description = "38 kHz, 4 frames. For blasters that can't produce 40 kHz cleanly.",
            carrierHz = 38_000, frames = 4, codes = BRAVIA_CODES,
        ),
    )

    val defaultProfile: SonyProfile get() = profiles.first()

    fun profile(id: String?): SonyProfile = profiles.firstOrNull { it.id == id } ?: defaultProfile
}
