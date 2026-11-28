package sy.alkhat.pos.ui.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import sy.alkhat.pos.data.local.AppDatabase

class LogViewModel(db: AppDatabase) : ViewModel() {
    val operations = db.operations().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
