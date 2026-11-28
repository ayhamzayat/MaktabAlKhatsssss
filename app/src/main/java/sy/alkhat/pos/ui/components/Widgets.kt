package sy.alkhat.pos.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sy.alkhat.pos.ui.theme.Indigo
import sy.alkhat.pos.ui.theme.Plum

@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    container: Color = MaterialTheme.colorScheme.primary,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container),
    ) {
        Text(text = text, fontSize = 20.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun BigOutline(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Text(text = text, fontSize = 18.sp)
    }
}

@Composable
fun SectionGap() {
    Spacer(Modifier.height(16.dp))
}

@Composable
fun ScreenTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.headlineMedium, color = Plum)
}

@Composable
fun Hint(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyLarge, color = Indigo)
}
