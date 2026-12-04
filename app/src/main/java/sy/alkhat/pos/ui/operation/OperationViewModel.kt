package sy.alkhat.pos.ui.operation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import sy.alkhat.pos.data.local.AppDatabase
import sy.alkhat.pos.data.local.OperationEntity
import sy.alkhat.pos.data.local.SecretKind
import sy.alkhat.pos.data.local.SecretStore
import sy.alkhat.pos.data.local.SettingsStore
import sy.alkhat.pos.data.telephony.SimRepository
import sy.alkhat.pos.data.telephony.SimSlot
import sy.alkhat.pos.data.telephony.UssdExecutor
import sy.alkhat.pos.data.telephony.UssdOutcome
import sy.alkhat.pos.domain.CommissionCalc
import sy.alkhat.pos.domain.CommissionState
import sy.alkhat.pos.domain.Denominations
import sy.alkhat.pos.domain.OperationStatus
import sy.alkhat.pos.domain.Operator
import sy.alkhat.pos.domain.PhoneValidator
import sy.alkhat.pos.domain.ServiceType
import sy.alkhat.pos.domain.UssdCode
import sy.alkhat.pos.domain.UssdRenderer
import sy.alkhat.pos.domain.UssdVars

enum class OpStep { NUMBER, SERVICE, AMOUNT, CONFIRM, RESULT }

data class OperationUi(
    val step: OpStep = OpStep.NUMBER,
    val phone: String = "",
    val phoneError: String? = null,
    val operator: Operator? = null,
    val service: ServiceType? = null,
    val amountText: String = "",
    val selectedCodeId: String? = null,
    val executing: Boolean = false,
    val lastId: Long? = null,
    val status: OperationStatus? = null,
    val response: String = "",
    val notice: String? = null,
    val simLabel: String? = null,
)

class OperationViewModel(
    private val db: AppDatabase,
    settingsStore: SettingsStore,
    private val sims: SimRepository,
    private val ussd: UssdExecutor,
    private val secrets: SecretStore,
) : ViewModel() {

    private val draft = MutableStateFlow(OperationUi())

    val state: StateFlow<Pair<OperationUi, sy.alkhat.pos.data.local.AppSettings?>> =
        combine(draft, settingsStore.flow) { ui, settings -> ui to settings }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), draft.value to null)

    fun setPhone(value: String) {
        val digits = value.filter { it.isDigit() }.take(10)
        val check = PhoneValidator.check(digits)
        draft.update {
            it.copy(
                phone = digits,
                phoneError = if (digits.length == 10) check.error else null,
                operator = check.operator,
            )
        }
    }

    fun goService() {
        val check = PhoneValidator.check(draft.value.phone)
        if (check.error != null) {
            draft.update { it.copy(phoneError = check.error) }
            return
        }
        draft.update { it.copy(step = OpStep.SERVICE, operator = check.operator, phone = check.normalized) }
    }

    fun chooseService(service: ServiceType) {
        draft.update { it.copy(service = service, step = OpStep.AMOUNT, selectedCodeId = null, amountText = "", notice = null) }
    }

    fun setAmount(value: String) {
        draft.update { it.copy(amountText = value.filter { ch -> ch.isDigit() }.take(9)) }
    }

    fun pickCode(id: String) {
        draft.update { it.copy(selectedCodeId = id) }
    }

    fun goConfirm(settings: sy.alkhat.pos.data.local.AppSettings) {
        val codes = settings.codes
        val op = draft.value.operator ?: return
        val service = draft.value.service ?: return
        val amount = draft.value.amountText.toLongOrNull() ?: 0L
        if (service == ServiceType.UNITS) {
            if (Denominations.of(op).none { it.face == amount }) {
                draft.update { it.copy(notice = "اختر فئة من القائمة") }
                return
            }
        } else if (amount < 1) {
            draft.update { it.copy(notice = "أدخل مبلغاً صحيحاً") }
            return
        }
        val available = availableCodes(codes, op, service)
        val chosen = available.firstOrNull { it.id == draft.value.selectedCodeId && it.enabled && UssdRenderer.isConfigured(it.template) }
            ?: available.firstOrNull { it.isPrimary && it.enabled && UssdRenderer.isConfigured(it.template) }
            ?: available.firstOrNull { it.enabled && UssdRenderer.isConfigured(it.template) }
        if (chosen == null) {
            draft.update { it.copy(notice = "هذه الخدمة غير مفعّلة بعد. أضف الكود من الإعدادات.") }
            return
        }
        val sim = sims.pickSubscription(op, settings.syriatelSubId, settings.mtnSubId)
        if (!settings.demoMode) {
            if (sim == null) {
                draft.update { it.copy(notice = "لم أجد شريحة ${op.arabicName}. اربطها من الإعدادات.") }
                return
            }
            val missing = UssdRenderer.missingSecrets(chosen.template, secretVars(op))
            if (missing.isNotEmpty()) {
                draft.update { it.copy(notice = "أدخل ${missing.joinToString(" و")} لـ ${op.arabicName} من الإعدادات.") }
                return
            }
        }
        draft.update {
            it.copy(
                selectedCodeId = chosen.id,
                step = OpStep.CONFIRM,
                notice = null,
                amountText = amount.toString(),
                simLabel = sim?.displayName,
            )
        }
    }

    private fun secretVars(operator: Operator, number: String = "", amount: Long = 0, category: Long = 0) = UssdVars(
        number = number,
        amount = amount,
        category = category,
        pin = secrets.get(operator, SecretKind.PIN),
        dist = secrets.get(operator, SecretKind.DIST),
    )

    fun back() {
        draft.update {
            val prev = when (it.step) {
                OpStep.NUMBER -> OpStep.NUMBER
                OpStep.SERVICE -> OpStep.NUMBER
                OpStep.AMOUNT -> OpStep.SERVICE
                OpStep.CONFIRM -> OpStep.AMOUNT
                OpStep.RESULT -> OpStep.CONFIRM
            }
            it.copy(step = prev, notice = null)
        }
    }

    fun reset() {
        draft.value = OperationUi()
    }

    fun availableCodes(codes: List<UssdCode>, operator: Operator, service: ServiceType): List<UssdCode> {
        return codes.filter { it.operator == operator && it.service == service }
    }

    fun visibleServices(codes: List<UssdCode>, operator: Operator): List<ServiceType> {
        return ServiceType.entries.filter { service ->
            codes.any {
                it.operator == operator &&
                    it.service == service &&
                    it.enabled &&
                    UssdRenderer.isConfigured(it.template)
            }
        }
    }

    fun execute(
        settings: sy.alkhat.pos.data.local.AppSettings,
        hasPermission: Boolean,
    ) {
        val ui = draft.value
        val operator = ui.operator ?: return
        val service = ui.service ?: return
        val amount = ui.amountText.toLongOrNull() ?: return
        val code = settings.codes.firstOrNull { it.id == ui.selectedCodeId } ?: return
        val vars = secretVars(
            operator,
            number = ui.phone,
            amount = amount,
            category = if (service == ServiceType.UNITS) amount else 0L,
        )
        // النسخة المخفية هي الوحيدة التي تُعرض وتُحفظ في السجل.
        val rendered = UssdRenderer.render(code.template, vars, maskSecrets = true)
        val commission = CommissionCalc.of(amount, settings.commissionPercent)
        val sim = sims.pickSubscription(operator, settings.syriatelSubId, settings.mtnSubId)

        viewModelScope.launch {
            draft.update { it.copy(executing = true, notice = null) }
            if (settings.demoMode) {
                val id = save(
                    ui, operator, service, amount, commission, settings.commissionPercent,
                    code, rendered, sim, OperationStatus.DEMO, "وضع تجريبي: لم يُرسل الكود",
                    CommissionState.NONE,
                )
                draft.update {
                    it.copy(
                        executing = false,
                        step = OpStep.RESULT,
                        lastId = id,
                        status = OperationStatus.DEMO,
                        response = "الكود الذي كان سيُنفَّذ:\n$rendered",
                    )
                }
                return@launch
            }
            if (!hasPermission) {
                draft.update { it.copy(executing = false, notice = "يلزم منح صلاحية الهاتف والمكالمات") }
                return@launch
            }
            if (sim == null) {
                draft.update { it.copy(executing = false, notice = "لا توجد شريحة متاحة") }
                return@launch
            }
            val missing = UssdRenderer.missingSecrets(code.template, vars)
            if (missing.isNotEmpty()) {
                draft.update { it.copy(executing = false, notice = "أدخل ${missing.joinToString(" و")} من الإعدادات") }
                return@launch
            }
            val outcome = ussd.execute(UssdRenderer.render(code.template, vars), code.mode, sim.subscriptionId)
            val (status, response, commissionState) = when (outcome) {
                is UssdOutcome.DirectReply -> Triple(
                    OperationStatus.UNKNOWN,
                    outcome.text,
                    CommissionState.NONE,
                )
                is UssdOutcome.DirectFailed -> Triple(
                    OperationStatus.FAILED,
                    outcome.reason,
                    CommissionState.NONE,
                )
                UssdOutcome.MenuOpened -> Triple(
                    OperationStatus.UNKNOWN,
                    "فُتحت قائمة الشركة. أكمل يدوياً ثم حدّد النتيجة. لن يُعاد الإرسال تلقائياً.",
                    CommissionState.NONE,
                )
                is UssdOutcome.Error -> Triple(
                    OperationStatus.FAILED,
                    outcome.message,
                    CommissionState.NONE,
                )
            }
            val id = save(
                ui, operator, service, amount, commission, settings.commissionPercent,
                code, rendered, sim, status, response, commissionState,
            )
            draft.update {
                it.copy(
                    executing = false,
                    step = OpStep.RESULT,
                    lastId = id,
                    status = status,
                    response = response,
                )
            }
        }
    }

    fun markResult(status: OperationStatus) {
        if (status == OperationStatus.UNKNOWN) {
            // يبقى كما هو، ولا إعادة تلقائية
        }
        val id = draft.value.lastId ?: return
        viewModelScope.launch {
            val row = db.operations().get(id) ?: return@launch
            if (row.demo) return@launch
            val commissionState = if (status == OperationStatus.SUCCESS) {
                CommissionState.DUE.name
            } else {
                CommissionState.NONE.name
            }
            db.operations().update(
                row.copy(status = status.name, commissionState = commissionState),
            )
            draft.update { it.copy(status = status) }
        }
    }

    private suspend fun save(
        ui: OperationUi,
        operator: Operator,
        service: ServiceType,
        amount: Long,
        commission: Long,
        percent: Double,
        code: UssdCode,
        rendered: String,
        sim: SimSlot?,
        status: OperationStatus,
        response: String,
        commissionState: CommissionState,
    ): Long {
        return db.operations().insert(
            OperationEntity(
                createdAt = System.currentTimeMillis(),
                recipient = ui.phone,
                operator = operator.name,
                service = service.name,
                amount = amount,
                commission = commission,
                commissionPercent = percent,
                codeId = code.id,
                ussd = rendered,
                ussdMode = code.mode.name,
                simSubscriptionId = sim?.subscriptionId ?: -1,
                simLabel = sim?.displayName ?: "غير محدد",
                status = status.name,
                ussdResponse = response,
                demo = status == OperationStatus.DEMO,
                commissionState = commissionState.name,
                commissionSentAt = null,
            ),
        )
    }

    companion object {
        val amountPresets = listOf(50L, 100L, 200L, 500L, 1000L, 2000L, 5000L, 10000L)
    }
}
