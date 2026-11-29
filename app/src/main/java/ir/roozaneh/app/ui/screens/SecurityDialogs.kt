package ir.roozaneh.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import ir.roozaneh.app.ui.components.t

@Composable
fun LockScreen(
    persian: Boolean,
    biometricEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onBiometricRequest: () -> Unit,
    onUnlocked: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = {},
        title = { Text(t(persian, "قفل روزانه", "Roozaneh locked")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(t(persian, "برای ادامه رمز خود را وارد کن.", "Enter your PIN to continue."))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(12); error = null },
                    label = { Text(t(persian, "رمز", "PIN")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = error != null
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (onVerifyPin(pin)) onUnlocked()
                else error = t(persian, "رمز اشتباه است", "Incorrect PIN")
            }) { Text(t(persian, "باز کردن", "Unlock")) }
        },
        dismissButton = {
            if (biometricEnabled) {
                TextButton(onClick = onBiometricRequest) {
                    Text(t(persian, "اثر انگشت", "Fingerprint"))
                }
            }
        }
    )
}

@Composable
fun PinDialog(
    persian: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit,
    title: String = t(persian, "تنظیم رمز", "Set PIN"),
    error: String? = null
) {
    var pin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var biometric by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(12); localError = null },
                    label = { Text(t(persian, "رمز جدید", "New PIN")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it.filter(Char::isDigit).take(12); localError = null },
                    label = { Text(t(persian, "تکرار رمز", "Confirm PIN")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(t(persian, "فعال‌سازی اثر انگشت", "Enable fingerprint"))
                    Switch(checked = biometric, onCheckedChange = { biometric = it })
                }
                (localError ?: error)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    pin.length < 4 -> localError = t(persian, "رمز باید حداقل ۴ رقم باشد", "PIN must contain at least 4 digits")
                    pin != confirmation -> localError = t(persian, "دو رمز یکسان نیستند", "PINs do not match")
                    else -> onSave(pin, biometric)
                }
            }) { Text(t(persian, "ذخیره", "Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t(persian, "انصراف", "Cancel")) }
        }
    )
}

@Composable
fun DigestTimeDialog(
    initialMinutes: Int,
    persian: Boolean,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var hour by remember(initialMinutes) { mutableStateOf((initialMinutes / 60).coerceIn(0, 23).toString().padStart(2, '0')) }
    var minute by remember(initialMinutes) { mutableStateOf((initialMinutes % 60).coerceIn(0, 59).toString().padStart(2, '0')) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t(persian, "زمان خلاصه روزانه", "Daily digest time")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hour,
                        onValueChange = { hour = it.filter(Char::isDigit).take(2); error = null },
                        label = { Text(t(persian, "ساعت", "Hour")) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = minute,
                        onValueChange = { minute = it.filter(Char::isDigit).take(2); error = null },
                        label = { Text(t(persian, "دقیقه", "Minute")) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val h = hour.toIntOrNull()
                val m = minute.toIntOrNull()
                if (h == null || m == null || h !in 0..23 || m !in 0..59) {
                    error = t(persian, "زمان معتبر نیست", "Enter a valid time")
                } else onSave(h * 60 + m)
            }) { Text(t(persian, "ذخیره", "Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t(persian, "انصراف", "Cancel")) }
        }
    )
}
