package sy.alkhat.pos.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import sy.alkhat.pos.data.local.AppDatabase
import sy.alkhat.pos.data.local.SettingsStore

class HomeViewModel(
    db: AppDatabase,
    settings: SettingsStore,
) : ViewModel() {
    val ui = combine(settings.flow, db.operations().observeDueCommission()) { s, due ->
        Triple(s.demoMode, due, s.termsAccepted)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Triple(true, 0L, false))
}
