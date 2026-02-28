package com.example.meshcrisishub

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Message
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.meshcrisishub.network.MeshNetworkManager
import com.example.meshcrisishub.ui.screens.CrisisHubScreen
import com.example.meshcrisishub.ui.screens.MessengerScreen

// Genesis Systems Brand Colors
val GenesisGold = Color(0xFFD4AF37)
val GenesisBlack = Color(0xFF121212)
val GenesisSurface = Color(0xFF1E1E1E)
val GenesisWhite = Color(0xFFFFFFFF)

val genesisColorScheme = darkColorScheme(
    primary = GenesisGold,
    onPrimary = GenesisBlack,
    background = GenesisBlack,
    onBackground = GenesisWhite,
    surface = GenesisSurface,
    onSurface = GenesisWhite,
    primaryContainer = GenesisBlack,
    onPrimaryContainer = GenesisGold,
    secondary = GenesisGold,
    secondaryContainer = GenesisSurface,
    errorContainer = Color(0xFF331515),
    onErrorContainer = GenesisGold
)

class MainActivity : ComponentActivity() {
    private lateinit var meshNetworkManager: MeshNetworkManager

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
            // Permissions handled silently
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        meshNetworkManager = MeshNetworkManager(this)

        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(Manifest.permission.BLUETOOTH_SCAN)
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
            permissions.add(Manifest.permission.BLUETOOTH_ADVERTISE)
        }
        requestPermissionLauncher.launch(permissions.toTypedArray())

        setContent {
            MaterialTheme(colorScheme = genesisColorScheme) {
                MainScreen(meshNetworkManager)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        meshNetworkManager.registerReceiver()
        meshNetworkManager.startGattServer()
        meshNetworkManager.startAdvertising()
    }

    override fun onPause() {
        super.onPause()
        meshNetworkManager.unregisterReceiver()
        meshNetworkManager.stopAdvertising()
        meshNetworkManager.stopGattServer()
    }
}

sealed class Screen(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Messenger : Screen("messenger", "Network", Icons.Filled.Message)
    object CrisisHub : Screen("hub", "Crisis Hub", Icons.Filled.LibraryBooks)
    object Chat : Screen("chat/{deviceAddress}/{deviceName}", "Secure Tunnel", Icons.Filled.Message) {
        fun createRoute(deviceAddress: String, deviceName: String) = "chat/$deviceAddress/$deviceName"
    }
}

val items = listOf(Screen.Messenger, Screen.CrisisHub)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(meshNetworkManager: MeshNetworkManager) {
    val navController = rememberNavController()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("Genesis Chat", fontWeight = FontWeight.Bold, color = GenesisGold)
                        Text(
                            text = "Built by Genesis Systems", 
                            style = MaterialTheme.typography.labelSmall,
                            color = GenesisWhite.copy(alpha = 0.7f)
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = GenesisSurface,
                contentColor = GenesisGold
            ) {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = null) },
                        label = { Text(screen.title) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = GenesisBlack,
                            selectedTextColor = GenesisGold,
                            indicatorColor = GenesisGold,
                            unselectedIconColor = GenesisWhite.copy(alpha = 0.5f),
                            unselectedTextColor = GenesisWhite.copy(alpha = 0.5f)
                        ),
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier.padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            NavHost(navController, startDestination = Screen.Messenger.route) {
                composable(Screen.Messenger.route) { 
                    MessengerScreen(
                        meshNetworkManager = meshNetworkManager,
                        onNodeSelected = { address, name ->
                            navController.navigate(Screen.Chat.createRoute(address, name))
                        }
                    ) 
                }
                composable(Screen.CrisisHub.route) { CrisisHubScreen() }
                composable(Screen.Chat.route) { backStackEntry ->
                    val address = backStackEntry.arguments?.getString("deviceAddress") ?: ""
                    val name = backStackEntry.arguments?.getString("deviceName") ?: "Unknown Node"
                    com.example.meshcrisishub.ui.screens.ChatScreen(
                        deviceAddress = address,
                        deviceName = name,
                        meshNetworkManager = meshNetworkManager,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}