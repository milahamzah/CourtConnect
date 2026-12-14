package com.example.courtconnect

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.courtconnect.data.BookingRepository
import com.example.courtconnect.data.CourtBooking
import com.example.courtconnect.screen.AuthScreen
import com.example.courtconnect.screen.CourtDiscoveryScreen
import com.example.courtconnect.screen.BookingScheduleScreen
import com.example.courtconnect.screen.BookingRecordsScreen
import com.example.courtconnect.screen.UserProfileScreen
import com.example.courtconnect.ui.theme.CourtConnectTheme
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val title: String) {
    object Discovery : Screen("discovery", "Explore")
    object Schedule : Screen("schedule", "Book")
    object Records : Screen("records", "Records")
    object Profile : Screen("profile", "Profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedPref = getSharedPreferences("CourtConnectPrefs", Context.MODE_PRIVATE)
        val repository = BookingRepository()

        setContent {
            val scope = rememberCoroutineScope()
            CourtConnectTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var isLoggedIn by remember { mutableStateOf(sharedPref.getBoolean("isLoggedIn", false)) }
                    var masterUserId by remember { mutableStateOf(sharedPref.getString("userId", "test_user") ?: "test_user") }
                    var masterName by remember { mutableStateOf(sharedPref.getString("name", "") ?: "") }
                    var masterEmail by remember { mutableStateOf(sharedPref.getString("email", "") ?: "") }
                    var masterPhone by remember { mutableStateOf(sharedPref.getString("phone", "") ?: "") }
                    var masterPassword by remember { mutableStateOf(sharedPref.getString("password", "") ?: "") }
                    var hasRecordByRegistration by remember { mutableStateOf(sharedPref.getBoolean("hasRegistered", false)) }

                    var discoverySportParam by remember { mutableStateOf("") }
                    var discoveryDateParam by remember { mutableStateOf("") }
                    var discoveryCourtParam by remember { mutableStateOf("") }
                    var activeEditingBooking by remember { mutableStateOf<CourtBooking?>(null) }

                    if (!isLoggedIn) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AuthScreen(
                                initialEmail = masterEmail,
                                initialPassword = masterPassword,
                                hasRegistered = hasRecordByRegistration,
                                onAuthSuccess = { typingId, typingName, typingEmail, typingPhone, typingPassword ->
                                    masterUserId = typingId
                                    masterName = typingName
                                    masterEmail = typingEmail
                                    masterPhone = typingPhone
                                    masterPassword = typingPassword
                                    hasRecordByRegistration = true
                                    isLoggedIn = true

                                    sharedPref.edit().apply {
                                        putBoolean("isLoggedIn", true)
                                        putBoolean("hasRegistered", true)
                                        putString("userId", masterUserId)
                                        putString("name", masterName)
                                        putString("email", masterEmail)
                                        putString("phone", masterPhone)
                                        putString("password", masterPassword)
                                        apply()
                                    }
                                }
                            )
                        }
                    } else {
                        MainScreenShell(
                            userId = masterUserId,
                            userName = masterName,
                            userEmail = masterEmail,
                            userPhone = masterPhone,
                            userPassword = masterPassword,
                            bookingRepository = repository,
                            discoverySport = discoverySportParam,
                            discoveryDate = discoveryDateParam,
                            discoveryCourt = discoveryCourtParam,
                            editingBooking = activeEditingBooking,
                            onUpdateDiscoveryParams = { sport, date, court ->
                                discoverySportParam = sport
                                discoveryDateParam = date
                                discoveryCourtParam = court
                            },
                            onClearDiscoveryParams = {
                                discoverySportParam = ""
                                discoveryDateParam = ""
                                discoveryCourtParam = ""
                            },
                            onStartEditing = { activeEditingBooking = it },
                            onClearEditing = { activeEditingBooking = null },
                            onProfileUpdate = { updatedName, updatedEmail, updatedPhone, updatedPassword ->
                                masterName = updatedName
                                masterEmail = updatedEmail
                                masterPhone = updatedPhone
                                masterPassword = updatedPassword

                                scope.launch {
                                    repository.updateUserProfile(
                                        userId = masterUserId,
                                        name = updatedName,
                                        email = updatedEmail,
                                        phone = updatedPhone,
                                        pass = updatedPassword
                                    )
                                }

                                sharedPref.edit().apply {
                                    putString("name", updatedName)
                                    putString("email", updatedEmail)
                                    putString("phone", updatedPhone)
                                    putString("password", updatedPassword)
                                    apply()
                                }
                            },
                            onLogoutAction = {
                                isLoggedIn = false
                                sharedPref.edit().putBoolean("isLoggedIn", false).apply()
                            },
                            onDeleteAccountAction = {
                                isLoggedIn = false
                                masterName = ""
                                masterEmail = ""
                                masterPhone = ""
                                masterPassword = ""
                                hasRecordByRegistration = false
                                sharedPref.edit().clear().apply()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlobalBrandingHeader() {
    val logoDarkBlue = Color(0xFF1E40AF)
    val logoLightBlue = Color(0xFF4A5FC1)
    val iceBlueHeader = Color(0xFFDCEFFF)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .background(iceBlueHeader),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(text = "C", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = logoDarkBlue)
            Text(text = "CourtConnect", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = logoLightBlue)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreenShell(
    userId: String,
    userName: String,
    userEmail: String,
    userPhone: String,
    userPassword: String,
    bookingRepository: BookingRepository,
    discoverySport: String,
    discoveryDate: String,
    discoveryCourt: String,
    editingBooking: CourtBooking?,
    onUpdateDiscoveryParams: (String, String, String) -> Unit,
    onClearDiscoveryParams: () -> Unit,
    onStartEditing: (CourtBooking) -> Unit,
    onClearEditing: () -> Unit,
    onProfileUpdate: (String, String, String, String) -> Unit,
    onLogoutAction: () -> Unit,
    onDeleteAccountAction: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val scope = rememberCoroutineScope()

    // Live prefetch call routine to stream tables from Supabase on startup
    LaunchedEffect(Unit) {
        scope.launch {
            bookingRepository.fetchAllBookings()
        }
    }

    Scaffold(
        topBar = {
            GlobalBrandingHeader()
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Search, contentDescription = "Explore") },
                    label = { Text(Screen.Discovery.title) },
                    selected = currentRoute == Screen.Discovery.route,
                    onClick = {
                        navController.navigate(Screen.Discovery.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.DateRange, contentDescription = "Book") },
                    label = { Text(Screen.Schedule.title) },
                    selected = currentRoute == Screen.Schedule.route,
                    onClick = {
                        navController.navigate(Screen.Schedule.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Records") },
                    label = { Text(Screen.Records.title) },
                    selected = currentRoute == Screen.Records.route,
                    onClick = {
                        navController.navigate(Screen.Records.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.AccountCircle, contentDescription = "Profile") },
                    label = { Text(Screen.Profile.title) },
                    selected = currentRoute == Screen.Profile.route,
                    onClick = {
                        navController.navigate(Screen.Profile.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Discovery.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Discovery.route) {
                CourtDiscoveryScreen(
                    bookingRepository = bookingRepository,
                    onBookNowClick = { sport, courtName, monthName, day ->
                        onUpdateDiscoveryParams(sport, "$day $monthName 2026", courtName)
                        navController.navigate(Screen.Schedule.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable(Screen.Schedule.route) {
                BookingScheduleScreen(
                    bookingRepository = bookingRepository,
                    userId = userId,
                    editingBooking = editingBooking,
                    preSelectedSport = discoverySport,
                    preSelectedDate = discoveryDate,
                    preSelectedCourt = discoveryCourt,
                    onClearDiscoveryParams = onClearDiscoveryParams,
                    onClearEditing = onClearEditing,
                    onNavigateToRecords = {
                        navController.navigate(Screen.Records.route) {
                            popUpTo(navController.graph.findStartDestination().id)
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Screen.Records.route) {
                BookingRecordsScreen(
                    bookingRepository = bookingRepository,
                    userId = userId,
                    onEditRequested = { targetRecord ->
                        onStartEditing(targetRecord)
                        navController.navigate(Screen.Schedule.route)
                    }
                )
            }

            composable(Screen.Profile.route) {
                UserProfileScreen(
                    initialName = userName,
                    initialEmail = userEmail,
                    initialPhone = userPhone,
                    initialPassword = userPassword,
                    onSaveClicked = onProfileUpdate,
                    onLogoutTriggered = onLogoutAction,
                    onDeleteAccountTriggered = onDeleteAccountAction
                )
            }
        }
    }
}
