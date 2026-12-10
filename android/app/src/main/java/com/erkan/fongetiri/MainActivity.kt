package com.erkan.fongetiri

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.erkan.fongetiri.ui.screens.CompareAndScheduleScreen
import com.erkan.fongetiri.ui.screens.DashboardScreen
import com.erkan.fongetiri.ui.screens.FundsScreen
import com.erkan.fongetiri.ui.theme.EmeraldPrimary
import com.erkan.fongetiri.ui.theme.EmeraldSoft
import com.erkan.fongetiri.ui.theme.FonGetiriTheme
import com.erkan.fongetiri.ui.theme.NavyDark
import com.erkan.fongetiri.ui.theme.SlateBg
import com.erkan.fongetiri.viewmodel.FundViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FonGetiriTheme {
                FonGetiriApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FonGetiriApp(viewModel: FundViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val simulation = remember(state) { viewModel.currentSimulation(state) }
    val comparison = remember(state) { viewModel.currentComparison(state) }

    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = SlateBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "FonGetiri",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = NavyDark
                    )
                },
                actions = {
                    IconButton(onClick = { viewModel.resetDefaults() }) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Varsayılanlara Sıfırla",
                            tint = NavyDark
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Filled.ShowChart, contentDescription = null) },
                    label = { Text("Simülatör") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldPrimary,
                        selectedTextColor = EmeraldPrimary,
                        indicatorColor = EmeraldSoft
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Filled.AccountBalance, contentDescription = null) },
                    label = { Text("Fonlar") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldPrimary,
                        selectedTextColor = EmeraldPrimary,
                        indicatorColor = EmeraldSoft
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Filled.TableChart, contentDescription = null) },
                    label = { Text("Kıyasla & Tablo") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldPrimary,
                        selectedTextColor = EmeraldPrimary,
                        indicatorColor = EmeraldSoft
                    )
                )
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> DashboardScreen(
                state = state,
                sim = simulation,
                viewModel = viewModel,
                onNavigateToFunds = { selectedTab = 1 },
                modifier = Modifier.padding(innerPadding)
            )
            1 -> FundsScreen(
                state = state,
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )
            else -> CompareAndScheduleScreen(
                state = state,
                sim = simulation,
                comparison = comparison,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
