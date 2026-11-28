package sy.alkhat.pos.ui.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import sy.alkhat.pos.data.local.SettingsStore

class WelcomeViewModel(private val settings: SettingsStore) : ViewModel() {
    val accepted: StateFlow<Boolean?> = settings.flow
        .map { it.termsAccepted }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun accept() {
        viewModelScope.launch { settings.acceptTerms() }
    }
}
