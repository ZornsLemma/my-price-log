package app.zornslemma.mypricelog.app

import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class EnvironmentManager {
    private val _localeFlow = MutableStateFlow(Locale.getDefault())

    val localeFlow = _localeFlow.asStateFlow()

    fun updateLocale(locale: Locale) {
        if (_localeFlow.value != locale) {
            _localeFlow.value = locale
        }
    }
}
