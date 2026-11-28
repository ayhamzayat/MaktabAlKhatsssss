package sy.alkhat.pos.ui.log

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sy.alkhat.pos.data.local.OperationEntity
import sy.alkhat.pos.domain.CommissionState
import sy.alkhat.pos.domain.OperationStatus
import sy.alkhat.pos.domain.Operator
import sy.alkhat.pos.domain.ServiceType
import sy.alkhat.pos.ui.components.BigOutline
import sy.alkhat.pos.ui.components.ScreenTitle
import sy.alkhat.pos.ui.components.SectionGap
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LogScreen(items: List<OperationEntity>, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
    ) {
        ScreenTitle("السجل")
        SectionGap()
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(items, key = { it.id }) { row ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(formatTime(row.createdAt))
                        Text("${row.recipient} — ${opName(row.operator)} — ${svcName(row.service)}")
                        Text("المبلغ ${row.amount} | العمولة ${row.commission} (${row.commissionPercent}٪)")
                        Text("الحالة: ${stName(row.status)} | عمولة: ${cName(row.commissionState)}")
                        Text(row.ussd)
                        if (row.ussdResponse.isNotBlank()) Text(row.ussdResponse)
                        if (row.demo) Text("تجريبي")
                    }
                }
            }
        }
        BigOutline("رجوع", onBack)
    }
}

private fun formatTime(t: Long): String {
    return SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar")).format(Date(t))
}

private fun opName(v: String) = runCatching { Operator.valueOf(v).arabicName }.getOrDefault(v)
private fun svcName(v: String) = runCatching { ServiceType.valueOf(v).arabicName }.getOrDefault(v)
private fun stName(v: String) = runCatching { OperationStatus.valueOf(v).arabicName }.getOrDefault(v)
private fun cName(v: String) = runCatching { CommissionState.valueOf(v).arabicName }.getOrDefault(v)
