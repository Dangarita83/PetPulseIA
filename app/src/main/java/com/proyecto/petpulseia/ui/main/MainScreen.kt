package com.proyecto.petpulseia.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavKey
import com.proyecto.petpulseia.DailyLog
import com.proyecto.petpulseia.SafeWalks
import com.proyecto.petpulseia.Settings
import com.proyecto.petpulseia.data.DefaultPetPulseRepository
import com.proyecto.petpulseia.theme.GreenDark
import com.proyecto.petpulseia.theme.GreenLight
import com.proyecto.petpulseia.theme.GreenPrimary
import com.proyecto.petpulseia.theme.GreenSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onItemClick: (NavKey) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val repository = DefaultPetPulseRepository.getInstance(context)
    val petProfile by repository.petProfile.collectAsState()

    var selectedTab by remember { mutableStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
                    label = { Text("Inicio", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = GreenPrimary,
                        unselectedIconColor = GreenDark.copy(alpha = 0.5f),
                        selectedTextColor = GreenPrimary,
                        unselectedTextColor = GreenDark.copy(alpha = 0.5f),
                        indicatorColor = GreenSecondary
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = "Agenda") },
                    label = { Text("Agenda", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = GreenPrimary,
                        unselectedIconColor = GreenDark.copy(alpha = 0.5f),
                        selectedTextColor = GreenPrimary,
                        unselectedTextColor = GreenDark.copy(alpha = 0.5f),
                        indicatorColor = GreenSecondary
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Assignment, contentDescription = "Médico") },
                    label = { Text("Médico", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = GreenPrimary,
                        unselectedIconColor = GreenDark.copy(alpha = 0.5f),
                        selectedTextColor = GreenPrimary,
                        unselectedTextColor = GreenDark.copy(alpha = 0.5f),
                        indicatorColor = GreenSecondary
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Message, contentDescription = "Charla") },
                    label = { Text("Charla", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = GreenPrimary,
                        unselectedIconColor = GreenDark.copy(alpha = 0.5f),
                        selectedTextColor = GreenPrimary,
                        unselectedTextColor = GreenDark.copy(alpha = 0.5f),
                        indicatorColor = GreenSecondary
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Perfil") },
                    label = { Text("Perfil", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = GreenPrimary,
                        unselectedIconColor = GreenDark.copy(alpha = 0.5f),
                        selectedTextColor = GreenPrimary,
                        unselectedTextColor = GreenDark.copy(alpha = 0.5f),
                        indicatorColor = GreenSecondary
                    )
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (petProfile == null) {
                // Empty state for profile
                EmptyPetScreen(onAddPet = { onItemClick(com.proyecto.petpulseia.Register) })
            } else {
                when (selectedTab) {
                    0 -> HomeTab(
                        onNavigate = onItemClick,
                        onOpenWalks = { onItemClick(SafeWalks) },
                        onOpenDailyLog = { onItemClick(DailyLog) },
                        onOpenChat = { selectedTab = 3 }
                    )
                    1 -> AgendaTab(
                        onAddEventClick = { /* Handled in AgendaTab via Sheet */ }
                    )
                    2 -> MedicalTab(
                        onExportPdf = { /* Export action handled inside MedicalTab */ }
                    )
                    3 -> ChatTab()
                    4 -> ProfileTab(
                        onSettingsClick = { onItemClick(Settings) },
                        onLogout = onLogout
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyPetScreen(onAddPet: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🐾", fontSize = 64.sp)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Bienvenido a PetPulse",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = GreenDark
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Añade a tu primera mascota para desbloquear análisis de bienestar impulsados por IA, recordatorios del veterinario y seguimiento de actividad diaria.",
            fontSize = 14.sp,
            color = GreenDark.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = 16.dp),
            lineHeight = 20.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onAddPet,
            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.height(56.dp)
        ) {
            Text("+ Añadir mascota", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

