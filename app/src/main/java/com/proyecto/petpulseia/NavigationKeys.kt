package com.proyecto.petpulseia

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Login : NavKey
@Serializable data object SignUp : NavKey
@Serializable data object Welcome : NavKey
@Serializable data object Register : NavKey
@Serializable data object Main : NavKey
@Serializable data object SafeWalks : NavKey
@Serializable data object DailyLog : NavKey
@Serializable data object Settings : NavKey

