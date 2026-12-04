package com.kicklite.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kicklite.data.local.ThemePreferences
import com.kicklite.domain.model.ThemePreference
import com.kicklite.domain.usecase.GetThemePreferenceUseCase
import com.kicklite.domain.usecase.SaveThemePreferenceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ThemeViewModel @Inject constructor(
    getThemePreferenceUseCase: GetThemePreferenceUseCase,
    private val saveThemePreferenceUseCase: SaveThemePreferenceUseCase,
    private val themePreferences: ThemePreferences
) : ViewModel() {

    private val _themePreference = MutableStateFlow(ThemePreference.AUTO)
    val themePreference: StateFlow<ThemePreference> = _themePreference.asStateFlow()

    private val _paletteId = MutableStateFlow("forest")
    val paletteId: StateFlow<String> = _paletteId.asStateFlow()
    private val _dynamicColor = MutableStateFlow(false)
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()
    private val _amoled = MutableStateFlow(false)
    val amoled: StateFlow<Boolean> = _amoled.asStateFlow()

    init {
        viewModelScope.launch {
            themePreferences.getPaletteId().collect { _paletteId.value = it ?: "forest" }
        }
        viewModelScope.launch { themePreferences.getDynamicColor().collect { _dynamicColor.value = it } }
        viewModelScope.launch { themePreferences.getAmoled().collect { _amoled.value = it } }
        viewModelScope.launch {
            getThemePreferenceUseCase().collect { preference ->
                _themePreference.value = preference
            }
        }
    }

    fun updateThemePreference(themePreference: ThemePreference) {
        viewModelScope.launch {
            _themePreference.value = themePreference
            saveThemePreferenceUseCase(themePreference)
        }
    }

    fun updatePalette(id: String) {
        _paletteId.value = id
        viewModelScope.launch { themePreferences.savePaletteId(id) }
    }

    fun updateDynamicColor(enabled: Boolean) {
        _dynamicColor.value = enabled
        viewModelScope.launch { themePreferences.saveDynamicColor(enabled) }
    }

    fun updateAmoled(enabled: Boolean) {
        _amoled.value = enabled
        viewModelScope.launch { themePreferences.saveAmoled(enabled) }
    }
}
