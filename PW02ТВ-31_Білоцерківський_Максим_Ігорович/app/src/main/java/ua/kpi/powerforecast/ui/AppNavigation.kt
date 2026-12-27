package ua.kpi.powerforecast.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ua.kpi.powerforecast.data.EnergyRepository
import ua.kpi.powerforecast.ui.screens.CalculatorScreen
import ua.kpi.powerforecast.ui.screens.ConsumerDetailsScreen
import ua.kpi.powerforecast.ui.screens.ConsumerDetailsViewModel
import ua.kpi.powerforecast.ui.screens.ConsumersScreen
import ua.kpi.powerforecast.ui.screens.ConsumersViewModel
import ua.kpi.powerforecast.ui.screens.InfoScreen
import ua.kpi.powerforecast.ui.screens.MainMenuScreen
import ua.kpi.powerforecast.ui.screens.MonitorScreen
import ua.kpi.powerforecast.ui.screens.RegistrationScreen

/** Маршрути застосунку. Параметри передаються як частина шляху. */
object Routes {
    const val MENU = "menu"
    const val INFO = "info"
    const val CALCULATOR = "calculator/{operator}"
    const val REGISTRATION = "registration"
    const val MONITOR = "monitor"
    const val CONSUMERS = "consumers"
    const val CONSUMER = "consumer/{id}"

    fun calculator(operator: String) = "calculator/${Uri.encode(operator)}"
    fun consumer(id: Long) = "consumer/$id"
}

/** Ключ, за яким екран розрахунку повертає результат у головне меню. */
private const val RESULT_KEY = "lastForecast"

/** Граф навігації: NavHost показує екран, що відповідає поточному маршруту. */
@Composable
fun AppNavigation(repository: EnergyRepository, navController: NavHostController = rememberNavController()) {
    val back: () -> Unit = { navController.popBackStack() }

    NavHost(navController, startDestination = Routes.MENU) {
        composable(Routes.MENU) { entry ->
            // savedStateHandle отримує результат з екрана розрахунку, меню оновлюється саме
            val lastForecast by entry.savedStateHandle.getStateFlow<String?>(RESULT_KEY, null).collectAsStateWithLifecycle()
            MainMenuScreen(
                lastForecast = lastForecast,
                onInfo = { navController.navigate(Routes.INFO) },
                onCalculator = { operator -> navController.navigate(Routes.calculator(operator)) },
                onRegistration = { navController.navigate(Routes.REGISTRATION) },
                onMonitor = { navController.navigate(Routes.MONITOR) },
                onConsumers = { navController.navigate(Routes.CONSUMERS) }
            )
        }
        composable(Routes.INFO) { InfoScreen(back) }
        composable(
            Routes.CALCULATOR,
            arguments = listOf(navArgument("operator") { type = NavType.StringType })
        ) { entry ->
            CalculatorScreen(
                operator = entry.arguments?.getString("operator").orEmpty(),
                onBack = back,
                onSave = { result ->
                    navController.previousBackStackEntry?.savedStateHandle?.set(RESULT_KEY, result)
                    navController.popBackStack()
                }
            )
        }
        composable(Routes.REGISTRATION) { RegistrationScreen(back) }
        composable(Routes.MONITOR) { MonitorScreen(back) }
        composable(Routes.CONSUMERS) {
            ConsumersScreen(
                viewModel = viewModel { ConsumersViewModel(repository) },
                onBack = back,
                onOpen = { id -> navController.navigate(Routes.consumer(id)) }
            )
        }
        composable(Routes.CONSUMER, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0
            ConsumerDetailsScreen(viewModel { ConsumerDetailsViewModel(repository, id) }, back)
        }
    }
}
