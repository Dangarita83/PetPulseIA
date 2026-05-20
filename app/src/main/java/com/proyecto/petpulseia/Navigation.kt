package com.proyecto.petpulseia

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.proyecto.petpulseia.data.AuthManager
import com.proyecto.petpulseia.data.DefaultPetPulseRepository
import com.proyecto.petpulseia.ui.auth.LoginScreen
import com.proyecto.petpulseia.ui.auth.RegisterScreen
import com.proyecto.petpulseia.ui.welcome.WelcomeScreen
import com.proyecto.petpulseia.ui.register.PetRegistrationScreen
import com.proyecto.petpulseia.ui.main.MainScreen
import com.proyecto.petpulseia.ui.walks.SafeWalksScreen
import com.proyecto.petpulseia.ui.log.DailyLogScreen
import com.proyecto.petpulseia.ui.settings.SettingsScreen
import kotlinx.coroutines.launch

@Composable
fun MainNavigation() {
    val context = LocalContext.current
    val repository = DefaultPetPulseRepository.getInstance(context)
    val petProfile by repository.petProfile.collectAsState()
    val authManager = AuthManager.getInstance(context)
    val currentUserEmail by authManager.currentUserEmail.collectAsState()
    val isLoggedIn = currentUserEmail != null
    val coroutineScope = rememberCoroutineScope()

    // Determine initial route based on authentication status and if a pet profile exists
    val initialRoute = if (!isLoggedIn) Login else if (petProfile == null) Welcome else Main
    val backStack = rememberNavBackStack(initialRoute)

    NavDisplay(
        backStack = backStack,
        onBack = { 
            if (backStack.size > 1) {
                backStack.removeLastOrNull() 
            }
        },
        modifier = Modifier.fillMaxSize(),
        entryProvider = entryProvider {
            entry<Login> {
                LoginScreen(
                    onLoginSuccess = {
                        val email = authManager.currentUserEmail.value
                        if (email != null) {
                            repository.loadDataForUserSync(email)
                        }
                        val nextRoute = if (repository.petProfile.value == null) Welcome else Main
                        backStack.add(nextRoute)
                        // Prune backstack to keep only the new root
                        while (backStack.size > 1) {
                            backStack.removeAt(0)
                        }
                    },
                    onNavigateToRegister = {
                        backStack.add(SignUp)
                    }
                )
            }
            entry<SignUp> {
                RegisterScreen(
                    onRegisterSuccess = {
                        val email = authManager.currentUserEmail.value
                        if (email != null) {
                            repository.loadDataForUserSync(email)
                        }
                        val nextRoute = if (repository.petProfile.value == null) Welcome else Main
                        backStack.add(nextRoute)
                        // Prune backstack to keep only the new root
                        while (backStack.size > 1) {
                            backStack.removeAt(0)
                        }
                    },
                    onNavigateToLogin = {
                        if (backStack.lastOrNull() == SignUp) {
                            backStack.removeLastOrNull()
                        } else {
                            backStack.add(Login)
                        }
                    }
                )
            }
            entry<Welcome> {
                WelcomeScreen(
                    onComenzar = { backStack.add(Register) },
                    onSkip = {
                        // Preload demo profile and enter
                        coroutineScope.launch {
                            repository.loadDemoProfile()
                        }
                        backStack.add(Main)
                        while (backStack.size > 1) {
                            backStack.removeAt(0)
                        }
                    }
                )
            }
            entry<Register> {
                PetRegistrationScreen(
                    onBack = { backStack.removeLastOrNull() },
                    onRegisterSuccess = {
                        backStack.add(Main)
                        while (backStack.size > 1) {
                            backStack.removeAt(0)
                        }
                    }
                )
            }
            entry<Main> {
                MainScreen(
                    onItemClick = { navKey -> backStack.add(navKey) },
                    onLogout = {
                        coroutineScope.launch {
                            repository.clearAll()
                            authManager.signOut()
                        }
                        backStack.add(Login)
                        while (backStack.size > 1) {
                            backStack.removeAt(0)
                        }
                    }
                )
            }
            entry<SafeWalks> {
                SafeWalksScreen(
                    onBack = { backStack.removeLastOrNull() }
                )
            }
            entry<DailyLog> {
                DailyLogScreen(
                    onBack = { backStack.removeLastOrNull() },
                    onSaveSuccess = {
                        backStack.removeLastOrNull() // Return back to main
                    }
                )
            }
            entry<Settings> {
                SettingsScreen(
                    onBack = { backStack.removeLastOrNull() }
                )
            }
        }
    )
}

