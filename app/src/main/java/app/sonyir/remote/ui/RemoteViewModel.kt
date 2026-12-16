package app.sonyir.remote.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.sonyir.remote.data.RemoteSection
import app.sonyir.remote.data.RemoteSettings
import app.sonyir.remote.data.RemoteSettingsRepository
import app.sonyir.remote.ir.DeviceCompatibilityChecker
import app.sonyir.remote.ir.InfraredManager
import app.sonyir.remote.ir.IrCapability
import app.sonyir.remote.ir.SonyCommand
import app.sonyir.remote.ir.SonyCommandRepository
import app.sonyir.remote.ir.SonyIRProtocol
import app.sonyir.remote.ir.SonyProfile
import app.sonyir.remote.ir.TransmitResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DiagnosticEntry(
    val time: String,
    val command: SonyCommand,
    val profileName: String,
    val code: String,
    val carrierHz: Int,
    val frames: Int,
    val patternLength: Int,
    val outcome: String,
    val ok: Boolean,
)

class RemoteViewModel(app: Application) : AndroidViewModel(app) {

    private val infrared = InfraredManager(app)
    private val settingsRepo = RemoteSettingsRepository(app)

    val capability: IrCapability = DeviceCompatibilityChecker(app).check()
    val settings: StateFlow<RemoteSettings> = settingsRepo.settings

    private val _diagnostics = MutableStateFlow<List<DiagnosticEntry>>(emptyList())
    val diagnostics: StateFlow<List<DiagnosticEntry>> = _diagnostics.asStateFlow()

    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    private var holdJob: Job? = null
    private val clock = SimpleDateFormat("HH:mm:ss", Locale.US)

    val profile: SonyProfile get() = SonyCommandRepository.profile(settings.value.profileId)

    /** Finger down on a key. Repeatable keys keep sending while held (if enabled). */
    fun keyDown(command: SonyCommand) {
        holdJob?.cancel()
        // The first press is never cancelled, so even a very quick tap is always transmitted.
        viewModelScope.launch { send(command) }
        if (command.repeatable && settings.value.longPressRepeat) {
            holdJob = viewModelScope.launch {
                delay(HOLD_DELAY_MS)
                while (isActive) {
                    send(command)
                    delay(REPEAT_GAP_MS)
                }
            }
        }
    }

    /** Finger up: stop any repeat (the burst in progress finishes on its own). */
    fun keyUp() {
        holdJob?.let { job -> if (job.isActive) job.cancel() }
        holdJob = null
    }

    /** Sends one press with [profileOverride] or the selected profile; also used by test mode. */
    suspend fun send(command: SonyCommand, profileOverride: SonyProfile? = null): TransmitResult {
        val p = profileOverride ?: profile
        val code = p.codes[command]
            ?: return TransmitResult.Failed("${command.label} has no verified code in ${p.name}").also {
                _status.value = it.message
            }
        val carrier = capability.carrierFor(p.carrierHz)
        val pattern = SonyIRProtocol.pattern(code, p.frames)
        val result = infrared.transmit(carrier, pattern)
        val (outcome, ok) = when (result) {
            is TransmitResult.Sent -> "Sent · ${carrier / 1000.0} kHz · ${result.patternMicros / 1000} ms" to true
            TransmitResult.NoEmitter -> "No IR emitter – nothing was sent" to false
            is TransmitResult.Failed -> "Error: ${result.message}" to false
        }
        _status.value = "${command.label}: $outcome"
        val entry = DiagnosticEntry(
            time = clock.format(Date()), command = command, profileName = p.name,
            code = "${code.hex} / ${code.bits}-bit (cmd ${SonyIRProtocol.command(code)}, dev 0x" +
                SonyIRProtocol.device(code).toString(16).uppercase() + ")",
            carrierHz = carrier, frames = p.frames, patternLength = pattern.size,
            outcome = outcome, ok = ok,
        )
        _diagnostics.value = (listOf(entry) + _diagnostics.value).take(MAX_LOG)
        return result
    }

    fun sendOnce(command: SonyCommand, profileOverride: SonyProfile? = null) {
        viewModelScope.launch { send(command, profileOverride) }
    }

    fun clearDiagnostics() { _diagnostics.value = emptyList() }

    // ---- settings ----
    fun selectProfile(id: String) = settingsRepo.update { it.copy(profileId = id) }
    fun setHaptics(on: Boolean) = settingsRepo.update { it.copy(haptics = on) }
    fun setLongPressRepeat(on: Boolean) = settingsRepo.update { it.copy(longPressRepeat = on) }

    fun toggleFavorite(c: SonyCommand) = settingsRepo.update {
        it.copy(favorites = if (c in it.favorites) it.favorites - c else it.favorites + c)
    }

    fun setSectionVisible(s: RemoteSection, visible: Boolean) = settingsRepo.update {
        it.copy(hiddenSections = if (visible) it.hiddenSections - s else it.hiddenSections + s)
    }

    fun moveSection(s: RemoteSection, delta: Int) = settingsRepo.update {
        val list = it.sectionOrder.toMutableList()
        val i = list.indexOf(s)
        val j = (i + delta).coerceIn(0, list.lastIndex)
        if (i < 0 || i == j) it else {
            list.removeAt(i)
            list.add(j, s)
            it.copy(sectionOrder = list)
        }
    }

    private companion object {
        const val HOLD_DELAY_MS = 350L
        const val REPEAT_GAP_MS = 20L
        const val MAX_LOG = 60
    }
}
