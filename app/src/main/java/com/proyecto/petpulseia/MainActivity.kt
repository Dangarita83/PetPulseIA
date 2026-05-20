package com.proyecto.petpulseia

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.proyecto.petpulseia.data.DefaultPetPulseRepository
import com.proyecto.petpulseia.data.WeatherManager
import com.proyecto.petpulseia.theme.PetpulseIATheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

  private val locationPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) { results ->
    if (results.values.any { it }) {
      refreshWeatherWithLocation()
    }
  }

  private val notificationPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { /* opcional: el usuario puede denegar notificaciones */ }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    NotificationHelper.createNotificationChannel(this)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(
          this,
          Manifest.permission.POST_NOTIFICATIONS,
        ) != PackageManager.PERMISSION_GRANTED
      ) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }

    requestLocationPermissionAndRefreshWeather()

    enableEdgeToEdge()
    val repository = DefaultPetPulseRepository.getInstance(this)
    setContent {
      val settings by repository.appSettings.collectAsState()
      PetpulseIATheme(darkTheme = settings.darkModeEnabled) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          MainNavigation()
        }
      }
    }
  }

  private fun requestLocationPermissionAndRefreshWeather() {
    val needsFine = ContextCompat.checkSelfPermission(
      this,
      Manifest.permission.ACCESS_FINE_LOCATION,
    ) != PackageManager.PERMISSION_GRANTED
    val needsCoarse = ContextCompat.checkSelfPermission(
      this,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    ) != PackageManager.PERMISSION_GRANTED

    if (needsFine || needsCoarse) {
      locationPermissionLauncher.launch(
        arrayOf(
          Manifest.permission.ACCESS_FINE_LOCATION,
          Manifest.permission.ACCESS_COARSE_LOCATION,
        ),
      )
    } else {
      refreshWeatherWithLocation()
    }
  }

  private fun refreshWeatherWithLocation() {
    lifecycleScope.launch {
      WeatherManager.getInstance(this@MainActivity).refreshWeather()
    }
  }
}
