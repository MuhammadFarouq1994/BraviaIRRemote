package app.sonyir.remote.ir

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SonyIRProtocolTest {

    @Test fun powerDecodesToCommand21Device1() {
        val c = SonyCommandRepository.BRAVIA_CODES.getValue(SonyCommand.POWER)
        assertEquals(21, SonyIRProtocol.command(c))
        assertEquals(1, SonyIRProtocol.device(c))
    }

    @Test fun discretePowerOnMatchesSonySupportValue() {
        // Sony support: SIRCS category 0x01, data 0x2E
        val c = SonyCommandRepository.BRAVIA_CODES.getValue(SonyCommand.POWER_ON)
        assertEquals(0x2E, SonyIRProtocol.command(c))
        assertEquals(0x01, SonyIRProtocol.device(c))
    }

    @Test fun returnIs15BitDevice0x97() {
        val c = SonyCommandRepository.BRAVIA_CODES.getValue(SonyCommand.BACK)
        assertEquals(35, SonyIRProtocol.command(c))
        assertEquals(0x97, SonyIRProtocol.device(c))
    }

    @Test fun frameTimingFollowsSirc() {
        val f = SonyIRProtocol.frame(SonyCode(0xA90, 12)) // 1010 1001 0000
        assertEquals(2 + 24, f.size)
        assertEquals(2400, f[0]); assertEquals(600, f[1])
        assertEquals(1200, f[2]); assertEquals(600, f[4]); assertEquals(1200, f[6])
        assertEquals(45_000, f.sum())
    }

    @Test fun patternRepeatsFrames() {
        val p = SonyIRProtocol.pattern(SonyCode(0x490, 12), 3)
        assertEquals(26 * 3, p.size)
        assertEquals(135_000L, SonyIRProtocol.durationMicros(p))
        assertTrue(p.all { it > 0 })
    }

    @Test fun everyCodeIsValidSirc() {
        for ((cmd, code) in SonyCommandRepository.BRAVIA_CODES) {
            assertTrue("$cmd bits", code.bits == 12 || code.bits == 15)
            val d = SonyIRProtocol.device(code)
            assertTrue("$cmd device $d", d in setOf(0x01, 0x97, 0xA4, 0x77, 0x1A))
            assertEquals("$cmd frame", 45_000, SonyIRProtocol.frame(code).sum())
        }
    }
}
