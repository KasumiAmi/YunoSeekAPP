package asia.ownbangdream.yunoseek.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repo: SettingsRepository
) : ViewModel() {

    val state: StateFlow<Settings> = repo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    fun cycleThemeMode() = viewModelScope.launch {
        val next = when (state.value.themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        repo.setThemeMode(next)
    }

    fun cycleLocale() = viewModelScope.launch {
        val next = when (state.value.locale) {
            Locale.ZH_CN -> Locale.ZH_HK
            Locale.ZH_HK -> Locale.ZH_TW
            Locale.ZH_TW -> Locale.JA_JP
            Locale.JA_JP -> Locale.ZH_CN
        }
        repo.setLocale(next)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        repo.setThemeMode(mode)
    }

    fun setLocale(locale: Locale) = viewModelScope.launch {
        repo.setLocale(locale)
    }

    fun toggleLiquidGlass() = viewModelScope.launch {
        repo.setLiquidGlassEnabled(!state.value.liquidGlassEnabled)
    }
}
