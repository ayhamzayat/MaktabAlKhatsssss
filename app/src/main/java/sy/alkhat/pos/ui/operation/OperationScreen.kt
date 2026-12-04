package sy.alkhat.pos.ui.operation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import sy.alkhat.pos.data.local.AppSettings
import sy.alkhat.pos.domain.CommissionCalc
import sy.alkhat.pos.domain.Denominations
import sy.alkhat.pos.domain.OperationStatus
import sy.alkhat.pos.domain.ServiceType
import sy.alkhat.pos.domain.UssdRenderer
import sy.alkhat.pos.domain.UssdVars
import sy.alkhat.pos.ui.components.BigButton
import sy.alkhat.pos.ui.components.BigOutline
import sy.alkhat.pos.ui.components.Hint
import sy.alkhat.pos.ui.components.ScreenTitle
import sy.alkhat.pos.ui.components.SectionGap
import sy.alkhat.pos.ui.theme.Indigo
import sy.alkhat.pos.ui.theme.Plum

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun OperationScreen(
    ui: OperationUi,
    settings: AppSettings?,
    onPhone: (String) -> Unit,
    onGoService: () -> Unit,
    onService: (ServiceType) -> Unit,
    onAmount: (String) -> Unit,
    onPickCode: (String) -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
    onExecute: () -> Unit,
    onMark: (OperationStatus) -> Unit,
    onHome: () -> Unit,
    onPayCommission: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        when (ui.step) {
            OpStep.NUMBER -> NumberStep(ui, onPhone, onGoService, onHome)
            OpStep.SERVICE -> ServiceStep(ui, settings, onService, onBack)
            OpStep.AMOUNT -> AmountStep(ui, settings, onAmount, onPickCode, onConfirm, onBack)
            OpStep.CONFIRM -> ConfirmStep(ui, settings, onExecute, onBack)
            OpStep.RESULT -> ResultStep(ui, settings, onMark, onHome, onPayCommission)
        }
        ui.notice?.let {
            SectionGap()
            Text(it, color = MaterialError)
        }
    }
}

private val MaterialError = androidx.compose.ui.graphics.Color(0xFFB3261E)

@Composable
private fun NumberStep(
    ui: OperationUi,
    onPhone: (String) -> Unit,
    onGoService: () -> Unit,
    onHome: () -> Unit,
) {
    ScreenTitle("رقم المستلم")
    SectionGap()
    Hint("10 خانات تبدأ بـ 09")
    SectionGap()
    OutlinedTextField(
        value = ui.phone,
        onValueChange = onPhone,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("رقم الموبايل") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        isError = ui.phoneError != null,
        supportingText = {
            Text(ui.phoneError ?: ui.operator?.arabicName.orEmpty())
        },
    )
    SectionGap()
    BigButton("التالي", onGoService, enabled = ui.phone.length == 10)
    SectionGap()
    BigOutline("رجوع للرئيسية", onHome)
}

@Composable
private fun ServiceStep(
    ui: OperationUi,
    settings: AppSettings?,
    onService: (ServiceType) -> Unit,
    onBack: () -> Unit,
) {
    ScreenTitle("نوع الخدمة")
    SectionGap()
    Text("الشركة: ${ui.operator?.arabicName.orEmpty()}", color = Plum)
    SectionGap()
    val operator = ui.operator
    val codes = settings?.codes.orEmpty()
    val visible = if (operator == null) emptyList() else ServiceType.entries.filter { service ->
        codes.any {
            it.operator == operator && it.service == service && it.enabled && UssdRenderer.isConfigured(it.template)
        }
    }
    if (visible.isEmpty()) {
        Hint("لا توجد خدمة مفعّلة لهذه الشركة. فعّل الكود من الإعدادات.")
    }
    visible.forEach { service ->
        BigButton(service.arabicName, { onService(service) })
        SectionGap()
    }
    BigOutline("رجوع", onBack)
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun AmountStep(
    ui: OperationUi,
    settings: AppSettings?,
    onAmount: (String) -> Unit,
    onPickCode: (String) -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
) {
    val units = ui.service == ServiceType.UNITS
    ScreenTitle(if (units) "فئة الوحدات" else "المبلغ")
    SectionGap()
    if (units && ui.operator != null) {
        Hint("اختر الفئة. الرقم المعروض هو الذي يُرسل بالكود.")
        SectionGap()
        val denoms = Denominations.of(ui.operator)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            denoms.forEach { d ->
                FilterChip(
                    selected = ui.amountText == d.face.toString(),
                    onClick = { onAmount(d.face.toString()) },
                    label = { Text(d.priceText) },
                )
            }
        }
        denoms.firstOrNull { it.face.toString() == ui.amountText }?.let {
            SectionGap()
            Text("الفئة ${it.priceText} — السعر ${it.face}", color = Plum)
        }
    } else {
        Hint("الأسعار الفعلية تحددها شركة الاتصالات.")
        SectionGap()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OperationViewModel.amountPresets.forEach { value ->
                FilterChip(
                    selected = ui.amountText == value.toString(),
                    onClick = { onAmount(value.toString()) },
                    label = { Text("$value") },
                )
            }
        }
        SectionGap()
        OutlinedTextField(
            value = ui.amountText,
            onValueChange = onAmount,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("المبلغ (ل.س)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
        )
    }
    val operator = ui.operator
    val service = ui.service
    if (operator != null && service != null) {
        val options = settings?.codes.orEmpty().filter { it.operator == operator && it.service == service && it.enabled }
        if (options.size > 1) {
            SectionGap()
            Text("اختر الكود", color = Indigo)
            options.forEach { code ->
                FilterChip(
                    selected = ui.selectedCodeId == code.id,
                    onClick = { onPickCode(code.id) },
                    label = { Text(code.label) },
                )
            }
        }
    }
    SectionGap()
    BigButton("مراجعة التأكيد", onConfirm, enabled = (ui.amountText.toLongOrNull() ?: 0) >= 1)
    SectionGap()
    BigOutline("رجوع", onBack)
}

@Composable
private fun ConfirmStep(
    ui: OperationUi,
    settings: AppSettings?,
    onExecute: () -> Unit,
    onBack: () -> Unit,
) {
    val amount = ui.amountText.toLongOrNull() ?: 0L
    val percent = settings?.commissionPercent ?: 2.0
    val commission = CommissionCalc.of(amount, percent)
    val code = settings?.codes.orEmpty().firstOrNull { it.id == ui.selectedCodeId }
    val rendered = if (code != null) {
        UssdRenderer.render(
            code.template,
            UssdVars(
                number = ui.phone,
                amount = amount,
                category = if (ui.service == ServiceType.UNITS) amount else 0L,
            ),
            maskSecrets = true,
        )
    } else {
        ""
    }
    ScreenTitle("تأكيد العملية")
    SectionGap()
    Text("الرقم: ${ui.phone}")
    Text("الشركة: ${ui.operator?.arabicName}")
    Text("الخدمة: ${ui.service?.arabicName}")
    Text("الشريحة: ${ui.simLabel ?: "غير محددة"}")
    Text("المبلغ: $amount ل.س")
    Text("العمولة $percent٪: $commission ل.س (تُدفع فوق المبلغ من رصيدك بعد النجاح)")
    Text("الكود: $rendered", color = Plum)
    Text("النوع: ${if (code?.mode?.name == "MENU") "قائمة تكملها يدوياً" else "إرسال مباشر"}")
    if (settings?.demoMode == true) {
        SectionGap()
        Hint("وضع تجريبي: سيُعرض الكود ولن يُنفَّذ.")
    }
    SectionGap()
    BigButton(if (ui.executing) "جارٍ التنفيذ..." else "تنفيذ", onExecute, enabled = !ui.executing)
    SectionGap()
    BigOutline("رجوع", onBack)
}

@Composable
private fun ResultStep(
    ui: OperationUi,
    settings: AppSettings?,
    onMark: (OperationStatus) -> Unit,
    onHome: () -> Unit,
    onPayCommission: () -> Unit,
) {
    ScreenTitle("نتيجة العملية")
    SectionGap()
    Text("الحالة: ${ui.status?.arabicName ?: "-"}", color = Plum)
    SectionGap()
    Text(ui.response)
    SectionGap()
    if (ui.status == OperationStatus.UNKNOWN) {
        Hint("حدّد النتيجة بنفسك. لن يُعاد الإرسال تلقائياً.")
        SectionGap()
        BigButton("ناجحة", { onMark(OperationStatus.SUCCESS) })
        SectionGap()
        BigButton("فاشلة", { onMark(OperationStatus.FAILED) }, container = Plum)
        SectionGap()
        BigOutline("تركها غير معروفة", onHome)
    }
    if (ui.status == OperationStatus.SUCCESS) {
        val amount = ui.amountText.toLongOrNull() ?: 0L
        val commission = CommissionCalc.of(amount, settings?.commissionPercent ?: 2.0)
        Hint("عمولة مستحقة $commission ل.س. لن تُرسل إلا إذا ضغطت إرسال.")
        SectionGap()
        BigButton("إرسال العمولة الآن", onPayCommission)
        SectionGap()
        BigOutline("لاحقاً — تبقى مستحقة", onHome)
    }
    if (ui.status == OperationStatus.FAILED || ui.status == OperationStatus.DEMO) {
        if (ui.status == OperationStatus.FAILED) Hint("لا عمولة على العملية الفاشلة.")
        SectionGap()
        BigButton("عملية أخرى", onHome)
    }
}
