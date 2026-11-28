package sy.alkhat.pos.ui.welcome

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sy.alkhat.pos.ui.components.BigButton
import sy.alkhat.pos.ui.components.ScreenTitle
import sy.alkhat.pos.ui.components.SectionGap

@Composable
fun WelcomeScreen(onAccept: () -> Unit) {
    var checked by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        ScreenTitle("مكتب الخط")
        SectionGap()
        Text(
            "برنامج مجاني لنقاط البيع في سوريا. ينفّذ خدمات سيرياتيل وMTN من رصيد خطك عبر أكواد التحويل.",
        )
        SectionGap()
        Text("شروط العمولة")
        SectionGap()
        Text(
            "• عمولة التطبيق 2٪ من مبلغ كل عملية ناجحة، تُدفع فوق المبلغ ومن رصيدك.\n" +
                "• العملية الفاشلة بلا عمولة.\n" +
                "• التطبيق لا يطلب ولا يخزّن الرقم السري للخط أو للمحفظة.\n" +
                "• بعد نجاح العملية يعرض إرسال العمولة لحساب صاحب التطبيق، ولا يرسلها إلا إذا ضغطت «إرسال».\n" +
                "• إن لم تُرسل تبقى مستحقة ويمكن جمعها وإرسالها لاحقاً.\n" +
                "• أكواد التحويل غير مجرّبة بعد؛ استخدم الوضع التجريبي أولاً.\n" +
                "• حالة «غير معروفة» لا تُعاد تلقائياً أبداً.",
        )
        SectionGap()
        androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = { checked = it })
            Text("أوافق على شرط العمولة 2٪ وعلى الشروط أعلاه")
        }
        SectionGap()
        BigButton(text = "متابعة", onClick = onAccept, enabled = checked)
    }
}
