package ua.kpi.powerforecast.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.powerforecast.domain.ForecastEngine
import ua.kpi.powerforecast.domain.LoadStatus
import ua.kpi.powerforecast.ui.components.AppScreen
import ua.kpi.powerforecast.ui.components.ScreenColumn
import ua.kpi.powerforecast.ui.components.SectionCard
import ua.kpi.powerforecast.ui.components.ValueRow
import ua.kpi.powerforecast.ui.components.color
import ua.kpi.powerforecast.ui.components.format
import kotlin.random.Random

/** Похідні величини, які екран показує в картці «Аналіз». */
data class LoadAnalysis(val average: Double = 0.0, val forecast: Double = 0.0, val status: LoadStatus = LoadStatus.NORMAL)

/**
 * ViewModel моніторингу. Зберігає три незалежні стани (виміри, температуру, межу)
 * і поєднує їх в один похідний стан analysis. Після повороту екрана дані не втрачаються.
 */
class MonitorViewModel(private val random: Random = Random.Default) : ViewModel() {

    private val _loads = MutableStateFlow(listOf(62.0))
    val loads: StateFlow<List<Double>> = _loads.asStateFlow()

    private val _temperature = MutableStateFlow(20.0)
    val temperature: StateFlow<Double> = _temperature.asStateFlow()

    private val _limit = MutableStateFlow(100.0)
    val limit: StateFlow<Double> = _limit.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    /** Перераховується щоразу, коли змінюється будь-який із трьох вхідних станів. */
    val analysis: StateFlow<LoadAnalysis> = combine(_loads, _temperature, _limit) { loads, temperature, limit ->
        LoadAnalysis(
            average = loads.average(),
            forecast = ForecastEngine.forecast(loads, temperature),
            status = ForecastEngine.status(loads.last(), limit)
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LoadAnalysis())

    fun setTemperature(value: Double) = _temperature.update { value }

    fun setLimit(value: Double) = _limit.update { value }

    /** Імітує запит до лічильника: затримка в корутині не блокує інтерфейс. */
    fun requestMeasurement() {
        if (_isLoading.value) return
        viewModelScope.launch {
            _isLoading.value = true
            delay(600)
            _loads.update { it + random.nextDouble(40.0, 120.0) }
            _isLoading.value = false
        }
    }

    fun reset() = _loads.update { listOf(it.last()) }
}

/** View у MVVM: підписується на StateFlow і передає дії користувача у ViewModel. */
@Composable
fun MonitorScreen(onBack: () -> Unit, viewModel: MonitorViewModel = viewModel { MonitorViewModel() }) {
    val loads by viewModel.loads.collectAsStateWithLifecycle()
    val temperature by viewModel.temperature.collectAsStateWithLifecycle()
    val limit by viewModel.limit.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val analysis by viewModel.analysis.collectAsStateWithLifecycle()

    AppScreen("Моніторинг", onBack) { padding ->
        ScreenColumn(padding) {
            SectionCard("Поточне навантаження") {
                Text("${loads.last().format()} кВт", style = MaterialTheme.typography.displaySmall)
                LinearProgressIndicator(
                    progress = { (loads.last() / limit).coerceIn(0.0, 1.0).toFloat() },
                    color = analysis.status.color,
                    modifier = Modifier.fillMaxWidth()
                )
                ValueRow("Стан", analysis.status.title, analysis.status.color)
            }
            SectionCard("Аналіз") {
                ValueRow("Кількість вимірів", loads.size.toString())
                ValueRow("Середнє", "${analysis.average.format()} кВт")
                ValueRow("Прогноз наступного", "${analysis.forecast.format()} кВт")
            }
            SectionCard("Параметри") {
                Text("Температура: ${temperature.format(0)} °C")
                Slider(temperature.toFloat(), { viewModel.setTemperature(it.toDouble()) }, valueRange = -20f..40f)
                Text("Дозволена межа: ${limit.format(0)} кВт")
                Slider(limit.toFloat(), { viewModel.setLimit(it.toDouble()) }, valueRange = 50f..150f)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(viewModel::reset, Modifier.weight(1f)) { Text("Скинути") }
                Button(viewModel::requestMeasurement, Modifier.weight(1f), enabled = !isLoading) {
                    Text(if (isLoading) "Зчитування…" else "Новий вимір")
                }
            }
        }
    }
}
