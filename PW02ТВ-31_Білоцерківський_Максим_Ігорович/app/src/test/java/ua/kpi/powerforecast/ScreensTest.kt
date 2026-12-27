package ua.kpi.powerforecast

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ua.kpi.powerforecast.data.EnergyDatabase
import ua.kpi.powerforecast.data.EnergyRepository
import ua.kpi.powerforecast.domain.ConsumerType
import ua.kpi.powerforecast.ui.AppNavigation
import ua.kpi.powerforecast.ui.theme.PowerForecastTheme

/** Проходить застосунок так, як це робить користувач, і зберігає зображення екранів у build/screens. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class ScreensTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var database: EnergyDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), EnergyDatabase::class.java).build()
        val repository = EnergyRepository(database.dao())
        runBlocking {
            repository.addConsumer("Насосна станція", ConsumerType.INDUSTRY, 900.0)
            val school = repository.addConsumer("Школа № 12", ConsumerType.PUBLIC, 220.0)
            listOf(182.4, 190.1, 187.5, 201.3, 196.8).forEach { repository.addReading(school, it) }
            val house = repository.addConsumer("Житловий будинок", ConsumerType.RESIDENTIAL, 480.0)
            listOf(455.0, 470.5, 462.3).forEach { repository.addReading(house, it) }
        }
        compose.setContent { PowerForecastTheme { AppNavigation(repository) } }
    }

    @After
    fun tearDown() = database.close()

    private fun waitText(text: String) = compose.waitUntilAtLeastOneExists(hasText(text, substring = true), 10_000)

    private fun shot(name: String) {
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("build/screens/$name.png")
    }

    @Test
    fun calculatorReturnsResultToMenu() {
        compose.onNodeWithText("Ім'я оператора").performTextInput("Максим")
        compose.onNodeWithText("Розрахунок прогнозу").performClick()
        waitText("Оператор: Максим")
        compose.onNodeWithText("Споживання одного об'єкта, кВт·год").performTextInput("120")
        compose.onNodeWithText("Кількість").performTextInput("10")
        compose.onNodeWithText("Температура, °C").performTextInput("-2")
        // 120 · 10 · (1 + 20 · 0,012) = 1488
        waitText("488,0 кВт·год")
        shot("calculator")
        compose.onNodeWithText("Зберегти").performClick()
        waitText("Останній прогноз")
        shot("menu")
    }

    @Test
    fun registrationShowsErrorsThenAcceptsData() {
        compose.onNodeWithText("Реєстрація об'єкта").performClick()
        compose.onNodeWithText("Email відповідального").performTextInput("school12")
        compose.onNodeWithText("Зареєструвати").performClick()
        waitText("Введіть назву об'єкта")
        shot("form_errors")
        compose.onNodeWithText("Назва об'єкта").performTextInput("Школа № 12")
        compose.onNodeWithText("Email відповідального").performTextInput("@kyiv.ua")
        compose.onNodeWithText("Пароль").performTextInput("energy2026")
        compose.onNodeWithText("Потужність, кВт").performTextInput("85")
        waitText("Дані прийнято")
        shot("form_ok")
    }

    @Test
    fun monitorUpdatesAfterMeasurement() {
        compose.onNodeWithText("Моніторинг").performClick()
        repeat(4) {
            compose.onNodeWithText("Новий вимір").performScrollTo().performClick()
            compose.mainClock.advanceTimeBy(1_000)
            waitText("Новий вимір")
            Thread.sleep(700)
        }
        waitText("5")
        shot("monitor")
    }

    @Test
    fun databaseScreens() {
        compose.onNodeWithText("База об'єктів").performClick()
        waitText("середнє 191,6")
        shot("consumers")
        compose.onNodeWithText("Пошук за назвою").performTextInput("школа")
        compose.onNodeWithText("Школа № 12").performClick()
        waitText("Доба 5")
        shot("consumer")
        compose.onNodeWithContentDescription("Додати показник").performClick()
        compose.onNodeWithText("Спожито за добу, кВт·год").performTextInput("210")
        shot("reading_form")
        compose.onNodeWithText("Зберегти").performClick()
        waitText("Доба 6: 210,0")
        compose.onNodeWithContentDescription("Видалити показник 6").performClick()
        compose.waitUntilDoesNotExist(hasText("Доба 6", substring = true), 10_000)
        compose.onNodeWithText("Прогноз на наступну добу").assertIsDisplayed()
    }
}
