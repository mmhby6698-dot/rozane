package ir.roozaneh.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.roozaneh.app.ui.components.t
import kotlin.random.Random

@Composable
fun AiAccessScreen(persian: Boolean) {
    var code by remember { mutableStateOf<String?>(null) }
    var active by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            t(persian, "اتصال به AI", "Connect to AI"),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            t(
                persian,
                "یک لینک موقت بساز. آن را برای Grok یا هر AI دیگری بفرست تا بتواند زنده کارها را ببیند و تغییر دهد. هر وقت خواستی قطع کن.",
                "Generate a temporary link. Send it to Grok or any other AI so it can view and change tasks live. Disconnect anytime."
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (code == null) {
            Button(
                onClick = {
                    code = (100000..999999).random().toString()
                    active = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(t(persian, "ساخت لینک موقت", "Generate temporary link"))
            }
        } else {
            Text(
                t(persian, "کد موقت:", "Temporary code:"),
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                code!!,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                t(persian, "این کد را برای AI بفرست. تا وقتی قطع نکنی معتبر است.", "Send this code to the AI. It stays valid until you disconnect."),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    code = null
                    active = false
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(t(persian, "قطع اتصال", "Disconnect"))
            }
        }

        if (active) {
            Text(
                t(persian, "وضعیت: متصل (موقت)", "Status: Connected (temporary)"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
