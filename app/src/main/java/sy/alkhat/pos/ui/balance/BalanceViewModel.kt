package sy.alkhat.pos.ui.balance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import sy.alkhat.pos.data.local.AppSettings
import sy.alkhat.pos.data.local.SecretKind
import sy.alkhat.pos.data.local.SecretStore
import sy.alkhat.pos.data.local.SettingsStore
import sy.alkhat.pos.data.telephony.SimRepository
import sy.alkhat.pos.data.telephony.UssdExecutor
import sy.alkhat.pos.data.telephony.UssdOutcome
import sy.alkhat.pos.domain.InquiryCode
import sy.alkhat.pos.domain.UssdMode
import sy.alkhat.pos.domain.UssdRenderer
import sy.alkhat.pos.domain.UssdVars

data class BalanceUi(
    val loading: Boolean = false,
    val title: String? = null,
    val text: String? = null,
    val notice: String? = null,
)

class BalanceViewModel(
    settingsStore: SettingsStore,
    private val sims: SimRepository,
    private val ussd: UssdExecutor,
    private val secrets: SecretStore,
) : ViewModel() {

    private val _ui = MutableStateFlow(BalanceUi())
    val ui: StateFlow<BalanceUi> = _ui

    val settings: StateFlow<AppSettings?> = settingsStore.flow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun query(item: InquiryCode, hasPermission: Boolean) {
        val s = settings.value ?: return
        if (_ui.value.loading) return
        val title = "${item.operator.arabicName} — ${item.label}"
        val vars = UssdVars(
            pin = secrets.get(item.operator, SecretKind.PIN),
            dist = secrets.get(item.operator, SecretKind.DIST),
        )
        viewModelScope.launch {
            if (s.demoMode) {
                val shown = UssdRenderer.render(item.template, vars, maskSecrets = true)
                _ui.value = BalanceUi(title = title, text = "وضع تجريبي: الكود الذي كان سيُنفَّذ:\n$shown")
                return@launch
            }
            val missing = UssdRenderer.missingSecrets(item.template, vars)
            if (missing.isNotEmpty()) {
                _ui.value = BalanceUi(notice = "أدخل ${missing.joinToString(" و")} لـ ${item.operator.arabicName} من الإعدادات")
                return@launch
            }
            if (!hasPermission) {
                _ui.value = BalanceUi(notice = "يلزم منح صلاحية الهاتف والمكالمات")
                return@launch
            }
            val sim = sims.pickSubscription(item.operator, s.syriatelSubId, s.mtnSubId)
            if (sim == null) {
                _ui.value = BalanceUi(notice = "لم أجد شريحة ${item.operator.arabicName}. اربطها من الإعدادات.")
                return@launch
            }
            _ui.value = BalanceUi(loading = true, title = title)
            val outcome = ussd.execute(UssdRenderer.render(item.template, vars), UssdMode.DIRECT, sim.subscriptionId)
            val text = when (outcome) {
                is UssdOutcome.DirectReply -> outcome.text
                is UssdOutcome.DirectFailed -> "فشل الاستعلام: ${outcome.reason}"
                UssdOutcome.MenuOpened -> "فُتحت قائمة الشركة."
                is UssdOutcome.Error -> "خطأ: ${outcome.message}"
            }
            _ui.update { it.copy(loading = false, text = text) }
        }
    }
}
