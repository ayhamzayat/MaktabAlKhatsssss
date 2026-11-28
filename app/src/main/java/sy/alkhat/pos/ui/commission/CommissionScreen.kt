package sy.alkhat.pos.ui.commission

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sy.alkhat.pos.data.local.CommissionBatchEntity
import sy.alkhat.pos.ui.components.BigButton
import sy.alkhat.pos.ui.components.BigOutline
import sy.alkhat.pos.ui.components.Hint
import sy.alkhat.pos.ui.components.ScreenTitle
import sy.alkhat.pos.ui.components.SectionGap
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CommissionScreen(
    ui: CommissionUi,
    batches: List<CommissionBatchEntity>,
    onSend: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        ScreenTitle("العمولة المستحقة")
        SectionGap()
        Text("المجموع المستحق: ${ui.due} ل.س")
        Text("حساب الاستلام: ${ui.account.ifBlank { "غير معيّن — من الإعدادات" }}")
        SectionGap()
        Hint("لن يُرسل شيء إلا بعد ضغط «إرسال». في الوضع التجريبي لا يُنفَّذ الكود.")
        SectionGap()
        BigButton(
            if (ui.sending) "جارٍ التحضير..." else "إرسال العمولة المستحقة",
            onSend,
            enabled = ui.due > 0 && !ui.sending,
        )
        ui.message?.let {
            SectionGap()
            Text(it)
        }
        SectionGap()
        Text("دفعات سابقة (بانتظار تأكيد الأدمن في المرحلة 2)")
        batches.forEach { b ->
            Card(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar")).format(Date(b.createdAt)))
                    Text("${b.amount} ل.س إلى ${b.destination}")
                    Text(b.state)
                }
            }
        }
        SectionGap()
        BigOutline("رجوع", onBack)
    }
}
