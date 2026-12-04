package sy.alkhat.pos.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.PasswordVisualTransformation
import sy.alkhat.pos.data.local.SecretKind
import sy.alkhat.pos.domain.Operator
import sy.alkhat.pos.ui.components.BigButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import sy.alkhat.pos.data.local.AppSettings
import sy.alkhat.pos.data.telephony.SimSlot
import sy.alkhat.pos.ui.components.BigOutline
import sy.alkhat.pos.ui.components.Hint
import sy.alkhat.pos.ui.components.ScreenTitle
import sy.alkhat.pos.ui.components.SectionGap
import sy.alkhat.pos.ui.theme.Plum

@Composable
fun SettingsScreen(
    settings: AppSettings?,
    sims: List<SimSlot>,
    onDemo: (Boolean) -> Unit,
    onAccount: (String) -> Unit,
    onPercent: (String) -> Unit,
    onSy: (Int) -> Unit,
    onMtn: (Int) -> Unit,
    onTemplate: (String, String) -> Unit,
    onEnabled: (String, Boolean) -> Unit,
    hasSecret: (Operator, SecretKind) -> Boolean,
    onSaveSecret: (Operator, SecretKind, String) -> Unit,
    onBack: () -> Unit,
) {
    if (settings == null) {
        Text("...")
        return
    }
    var percentText by remember(settings.commissionPercent) { mutableStateOf(settings.commissionPercent.toString()) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        ScreenTitle("الإعدادات")
        SectionGap()
        Text("وضع تجريبي", color = Plum)
        Switch(checked = settings.demoMode, onCheckedChange = onDemo)
        Hint("مفعّل افتراضياً. يعرض الكود دون إرساله للشبكة.")
        SectionGap()
        OutlinedTextField(
            value = settings.commissionAccount,
            onValueChange = onAccount,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("حساب استلام العمولة (09…)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
        )
        SectionGap()
        OutlinedTextField(
            value = percentText,
            onValueChange = {
                percentText = it
                onPercent(it)
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("نسبة العمولة ٪") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
        )
        SectionGap()
        Text("الشريحتان", color = Plum)
        if (sims.isEmpty()) {
            Hint("امنح صلاحية الهاتف لعرض الشرائح. يمكن ربط سيرياتيل وMTN يدوياً بعد ذلك.")
        }
        Text("شريحة سيرياتيل")
        sims.forEach { sim ->
            FilterChip(
                selected = settings.syriatelSubId == sim.subscriptionId,
                onClick = { onSy(sim.subscriptionId) },
                label = { Text("${sim.displayName} / ${sim.carrierName}") },
            )
        }
        SectionGap()
        Text("شريحة MTN")
        sims.forEach { sim ->
            FilterChip(
                selected = settings.mtnSubId == sim.subscriptionId,
                onClick = { onMtn(sim.subscriptionId) },
                label = { Text("${sim.displayName} / ${sim.carrierName}") },
            )
        }
        SectionGap()
        Text("الرقم السري ورمز الموزع", color = Plum)
        Hint("يُحفظان مشفّرين على هذا الجهاز فقط، ولا يظهران في السجل. أرقام فقط. اترك الحقل فارغاً واضغط حفظ لا يغيّر شيئاً.")
        Operator.entries.forEach { op ->
            SecretFields(op, hasSecret, onSaveSecret)
        }
        SectionGap()
        Text("أكواد التحويل (قابلة للتعديل)", color = Plum)
        Hint("القيم الحالية غير مجرّبة على الشبكة. غيّرها إذا اكتشفت الكود الصحيح. اترك فاتورة MTN فارغة لإخفائها.")
        settings.codes.forEach { code ->
            SectionGap()
            Text(code.label)
            Switch(checked = code.enabled, onCheckedChange = { onEnabled(code.id, it) })
            OutlinedTextField(
                value = code.template,
                onValueChange = { onTemplate(code.id, it) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("{number} {amount} {category} {pin} {dist}") },
                singleLine = true,
            )
        }
        SectionGap()
        BigOutline("رجوع", onBack)
    }
}

@Composable
private fun SecretFields(
    op: Operator,
    hasSecret: (Operator, SecretKind) -> Boolean,
    onSave: (Operator, SecretKind, String) -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var dist by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(0) }
    val pinSaved = remember(saved) { hasSecret(op, SecretKind.PIN) }
    val distSaved = remember(saved) { hasSecret(op, SecretKind.DIST) }
    SectionGap()
    Text(op.arabicName)
    OutlinedTextField(
        value = pin,
        onValueChange = { pin = it.filter(Char::isDigit) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(if (pinSaved) "الرقم السري (محفوظ)" else "الرقم السري") },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        singleLine = true,
    )
    OutlinedTextField(
        value = dist,
        onValueChange = { dist = it.filter(Char::isDigit) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(if (distSaved) "رمز الموزع (محفوظ)" else "رمز الموزع") },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        singleLine = true,
    )
    BigButton("حفظ ${op.arabicName}", {
        if (pin.isNotEmpty()) onSave(op, SecretKind.PIN, pin)
        if (dist.isNotEmpty()) onSave(op, SecretKind.DIST, dist)
        pin = ""
        dist = ""
        saved++
    })
}
