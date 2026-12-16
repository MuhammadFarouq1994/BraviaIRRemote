package app.sonyir.remote.ir

/**
 * Sony SIRC ("Serial Infra-Red Control") encoder.
 *
 * Protocol (source: SB-Projects, https://www.sbprojects.net/knowledge/ir/sirc.php):
 *  - Carrier 40 kHz, pulse-width encoding, time unit T = 600 µs.
 *  - Start burst 4T (2400 µs) followed by a 1T space.
 *  - Bit "1" = 2T mark (1200 µs), bit "0" = 1T mark (600 µs), each followed by a 1T space.
 *  - 12-bit = 7 command bits + 5 device bits; 15-bit = 7 command + 8 device;
 *    20-bit = 7 command + 5 device + 8 extended. Each field is sent LSB first.
 *  - Frames repeat every 45 ms; Sony remotes send each frame at least 3 times.
 *
 * Codes are stored the way LIRC / Tasmota / IRremote publish them ("bit order as transmitted",
 * e.g. Power = 0xA90 / 12 bits), so the encoder simply sends the bits MSB first.
 */
object SonyIRProtocol {
    const val CARRIER_HZ = 40_000
    const val HEADER_MARK_US = 2_400
    const val UNIT_US = 600
    const val ONE_MARK_US = 1_200
    const val ZERO_MARK_US = 600
    const val FRAME_PERIOD_US = 45_000
    const val MIN_FRAMES = 3

    private val VALID_BITS = setOf(12, 15, 20)

    /** One 45 ms frame as an on/off duration pattern in microseconds (starts with "on"). */
    fun frame(code: SonyCode): IntArray {
        require(code.bits in VALID_BITS) { "SIRC frames are 12, 15 or 20 bits, not ${code.bits}" }
        require(code.data in 0 until (1 shl code.bits)) { "Data 0x${code.data.toString(16)} does not fit in ${code.bits} bits" }
        val out = IntArray(2 + code.bits * 2)
        var i = 0
        out[i++] = HEADER_MARK_US
        out[i++] = UNIT_US
        for (b in code.bits - 1 downTo 0) {
            out[i++] = if ((code.data shr b) and 1 == 1) ONE_MARK_US else ZERO_MARK_US
            out[i++] = UNIT_US
        }
        val used = out.sum()
        if (used < FRAME_PERIOD_US) out[out.lastIndex] += FRAME_PERIOD_US - used
        return out
    }

    /** The full burst handed to ConsumerIrManager.transmit(): [frames] identical frames back to back. */
    fun pattern(code: SonyCode, frames: Int = MIN_FRAMES): IntArray {
        require(frames >= 1)
        val f = frame(code)
        return IntArray(f.size * frames) { f[it % f.size] }
    }

    fun durationMicros(pattern: IntArray): Long = pattern.fold(0L) { acc, v -> acc + v }

    /** Bit k (0 = first bit on the air). */
    private fun airBit(code: SonyCode, k: Int): Int = (code.data shr (code.bits - 1 - k)) and 1

    /** 7-bit Sony "command" field decoded from the transmitted bits (LSB first on air). */
    fun command(code: SonyCode): Int {
        var v = 0
        for (k in 0 until 7) v = v or (airBit(code, k) shl k)
        return v
    }

    /** Sony "device"/address field: 5 bits (12-bit), 8 bits (15-bit), or 5 + 8 extended (20-bit, returned combined). */
    fun device(code: SonyCode): Int {
        var v = 0
        for (k in 7 until code.bits) v = v or (airBit(code, k) shl (k - 7))
        return v
    }
}
