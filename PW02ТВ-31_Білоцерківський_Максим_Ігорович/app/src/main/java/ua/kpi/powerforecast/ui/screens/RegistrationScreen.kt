package ua.kpi.powerforecast.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import ua.kpi.powerforecast.domain.ConsumerType
import ua.kpi.powerforecast.domain.FormErrors
import ua.kpi.powerforecast.domain.FormValidator
import ua.kpi.powerforecast.ui.components.AppScreen
import ua.kpi.powerforecast.ui.components.ChipRow
import ua.kpi.powerforecast.ui.components.InputField
import ua.kpi.powerforecast.ui.components.ScreenColumn
import ua.kpi.powerforecast.ui.components.SectionCard
import ua.kpi.powerforecast.ui.components.ValueRow
import ua.kpi.powerforecast.ui.components.format
import ua.kpi.powerforecast.ui.components.toNumber

/**
 * Форма реєстрації об'єкта споживання. Помилки з'являються після першого натискання кнопки
 * і далі перераховуються під час кожного введення символу.
 */
@Composable
fun RegistrationScreen(onBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    // Пароль навмисно не зберігається в Bundle
    var password by remember { mutableStateOf("") }
    var power by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(ConsumerType.RESIDENTIAL) }
    var submitted by rememberSaveable { mutableStateOf(false) }

    val current = FormValidator.validate(name, email, password, power.toNumber())
    val errors = if (submitted) current else FormErrors()

    AppScreen("Реєстрація об'єкта", onBack) { padding ->
        ScreenColumn(padding) {
            InputField(name, { name = it }, "Назва об'єкта", hint = "Наприклад, Школа № 12", error = errors.name)
            ChipRow(ConsumerType.entries, type, { it.title }) { type = it }
            InputField(email, { email = it }, "Email відповідального", hint = "На нього надходитимуть звіти", error = errors.email)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PasswordField(password, { password = it }, errors.password, Modifier.weight(1f))
                InputField(
                    power, { power = it }, "Потужність, кВт", Modifier.weight(1f),
                    hint = "Дозволена", error = errors.power, numeric = true
                )
            }
            Button(onClick = { submitted = true }, modifier = Modifier.fillMaxWidth()) { Text("Зареєструвати") }

            if (submitted && current.isEmpty) {
                SectionCard("Дані прийнято", color = MaterialTheme.colorScheme.primaryContainer) {
                    ValueRow("Об'єкт", name)
                    ValueRow("Тип", type.title)
                    ValueRow("Відповідальний", email)
                    ValueRow("Потужність", "${power.toNumber()!!.format()} кВт")
                }
            }
        }
    }
}

/** Поле пароля: символи приховані, під полем підказка або помилка. */
@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit, error: String?, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text("Пароль") },
        singleLine = true,
        isError = error != null,
        supportingText = { Text(error ?: "Від ${FormValidator.MIN_PASSWORD} символів, з цифрою") },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = modifier
    )
}
