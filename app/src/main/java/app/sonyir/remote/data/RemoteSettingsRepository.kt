package app.sonyir.remote.data

import android.content.Context
import app.sonyir.remote.ir.SonyCommand
import app.sonyir.remote.ir.SonyCommandRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class RemoteSection(val label: String) {
    FAVORITES("Favorites"),
    NAVIGATION("Navigation pad"),
    CONTROLS("Home · Back · Menu · Input"),
    VOLUME("Volume & channels"),
    MEDIA("Media controls"),
    INPUTS("HDMI inputs"),
    NUMBERS("Number pad"),
}

data class RemoteSettings(
    val profileId: String = SonyCommandRepository.defaultProfile.id,
    val haptics: Boolean = true,
    val longPressRepeat: Boolean = true,
    val favorites: List<SonyCommand> = emptyList(),
    val sectionOrder: List<RemoteSection> = RemoteSection.entries.toList(),
    val hiddenSections: Set<RemoteSection> = setOf(RemoteSection.NUMBERS),
) {
    val visibleSections: List<RemoteSection> get() = sectionOrder.filterNot { it in hiddenSections }
}

/** Persists user preferences in SharedPreferences and exposes them as a StateFlow. */
class RemoteSettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("remote_settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<RemoteSettings> = _settings.asStateFlow()

    fun update(transform: (RemoteSettings) -> RemoteSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        save(next)
    }

    private fun load(): RemoteSettings {
        val d = RemoteSettings()
        val order = prefs.getString(KEY_ORDER, null)?.let { decodeSections(it) }.orEmpty()
        // Keep any sections added in later versions.
        val fullOrder = order + RemoteSection.entries.filterNot { it in order }
        return RemoteSettings(
            profileId = prefs.getString(KEY_PROFILE, d.profileId) ?: d.profileId,
            haptics = prefs.getBoolean(KEY_HAPTICS, d.haptics),
            longPressRepeat = prefs.getBoolean(KEY_REPEAT, d.longPressRepeat),
            favorites = prefs.getString(KEY_FAVORITES, null)?.let { decodeCommands(it) } ?: d.favorites,
            sectionOrder = fullOrder,
            hiddenSections = prefs.getString(KEY_HIDDEN, null)?.let { decodeSections(it).toSet() } ?: d.hiddenSections,
        )
    }

    private fun save(s: RemoteSettings) {
        prefs.edit()
            .putString(KEY_PROFILE, s.profileId)
            .putBoolean(KEY_HAPTICS, s.haptics)
            .putBoolean(KEY_REPEAT, s.longPressRepeat)
            .putString(KEY_FAVORITES, s.favorites.joinToString(",") { it.name })
            .putString(KEY_ORDER, s.sectionOrder.joinToString(",") { it.name })
            .putString(KEY_HIDDEN, s.hiddenSections.joinToString(",") { it.name })
            .apply()
    }

    private fun decodeCommands(raw: String): List<SonyCommand> =
        raw.split(',').mapNotNull { n -> SonyCommand.entries.firstOrNull { it.name == n } }

    private fun decodeSections(raw: String): List<RemoteSection> =
        raw.split(',').mapNotNull { n -> RemoteSection.entries.firstOrNull { it.name == n } }

    private companion object {
        const val KEY_PROFILE = "profile"
        const val KEY_HAPTICS = "haptics"
        const val KEY_REPEAT = "long_press_repeat"
        const val KEY_FAVORITES = "favorites"
        const val KEY_ORDER = "section_order"
        const val KEY_HIDDEN = "hidden_sections"
    }
}
