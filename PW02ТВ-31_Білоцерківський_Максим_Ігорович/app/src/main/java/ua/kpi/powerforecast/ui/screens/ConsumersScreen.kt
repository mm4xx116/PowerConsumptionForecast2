package ua.kpi.powerforecast.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.kpi.powerforecast.data.Consumer
import ua.kpi.powerforecast.data.ConsumerSummary
import ua.kpi.powerforecast.data.EnergyRepository
import ua.kpi.powerforecast.data.Reading
import ua.kpi.powerforecast.domain.ConsumerType
import ua.kpi.powerforecast.domain.ForecastEngine
import ua.kpi.powerforecast.ui.components.AppScreen
import ua.kpi.powerforecast.ui.components.ChipRow
import ua.kpi.powerforecast.ui.components.EditCard
import ua.kpi.powerforecast.ui.components.InputField
import ua.kpi.powerforecast.ui.components.SectionCard
import ua.kpi.powerforecast.ui.components.ValueRow
import ua.kpi.powerforecast.ui.components.color
import ua.kpi.powerforecast.ui.components.format
import ua.kpi.powerforecast.ui.components.toNumber

/** Список об'єктів. Зміна рядка пошуку перемикає ViewModel на новий запит до бази. */
@OptIn(ExperimentalCoroutinesApi::class)
class ConsumersViewModel(private val repository: EnergyRepository) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()

    val consumers = _query.flatMapLatest(repository::search)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun search(text: String) {
        _query.value = text
    }

    fun add(name: String, type: ConsumerType, limit: Double) {
        viewModelScope.launch { repository.addConsumer(name, type, limit) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteConsumer(id) }
    }
}

/** Показники одного об'єкта з можливістю змінювати й видаляти їх. */
class ConsumerDetailsViewModel(private val repository: EnergyRepository, private val id: Long) : ViewModel() {

    val consumer = repository.consumer(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val readings = repository.readings(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun rename(consumer: Consumer, name: String, type: ConsumerType, limit: Double) {
        viewModelScope.launch { repository.updateConsumer(consumer.copy(name = name.trim(), type = type, limitKwh = limit)) }
    }

    /** Якщо передано наявний показник, він оновлюється, інакше створюється новий. */
    fun save(reading: Reading?, energy: Double) {
        viewModelScope.launch {
            if (reading == null) repository.addReading(id, energy)
            else repository.updateReading(reading.copy(energyKwh = energy))
        }
    }

    fun delete(reading: Reading) {
        viewModelScope.launch { repository.deleteReading(reading) }
    }
}

/** Екран зі списком об'єктів, пошуком і додаванням. */
@Composable
fun ConsumersScreen(viewModel: ConsumersViewModel, onBack: () -> Unit, onOpen: (Long) -> Unit) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }

    AppScreen(
        "База об'єктів", onBack,
        actions = { IconButton({ adding = true }) { Icon(Icons.Default.Add, "Додати об'єкт") } }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            if (adding) {
                ConsumerForm(null, onCancel = { adding = false }) { name, type, limit ->
                    viewModel.add(name, type, limit)
                    adding = false
                }
            }
            InputField(query, viewModel::search, "Пошук за назвою")
            if (consumers.isEmpty()) Text("Об'єктів не знайдено", Modifier.padding(vertical = 16.dp))
            LazyColumn(
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(consumers, key = { it.id }) { item ->
                    ConsumerCard(item, onOpen = { onOpen(item.id) }, onDelete = { viewModel.delete(item.id) })
                }
            }
        }
    }
}

/** Картка об'єкта: назва, тип і середнє споживання, обчислене в базі. */
@Composable
private fun ConsumerCard(item: ConsumerSummary, onOpen: () -> Unit, onDelete: () -> Unit) {
    Card(onClick = onOpen) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                Text("${item.type.title}, межа ${item.limitKwh.format(0)} кВт·год")
                Text(
                    if (item.readingCount == 0) "Показників ще немає"
                    else "Показників: ${item.readingCount}, середнє ${item.averageKwh.format()} кВт·год"
                )
            }
            IconButton(onDelete) { Icon(Icons.Default.Delete, "Видалити ${item.name}") }
        }
    }
}

/** Екран об'єкта: прогноз на наступну добу та список показників. */
@Composable
fun ConsumerDetailsScreen(viewModel: ConsumerDetailsViewModel, onBack: () -> Unit) {
    val consumer by viewModel.consumer.collectAsStateWithLifecycle()
    val readings by viewModel.readings.collectAsStateWithLifecycle()
    var editingConsumer by remember { mutableStateOf(false) }
    var addingReading by remember { mutableStateOf(false) }
    var editedReading by remember { mutableStateOf<Reading?>(null) }
    val current = consumer ?: return

    AppScreen(
        current.name, onBack,
        actions = {
            IconButton({ editingConsumer = true }) { Icon(Icons.Default.Edit, "Змінити об'єкт") }
            IconButton({ addingReading = true }) { Icon(Icons.Default.Add, "Додати показник") }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (editingConsumer) item {
                ConsumerForm(current, onCancel = { editingConsumer = false }) { name, type, limit ->
                    viewModel.rename(current, name, type, limit)
                    editingConsumer = false
                }
            }
            if (addingReading || editedReading != null) item {
                // key створює форму заново, коли вибрано інший показник
                key(editedReading?.id) {
                    val close = { addingReading = false; editedReading = null }
                    ReadingForm(editedReading, close) { energy ->
                        viewModel.save(editedReading, energy)
                        close()
                    }
                }
            }
            item {
                val forecast = ForecastEngine.forecast(readings.map { it.energyKwh }, temperature = 20.0)
                val status = ForecastEngine.status(forecast, current.limitKwh)
                SectionCard("Прогноз на наступну добу") {
                    ValueRow("Споживання", "${forecast.format()} кВт·год")
                    ValueRow("Межа", "${current.limitKwh.format()} кВт·год")
                    ValueRow("Стан", status.title, status.color)
                }
            }
            if (readings.isEmpty()) item { Text("Додайте перший показник кнопкою «+»", Modifier.padding(top = 12.dp)) }
            itemsIndexed(readings, key = { _, reading -> reading.id }) { index, reading ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Доба ${index + 1}: ${reading.energyKwh.format()} кВт·год", Modifier.weight(1f))
                    IconButton({ editedReading = reading }) { Icon(Icons.Default.Edit, "Змінити показник ${index + 1}") }
                    IconButton({ viewModel.delete(reading) }) { Icon(Icons.Default.Delete, "Видалити показник ${index + 1}") }
                }
            }
        }
    }
}

/** Форма створення або зміни об'єкта. */
@Composable
private fun ConsumerForm(source: Consumer?, onCancel: () -> Unit, onSave: (String, ConsumerType, Double) -> Unit) {
    var name by remember { mutableStateOf(source?.name.orEmpty()) }
    var type by remember { mutableStateOf(source?.type ?: ConsumerType.RESIDENTIAL) }
    var limit by remember { mutableStateOf(source?.limitKwh?.toString().orEmpty()) }
    val limitValue = limit.toNumber()?.takeIf { it > 0 }

    EditCard(
        title = if (source == null) "Новий об'єкт" else "Зміна об'єкта",
        canSave = name.isNotBlank() && limitValue != null,
        onSave = { onSave(name, type, limitValue!!) },
        onCancel = onCancel
    ) {
        InputField(name, { name = it }, "Назва")
        ChipRow(ConsumerType.entries, type, { it.title }) { type = it }
        InputField(limit, { limit = it }, "Добова межа, кВт·год", hint = "Число, більше за нуль", numeric = true)
    }
}

/** Форма добового показника. */
@Composable
private fun ReadingForm(source: Reading?, onCancel: () -> Unit, onSave: (Double) -> Unit) {
    var energy by remember { mutableStateOf(source?.energyKwh?.toString().orEmpty()) }
    val value = energy.toNumber()?.takeIf { it >= 0 }

    EditCard(
        title = if (source == null) "Новий показник" else "Зміна показника",
        canSave = value != null,
        onSave = { onSave(value!!) },
        onCancel = onCancel
    ) {
        InputField(energy, { energy = it }, "Спожито за добу, кВт·год", hint = "Невід'ємне число", numeric = true)
    }
}
