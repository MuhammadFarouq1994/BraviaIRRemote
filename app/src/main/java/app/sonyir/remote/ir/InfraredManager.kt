package app.sonyir.remote.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface TransmitResult {
    /** The phone accepted and emitted the pattern. This does NOT prove the TV received it. */
    data class Sent(val carrierHz: Int, val patternMicros: Long, val wallMillis: Long) : TransmitResult
    data object NoEmitter : TransmitResult
    data class Failed(val message: String) : TransmitResult
}

/** The only class that touches the IR hardware. Transmissions are serialized off the main thread. */
class InfraredManager(context: Context) {

    private val ir: ConsumerIrManager? = try {
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
    } catch (t: Throwable) {
        null
    }
    private val lock = Mutex()

    suspend fun transmit(carrierHz: Int, pattern: IntArray): TransmitResult = withContext(Dispatchers.IO) {
        lock.withLock {
            val manager = ir
            if (manager == null || !runCatching { manager.hasIrEmitter() }.getOrDefault(false)) {
                return@withLock TransmitResult.NoEmitter
            }
            try {
                val start = SystemClock.elapsedRealtime()
                manager.transmit(carrierHz, pattern) // blocks until the burst has been sent
                TransmitResult.Sent(carrierHz, SonyIRProtocol.durationMicros(pattern), SystemClock.elapsedRealtime() - start)
            } catch (t: Throwable) {
                TransmitResult.Failed(t.message ?: t.javaClass.simpleName)
            }
        }
    }
}
