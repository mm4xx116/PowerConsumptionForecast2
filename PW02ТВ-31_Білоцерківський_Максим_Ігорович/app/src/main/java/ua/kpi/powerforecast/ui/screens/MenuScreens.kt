package ua.kpi.powerforecast.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ua.kpi.powerforecast.domain.ForecastEngine
import ua.kpi.powerforecast.ui.components.AppScreen
import ua.kpi.powerforecast.ui.components.InputField
import ua.kpi.powerforecast.ui.components.MenuGrid
import ua.kpi.powerforecast.ui.components.MenuItem
import ua.kpi.powerforecast.ui.components.ScreenColumn
import ua.kpi.powerforecast.ui.components.SectionCard
import ua.kpi.powerforecast.ui.components.ValueRow
import ua.kpi.powerforecast.ui.components.format
import ua.kpi.powerforecast.ui.components.toNumber

/** Головне меню: ім'я оператора, останній збережений прогноз і переходи до інших екранів. */
@Composable
fun MainMenuScreen(
    lastForecast: String?,
    onInfo: () -> Unit,
    onCalculator: (String) -> Unit,
    onRegistration: () -> Unit,
    onMonitor: () -> Unit,
    onConsumers: () -> Unit
) {
    var operator by rememberSaveable { mutableStateOf("") }
    val items = listOf(
        MenuItem("Розрахунок прогнозу", "Прогноз за навантаженням і температурою", Icons.Default.DateRange) {
            onCalculator(operator.trim().ifEmpty { "Гість" })
        },
        MenuItem("Реєстрація об'єкта", "Форма з перевіркою введених даних", Icons.Default.Create, onRegistration),
        MenuItem("Моніторинг", "Поточне навантаження та його стан", Icons.Default.PlayArrow, onMonitor),
        MenuItem("База об'єктів", "Споживачі та показники лічильників", Icons.Default.Home, onConsumers),
        MenuItem("Про систему", "Як обчислюється прогноз", Icons.Default.Info, onInfo)
    )
    AppScreen("Прогноз споживання") { padding ->
        MenuGrid(items, padding) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InputField(operator, { operator = it }, "Ім'я оператора", hint = "Передається на екран розрахунку")
                Text(
                    lastForecast?.let { "Останній прогноз: $it" } ?: "Прогноз ще не збережено",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

/** Довідковий екран без введення даних. */
@Composable
fun InfoScreen(onBack: () -> Unit) {
    AppScreen("Про систему", onBack) { padding ->
        ScreenColumn(padding) {
            SectionCard("Призначення") {
                Text("Застосунок оцінює, скільки електроенергії споживуть об'єкти мережі наступної доби.")
            }
            SectionCard("Як рахується прогноз") {
                Text("Береться зважене середнє останніх семи показників: що новіший показник, то більша його вага.")
                Text("Результат множиться на температурну поправку: +1,2 % за кожен градус нижче 18 °C і +1,5 % за кожен градус вище 24 °C.")
            }
        }
    }
}

/** Екран розрахунку. Ім'я оператора приходить аргументом, результат повертається в меню. */
@Composable
fun CalculatorScreen(operator: String, onBack: () -> Unit, onSave: (String) -> Unit) {
    var load by rememberSaveable { mutableStateOf("") }
    var count by rememberSaveable { mutableStateOf("") }
    var temperature by rememberSaveable { mutableStateOf("") }

    // Результат обчислюється під час кожної рекомпозиції, тому змінюється разом із введенням
    val loadValue = load.toNumber()
    val countValue = count.trim().toIntOrNull()
    val temperatureValue = temperature.toNumber()
    val result = if (loadValue != null && loadValue >= 0 && countValue != null && countValue > 0 && temperatureValue != null) {
        loadValue * countValue * ForecastEngine.temperatureFactor(temperatureValue)
    } else null

    AppScreen("Розрахунок прогнозу", onBack) { padding ->
        ScreenColumn(padding) {
            Text("Оператор: $operator", style = MaterialTheme.typography.titleMedium)
            InputField(load, { load = it }, "Споживання одного об'єкта, кВт·год", numeric = true)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InputField(count, { count = it }, "Кількість", Modifier.weight(1f), numeric = true)
                InputField(temperature, { temperature = it }, "Температура, °C", Modifier.weight(1f))
            }
            SectionCard("Результат") {
                if (result == null) {
                    Text("Заповніть усі поля числами")
                } else {
                    ValueRow("Температурна поправка", "× " + ForecastEngine.temperatureFactor(temperatureValue!!).format(3))
                    ValueRow("Прогноз на добу", "${result.format()} кВт·год")
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onBack, Modifier.weight(1f)) { Text("Скасувати") }
                Button(
                    onClick = { result?.let { onSave("${it.format()} кВт·год") } },
                    enabled = result != null,
                    modifier = Modifier.weight(1f)
                ) { Text("Зберегти") }
            }
        }
    }
}
