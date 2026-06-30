package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AppDatabase
import com.example.data.repository.HRRepository
import com.example.ui.TranslationHelper
import com.example.ui.components.ResponsiveDashboardLayout
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.HRViewModel

class MainActivity : FragmentActivity() {
    private var hrViewModel: HRViewModel? = null

    private val notificationReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            hrViewModel?.reloadNotifications()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val tabToOpen = intent.getStringExtra("tab_to_open")
        if (tabToOpen != null) {
            hrViewModel?.handleNavigationToTab(tabToOpen)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(notificationReceiver)
        } catch (e: Exception) {
            // Ignored
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Register local broadcast receiver
        try {
            registerReceiver(
                notificationReceiver,
                IntentFilter("com.example.UPDATE_NOTIFICATIONS"),
                RECEIVER_NOT_EXPORTED
            )
        } catch (e: Exception) {
            registerReceiver(
                notificationReceiver,
                IntentFilter("com.example.UPDATE_NOTIFICATIONS")
            )
        }

        setContent {
            // Instantiate ViewModel
            val viewModel: HRViewModel = viewModel()
            hrViewModel = viewModel

            // Handle incoming intent for push notification actions
            val tabToOpen = intent.getStringExtra("tab_to_open")
            if (tabToOpen != null) {
                viewModel.handleNavigationToTab(tabToOpen)
            }

            val isArabic by viewModel.currentLanguage.collectAsState()
            val isDark by viewModel.isDarkMode.collectAsState()

            // Dynamic layout direction mapping
            val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

            MyApplicationTheme(darkTheme = isDark) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    AppNavigationHost(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun AppNavigationHost(viewModel: HRViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "splash",
        modifier = Modifier.fillMaxSize()
    ) {
        composable("splash") {
            SplashScreen(
                viewModel = viewModel,
                onNavigateToLogin = {
                    navController.navigate("login") {
                        popUpTo("splash") { inclusive = true }
                    }
                }
            )
        }

        composable("login") {
            LoginScreen(
                viewModel = viewModel,
                onNavigateToMain = {
                    navController.navigate("main") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("main") {
            MainTabsScaffold(
                viewModel = viewModel,
                onLogout = {
                    viewModel.logout()
                    navController.navigate("login") {
                        popUpTo("main") { inclusive = true }
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTabsScaffold(
    viewModel: HRViewModel,
    onLogout: () -> Unit
) {
    val isArabic by viewModel.currentLanguage.collectAsState()
    val isDark by viewModel.isDarkMode.collectAsState()
    val userRole by viewModel.currentUserRole.collectAsState()
    val notificationList by viewModel.notifications.collectAsState()
    val employeeUser by viewModel.currentEmployeeUser.collectAsState()

    var activeTab by remember { mutableStateOf("dashboard") }

    val navToTabRequested by viewModel.navigateToTab.collectAsState()

    LaunchedEffect(navToTabRequested) {
        navToTabRequested?.let { tab ->
            activeTab = tab
            viewModel.handleNavigationToTab(null) // Consume the request
        }
    }

    val notificationsCount = notificationList.size

    ResponsiveDashboardLayout(
        isArabic = isArabic,
        activeTab = activeTab,
        onTabSelected = { activeTab = it },
        userRole = userRole,
        employeeUser = employeeUser,
        notificationsCount = notificationsCount,
        onLanguageToggle = { viewModel.toggleLanguage() },
        onLogout = onLogout
    ) { innerPadding ->
        when (activeTab) {
            "dashboard" -> DashboardScreen(
                viewModel = viewModel,
                onNavigateToTab = { tab -> activeTab = tab }
            )
            "employees" -> EmployeesScreen(viewModel = viewModel)
            "attendance" -> AttendanceScreen(viewModel = viewModel)
            "leaves" -> LeavesScreen(viewModel = viewModel)
            "payroll" -> PayrollScreen(viewModel = viewModel)
            "reports" -> ReportsScreen(viewModel = viewModel)
            "evaluations" -> EvaluationsScreen(viewModel = viewModel)
            "settings" -> SettingsScreen(viewModel = viewModel)
            "notifications" -> NotificationsScreen(viewModel = viewModel)
        }
    }
}


