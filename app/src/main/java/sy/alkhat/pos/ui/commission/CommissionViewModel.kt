package sy.alkhat.pos.ui.commission

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import sy.alkhat.pos.data.local.AppDatabase
import sy.alkhat.pos.data.local.CommissionBatchEntity
import sy.alkhat.pos.data.local.SecretKind
import sy.alkhat.pos.data.local.SecretStore
import sy.alkhat.pos.data.local.SettingsStore
import sy.alkhat.pos.data.telephony.SimRepository
import sy.alkhat.pos.data.telephony.UssdExecutor
import sy.alkhat.pos.domain.CommissionState
import sy.alkhat.pos.domain.PhoneValidator
import sy.alkhat.pos.domain.ServiceType
import sy.alkhat.pos.domain.UssdMode
import sy.alkhat.pos.domain.UssdRenderer
import sy.alkhat.pos.domain.UssdVars

data class CommissionUi(
    val due: Long = 0,
    val account: String = "",
    val demo: Boolean = true,
    val message: String? = null,
    val sending: Boolean = false,
)

class CommissionViewModel(
    private val db: AppDatabase,
    settingsStore: SettingsStore,
    private val sims: SimRepository,
    private val ussd: UssdExecutor,
    private val secrets: SecretStore,
) : ViewModel() {

    private val message = MutableStateFlow<String?>(null)
    private val sending = MutableStateFlow(false)

    val state = combine(
        db.operations().observeDueCommission(),
        settingsStore.flow,
        message,
        sending,
        db.batches().observeAll(),
    ) { due, settings, msg, send, batches ->
        CommissionUi(
            due = due,
            account = settings.commissionAccount,
            demo = settings.demoMode,
            message = msg,
            sending = send,
        ) to batches
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        CommissionUi() to emptyList(),
    )

    fun sendDue(hasPermission: Boolean, percent: Double, codes: List<sy.alkhat.pos.domain.UssdCode>, sySub: Int, mtnSub: Int) {
        viewModelScope.launch {
            val dueRows = db.operations().dueOperations()
            val total = dueRows.sumOf { it.commission }
            if (total <= 0) {
                message.value = "لا توجد عمولة مستحقة"
                return@launch
            }
            val account = state.value.first.account
            val check = PhoneValidator.check(account)
            if (check.error != null || check.operator == null) {
                message.value = "عيّن رقم حساب العمولة من الإعدادات (10 خانات صحيحة)"
                return@launch
            }
            if (state.value.first.demo) {
                message.value = "الوضع التجريبي: لن يُرسل أي كود. العمولة ما زالت مستحقة."
                return@launch
            }
            if (!hasPermission) {
                message.value = "يلزم صلاحية المكالمات"
                return@launch
            }
            val sim = sims.pickSubscription(check.operator, sySub, mtnSub)
            if (sim == null) {
                message.value = "لا توجد شريحة مناسبة لإرسال العمولة"
                return@launch
            }
            val cashCode = codes.firstOrNull {
                it.operator == check.operator &&
                    it.service == ServiceType.CASH &&
                    it.enabled &&
                    UssdRenderer.isConfigured(it.template)
            }
            if (cashCode == null) {
                message.value = "لا يوجد كود كاش لحساب العمولة"
                return@launch
            }
            val vars = UssdVars(
                number = account,
                amount = total,
                pin = secrets.get(check.operator, SecretKind.PIN),
                dist = secrets.get(check.operator, SecretKind.DIST),
            )
            val missing = UssdRenderer.missingSecrets(cashCode.template, vars)
            if (missing.isNotEmpty()) {
                message.value = "أدخل ${missing.joinToString(" و")} لـ ${check.operator.arabicName} من الإعدادات"
                return@launch
            }
            sending.value = true
            val rendered = UssdRenderer.render(cashCode.template, vars, maskSecrets = true)
            val outcome = ussd.execute(UssdRenderer.render(cashCode.template, vars), cashCode.mode, sim.subscriptionId)
            db.batches().insert(
                CommissionBatchEntity(
                    createdAt = System.currentTimeMillis(),
                    amount = total,
                    destination = account,
                    simLabel = sim.displayName,
                    note = "$rendered | $outcome | نسبة $percent%",
                    state = CommissionState.SENT_WAITING.name,
                ),
            )
            db.operations().markCommission(
                dueRows.map { it.id },
                CommissionState.SENT_WAITING.name,
                System.currentTimeMillis(),
            )
            sending.value = false
            message.value = if (cashCode.mode == UssdMode.MENU) {
                "فُتحت قائمة الكاش. أكمل تحويل $total ل.س إلى $account ثم تأكد من وصولها لاحقاً. المستخدم لا يستطيع تعليمها مستلمة."
            } else {
                "أُرسل طلب العمولة. المبلغ $total ل.س إلى $account. بانتظار تأكيد الاستلام من الأدمن (المرحلة 2)."
            }
        }
    }

    fun clearMessage() {
        message.value = null
    }
}
