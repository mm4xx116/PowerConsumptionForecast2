package ua.kpi.powerforecast

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ua.kpi.powerforecast.data.EnergyDatabase
import ua.kpi.powerforecast.data.EnergyRepository
import ua.kpi.powerforecast.ui.AppNavigation
import ua.kpi.powerforecast.ui.theme.PowerForecastTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = EnergyRepository(EnergyDatabase.get(this).dao())
        setContent {
            PowerForecastTheme { AppNavigation(repository) }
        }
    }
}
