package sy.alkhat.pos.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import sy.alkhat.pos.data.local.AppSettings
import sy.alkhat.pos.data.local.SecretKind
import sy.alkhat.pos.data.local.SecretStore
import sy.alkhat.pos.data.local.SettingsStore
import sy.alkhat.pos.domain.Operator
import sy.alkhat.pos.data.telephony.SimRepository
import sy.alkhat.pos.data.telephony.SimSlot

class SettingsViewModel(
    private val settings: SettingsStore,
    private val sims: SimRepository,
    private val secrets: SecretStore,
) : ViewModel() {

    private val simList = MutableStateFlow(sims.listSims())

    val state = combine(settings.flow, simList) { app, list -> app to list }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            Pair<AppSettings?, List<SimSlot>>(null, emptyList()),
        )

    fun refresh() {
        simList.value = sims.listSims()
    }

    fun setDemo(v: Boolean) = viewModelScope.launch { settings.setDemo(v) }
    fun setAccount(v: String) = viewModelScope.launch { settings.setAccount(v) }
    fun setOwner(v: String) = viewModelScope.launch { settings.setOwner(v) }
    fun setPercent(v: String) = viewModelScope.launch {
        v.replace(',', '.').toDoubleOrNull()?.let { settings.setPercent(it) }
    }
    fun setSySub(id: Int) = viewModelScope.launch { settings.setSyriatelSub(id) }
    fun setMtnSub(id: Int) = viewModelScope.launch { settings.setMtnSub(id) }
    fun setTemplate(id: String, t: String) = viewModelScope.launch { settings.setCodeTemplate(id, t) }
    fun setEnabled(id: String, e: Boolean) = viewModelScope.launch { settings.setCodeEnabled(id, e) }

    fun hasSecret(op: Operator, kind: SecretKind): Boolean = secrets.has(op, kind)
    fun saveSecret(op: Operator, kind: SecretKind, value: String) = secrets.set(op, kind, value)

    fun currentSims(): List<SimSlot> = sims.listSims()
}
