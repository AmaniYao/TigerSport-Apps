package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.MembershipLevel
import com.example.ui.components.TigerSportTopBar
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.util.TigerSportNotificationManager
import com.example.viewmodel.TigerSportViewModel
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    data object Home : Screen("home", "Home", Icons.Default.SportsTennis)
    data object Book : Screen("book", "Book 24H", Icons.Default.CalendarMonth)
    data object Events : Screen("events", "Events", Icons.Default.Event)
    data object Membership : Screen("membership", "Members", Icons.Default.CardMembership)
    data object Packages : Screen("packages", "Packages", Icons.Default.Loyalty)
    data object Account : Screen("account", "Account", Icons.Default.AccountCircle)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TigerSportTheme {
                TigerSportClientApp()
            }
        }
    }
}

@Composable
fun TigerSportClientApp(viewModel: TigerSportViewModel = viewModel()) {
    val isUserLoggedIn by viewModel.isUserLoggedIn.collectAsState()
    val context = LocalContext.current
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }
    val currentUser by viewModel.currentUser.collectAsState()
    val uiMessage by viewModel.uiMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        TigerSportNotificationManager.initNotificationChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // If user is not yet logged in, start with the Auth / Login screen
    if (!isUserLoggedIn) {
        AuthScreen(
            viewModel = viewModel,
            onAuthSuccess = {
                currentScreen = Screen.Home
            }
        )
        return
    }

    // Show Snackbar when uiMessage arrives
    LaunchedEffect(uiMessage) {
        uiMessage?.let { msg ->
            coroutineScope.launch {
                snackbarHostState.showSnackbar(msg)
                viewModel.clearUiMessage()
            }
        }
    }

    // Back handling: pop to Home from secondary screens
    BackHandler(enabled = currentScreen != Screen.Home) {
        currentScreen = Screen.Home
    }

    val bottomNavScreens = listOf(
        Screen.Home,
        Screen.Book,
        Screen.Events,
        Screen.Membership,
        Screen.Account
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = TigerDark,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 76.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = TigerDarkCardElevated,
                    contentColor = TigerWhite,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.border(1.dp, TigerRed, RoundedCornerShape(12.dp))
                )
            }
        },
        topBar = {
            val badge = when {
                currentUser == null -> "Guest"
                currentUser?.membershipLevel == MembershipLevel.GUEST -> "Guest"
                else -> currentUser?.membershipLevel?.title
            }

            TigerSportTopBar(
                title = "TIGER SPORTS",
                subtitle = when (currentScreen) {
                    Screen.Home -> "PADEL CLUB • OPEN 24/7"
                    Screen.Book -> "RESERVATION 24H"
                    Screen.Events -> "EVENTS & CALENDAR"
                    Screen.Membership -> "MEMBERSHIP TIERS"
                    Screen.Packages -> "PREPAID SESSIONS"
                    Screen.Account -> "PLAYER PORTAL"
                },
                membershipBadge = badge,
                canNavigateBack = currentScreen != Screen.Home,
                onNavigateBack = { currentScreen = Screen.Home },
                onMembershipClick = { currentScreen = Screen.Membership }
            )
        },
        bottomBar = {
            Surface(
                color = TigerDarkSurface,
                border = BorderStroke(1.dp, TigerBorder),
                tonalElevation = 8.dp
            ) {
                NavigationBar(
                    containerColor = TigerDarkSurface,
                    contentColor = TigerWhite,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .height(64.dp)
                ) {
                    bottomNavScreens.forEach { screen ->
                        val isSelected = (currentScreen == screen) || (currentScreen == Screen.Packages && screen == Screen.Account)
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { currentScreen = screen },
                            icon = {
                                Icon(
                                    imageVector = screen.icon,
                                    contentDescription = screen.title,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = screen.title,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.Normal,
                                        fontSize = 10.sp
                                    )
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = TigerRed,
                                selectedTextColor = TigerRed,
                                unselectedIconColor = TigerTextSecondary,
                                unselectedTextColor = TigerTextSecondary,
                                indicatorColor = TigerRedContainer
                            ),
                            modifier = Modifier.testTag("nav_item_${screen.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentScreen) {
                Screen.Home -> HomeScreen(
                    viewModel = viewModel,
                    onNavigateToBooking = { currentScreen = Screen.Book },
                    onNavigateToPackages = { currentScreen = Screen.Packages },
                    onNavigateToMembership = { currentScreen = Screen.Membership },
                    onNavigateToEvents = { currentScreen = Screen.Events }
                )
                Screen.Book -> BookingScreen(
                    viewModel = viewModel,
                    onNavigateToMembership = { currentScreen = Screen.Membership }
                )
                Screen.Events -> EventsScreen(
                    viewModel = viewModel,
                    onNavigateToBooking = { currentScreen = Screen.Book },
                    onNavigateToMembership = { currentScreen = Screen.Membership }
                )
                Screen.Membership -> MembershipScreen(
                    viewModel = viewModel,
                    onNavigateToBooking = { currentScreen = Screen.Book },
                    onNavigateToAccount = { currentScreen = Screen.Account }
                )
                Screen.Packages -> PackagesScreen(
                    viewModel = viewModel,
                    onNavigateToBooking = { currentScreen = Screen.Book }
                )
                Screen.Account -> MyAccountScreen(
                    viewModel = viewModel,
                    onNavigateToBooking = { currentScreen = Screen.Book },
                    onNavigateToMembership = { currentScreen = Screen.Membership },
                    onNavigateToPackages = { currentScreen = Screen.Packages }
                )
            }
        }
    }
}
