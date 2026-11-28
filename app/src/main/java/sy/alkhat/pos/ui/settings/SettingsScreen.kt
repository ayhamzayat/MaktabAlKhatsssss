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
                label = { Text("استخدم {number} و {amount}") },
                singleLine = true,
            )
        }
        SectionGap()
        BigOutline("رجوع", onBack)
    }
}
