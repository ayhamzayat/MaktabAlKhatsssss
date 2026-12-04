package sy.alkhat.pos.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sy.alkhat.pos.ui.components.BigButton
import sy.alkhat.pos.ui.components.ScreenTitle
import sy.alkhat.pos.ui.components.SectionGap
import sy.alkhat.pos.ui.theme.Indigo
import sy.alkhat.pos.ui.theme.Plum

@Composable
fun HomeScreen(
    demo: Boolean,
    due: Long,
    onNew: () -> Unit,
    onBalance: () -> Unit,
    onLog: () -> Unit,
    onCommission: () -> Unit,
    onSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
    ) {
        ScreenTitle("مكتب الخط")
        SectionGap()
        if (demo) {
            AssistChip(onClick = {}, label = { Text("وضع تجريبي: يعرض الكود دون تنفيذه") })
            SectionGap()
        }
        Text("عمولة مستحقة: $due ل.س", color = Plum)
        SectionGap()
        BigButton("عملية جديدة", onNew)
        SectionGap()
        BigButton("استعلام عن الرصيد", onBalance, container = Indigo)
        SectionGap()
        BigButton("السجل", onLog, container = Plum)
        SectionGap()
        BigButton("إرسال العمولة المستحقة", onCommission, container = Indigo)
        SectionGap()
        BigButton("الإعدادات والأكواد", onSettings, container = Plum)
    }
}
