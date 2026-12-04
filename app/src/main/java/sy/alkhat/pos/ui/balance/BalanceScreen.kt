package sy.alkhat.pos.ui.balance

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sy.alkhat.pos.domain.Inquiries
import sy.alkhat.pos.domain.InquiryCode
import sy.alkhat.pos.domain.Operator
import sy.alkhat.pos.ui.components.BigButton
import sy.alkhat.pos.ui.components.BigOutline
import sy.alkhat.pos.ui.components.Hint
import sy.alkhat.pos.ui.components.ScreenTitle
import sy.alkhat.pos.ui.components.SectionGap
import sy.alkhat.pos.ui.theme.Indigo
import sy.alkhat.pos.ui.theme.Plum

@Composable
fun BalanceScreen(
    ui: BalanceUi,
    demo: Boolean,
    onQuery: (InquiryCode) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        ScreenTitle("استعلام عن الرصيد")
        SectionGap()
        if (demo) {
            Hint("وضع تجريبي: يعرض الكود دون تنفيذه.")
            SectionGap()
        }
        Operator.entries.forEach { operator ->
            Text(operator.arabicName, color = Plum)
            SectionGap()
            Inquiries.of(operator).forEach { item ->
                BigButton(
                    item.label,
                    { onQuery(item) },
                    enabled = !ui.loading,
                    container = if (operator == Operator.SYRIATEL) Plum else Indigo,
                )
                SectionGap()
            }
        }
        if (ui.loading) {
            CircularProgressIndicator()
            SectionGap()
        }
        ui.title?.let { Text(it, color = Plum) }
        ui.text?.let { Text(it) }
        ui.notice?.let { Text(it, color = androidx.compose.ui.graphics.Color(0xFFB3261E)) }
        SectionGap()
        BigOutline("رجوع", onBack)
    }
}
