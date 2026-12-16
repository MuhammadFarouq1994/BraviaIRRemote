package app.sonyir.remote.ir

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.ConsumerIrManager

/** What the phone's IR hardware reports. Nothing here is simulated. */
data class IrCapability(
    val featureDeclared: Boolean,
    val serviceAvailable: Boolean,
    val hasEmitter: Boolean,
    /** null = the phone did not report its carrier ranges. */
    val carrierRanges: List<IntRange>?,
    val error: String? = null,
) {
    val canTransmit: Boolean get() = serviceAvailable && hasEmitter

    /** True if [hz] is inside a reported range, or the phone does not report ranges. */
    fun supportsCarrier(hz: Int): Boolean = carrierRanges == null || carrierRanges.any { hz in it }

    /** [preferred] if supported, otherwise the nearest frequency the phone says it can produce. */
    fun carrierFor(preferred: Int): Int {
        val ranges = carrierRanges
        if (ranges.isNullOrEmpty() || supportsCarrier(preferred)) return preferred
        return ranges
            .map { preferred.coerceIn(it.first, it.last) }
            .minByOrNull { kotlin.math.abs(it - preferred) } ?: preferred
    }

    fun describeRanges(): String = when {
        carrierRanges == null -> "not reported by this phone"
        carrierRanges.isEmpty() -> "none reported"
        else -> carrierRanges.joinToString { r ->
            if (r.first == r.last) "${r.first / 1000.0} kHz" else "${r.first / 1000.0}–${r.last / 1000.0} kHz"
        }
    }
}

class DeviceCompatibilityChecker(private val context: Context) {

    fun check(): IrCapability {
        val feature = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CONSUMER_IR)
        val manager = try {
            context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
        } catch (t: Throwable) {
            return IrCapability(feature, false, false, null, "Could not open the IR service: ${t.message}")
        }
        if (manager == null) return IrCapability(feature, false, false, null)

        val hasEmitter = try { manager.hasIrEmitter() } catch (t: Throwable) {
            return IrCapability(feature, true, false, null, "hasIrEmitter() failed: ${t.message}")
        }
        val ranges = if (!hasEmitter) null else try {
            manager.carrierFrequencies?.map { it.minFrequency..it.maxFrequency }
        } catch (t: Throwable) {
            null
        }
        return IrCapability(feature, true, hasEmitter, ranges)
    }
}
