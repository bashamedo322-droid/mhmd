package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Employee
import com.example.ui.TranslationHelper

data class DashboardNavItem(
    val id: String,
    val icon: ImageVector,
    val outlineIcon: ImageVector,
    val labelKey: String,
    val showBadge: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResponsiveDashboardLayout(
    isArabic: Boolean,
    activeTab: String,
    onTabSelected: (String) -> Unit,
    userRole: String,
    employeeUser: Employee?,
    notificationsCount: Int,
    onLanguageToggle: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp
    
    // Breakpoints for modern responsive design
    // Compact: < 600dp (Mobile)
    // Medium: 600dp <= width < 950dp (Tablet portrait / small screens) -> Navigation Rail
    // Expanded: >= 950dp (Desktop / tablet landscape) -> Sidebar
    val isCompact = screenWidth < 600
    val isMedium = screenWidth in 600..949
    val isExpanded = screenWidth >= 950

    // Customizable collapse state for Expanded view (Collapsible Sidebar)
    var isSidebarCollapsed by remember { mutableStateOf(false) }

    val navItems = listOf(
        DashboardNavItem("dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
        DashboardNavItem("employees", Icons.Filled.Group, Icons.Outlined.Group, "nav_employees"),
        DashboardNavItem("attendance", Icons.Filled.Fingerprint, Icons.Outlined.Fingerprint, "nav_attendance"),
        DashboardNavItem("leaves", Icons.Filled.EventNote, Icons.Outlined.EventNote, "nav_leaves"),
        DashboardNavItem("payroll", Icons.Filled.Payments, Icons.Outlined.Payments, "nav_payroll"),
        DashboardNavItem("reports", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_reports"),
        DashboardNavItem("evaluations", Icons.Filled.Grade, Icons.Outlined.Grade, "nav_evaluations"),
        DashboardNavItem("notifications", Icons.Filled.Notifications, Icons.Outlined.Notifications, "nav_notifications", showBadge = true),
        DashboardNavItem("settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
    )

    val appBarTitle = when (activeTab) {
        "dashboard" -> TranslationHelper.get("nav_dashboard", isArabic)
        "employees" -> TranslationHelper.get("nav_employees", isArabic)
        "attendance" -> TranslationHelper.get("nav_attendance", isArabic)
        "leaves" -> TranslationHelper.get("nav_leaves", isArabic)
        "payroll" -> TranslationHelper.get("nav_payroll", isArabic)
        "reports" -> TranslationHelper.get("nav_reports", isArabic)
        "evaluations" -> TranslationHelper.get("nav_evaluations", isArabic)
        "settings" -> TranslationHelper.get("nav_settings", isArabic)
        else -> TranslationHelper.get("nav_notifications", isArabic)
    }

    val direction = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Left Panel (Navigation Rail or Full Sidebar)
            if (!isCompact) {
                if (isMedium || isSidebarCollapsed) {
                    // Slim Navigation Rail Mode
                    CompactNavigationRail(
                        isArabic = isArabic,
                        activeTab = activeTab,
                        onTabSelected = onTabSelected,
                        userRole = userRole,
                        employeeUser = employeeUser,
                        notificationsCount = notificationsCount,
                        onLanguageToggle = onLanguageToggle,
                        onLogout = onLogout,
                        navItems = navItems,
                        onExpandToggle = { if (isExpanded) isSidebarCollapsed = false }
                    )
                } else {
                    // Full Expanded Sidebar Mode
                    ExpandedSidebar(
                        isArabic = isArabic,
                        activeTab = activeTab,
                        onTabSelected = onTabSelected,
                        userRole = userRole,
                        employeeUser = employeeUser,
                        notificationsCount = notificationsCount,
                        onLanguageToggle = onLanguageToggle,
                        onLogout = onLogout,
                        navItems = navItems,
                        onCollapseToggle = { isSidebarCollapsed = true }
                    )
                }

                // Vertical Separator
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(1.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                )
            }

            // Right Pane / Main Content Area
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Toggle button inside TopBar for Medium/Expanded to switch modes
                                if (!isCompact && isExpanded) {
                                    IconButton(
                                        onClick = { isSidebarCollapsed = !isSidebarCollapsed },
                                        modifier = Modifier.testTag("sidebar_toggle_menu_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isSidebarCollapsed) Icons.Default.Menu else Icons.Default.MenuOpen,
                                            contentDescription = "Toggle Sidebar",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                NexoraMediaLogo(
                                    modifier = Modifier.size(34.dp)
                                )
                                Column {
                                    Text(
                                        text = appBarTitle,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "NEXORA MEDIA HR • $userRole",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        },
                        actions = {
                            // Quick language switcher
                            IconButton(
                                onClick = onLanguageToggle,
                                modifier = Modifier.testTag("layout_lang_toggle")
                            ) {
                                Icon(Icons.Default.Language, contentDescription = "Language")
                            }

                            // Notification trigger
                            IconButton(
                                onClick = { onTabSelected("notifications") },
                                modifier = Modifier.testTag("layout_notification_bell")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (notificationsCount > 0) {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.error
                                            ) {
                                                Text(
                                                    text = notificationsCount.toString(),
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (activeTab == "notifications") Icons.Default.Notifications else Icons.Default.NotificationsNone,
                                        contentDescription = "Notifications"
                                    )
                                }
                            }

                            // Compact-only logout in TopBar
                            if (isCompact) {
                                IconButton(
                                    onClick = onLogout,
                                    modifier = Modifier.testTag("layout_logout_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PowerSettingsNew,
                                        contentDescription = "Logout",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            scrolledContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.shadowElevation()
                    )
                },
                bottomBar = {
                    if (isCompact) {
                        CompactBottomNavigationBar(
                            isArabic = isArabic,
                            activeTab = activeTab,
                            onTabSelected = onTabSelected
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    content(innerPadding)
                }
            }
        }
    }
}

@Composable
fun ExpandedSidebar(
    isArabic: Boolean,
    activeTab: String,
    onTabSelected: (String) -> Unit,
    userRole: String,
    employeeUser: Employee?,
    notificationsCount: Int,
    onLanguageToggle: () -> Unit,
    onLogout: () -> Unit,
    navItems: List<DashboardNavItem>,
    onCollapseToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .width(260.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(scrollState)
        ) {
            // Sidebar Header / Brand Logo
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NexoraMediaLogo(
                        modifier = Modifier.size(40.dp)
                    )
                    Column {
                        Text(
                            text = "NEXORA MEDIA",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = if (isArabic) "بوابة الموارد البشرية ميديا" else "Media HR Portal Suite",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Mini Collapse Trigger Icon inside Sidebar
                IconButton(
                    onClick = onCollapseToggle,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (isArabic) Icons.Default.ChevronRight else Icons.Default.ChevronLeft,
                        contentDescription = "Collapse Sidebar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Divider
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))

            // Premium Profile Quick View Card
            ProfileCardView(
                isArabic = isArabic,
                userRole = userRole,
                employeeUser = employeeUser
            )

            // Divider
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))

            // Navigation Links
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                navItems.forEach { item ->
                    val isSelected = activeTab == item.id
                    val bg = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent
                    val tc = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    val icon = if (isSelected) item.icon else item.outlineIcon
                    val fw = if (isSelected) FontWeight.Bold else FontWeight.Medium

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(bg)
                            .clickable { onTabSelected(item.id) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("sidebar_tab_${item.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = tc,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = TranslationHelper.get(item.labelKey, isArabic),
                                fontSize = 13.sp,
                                fontWeight = fw,
                                color = tc,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (item.showBadge && notificationsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.error, CircleShape)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = notificationsCount.toString(),
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Expanded Sidebar Footer
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))

            // Quick Language Change
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onLanguageToggle() }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Default.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isArabic) "English (English)" else "العربية (Arabic)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Secure Logout Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onLogout() }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("sidebar_logout_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Default.PowerSettingsNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isArabic) "تسجيل الخروج" else "Logout",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun CompactNavigationRail(
    isArabic: Boolean,
    activeTab: String,
    onTabSelected: (String) -> Unit,
    userRole: String,
    employeeUser: Employee?,
    notificationsCount: Int,
    onLanguageToggle: () -> Unit,
    onLogout: () -> Unit,
    navItems: List<DashboardNavItem>,
    onExpandToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .width(72.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .padding(vertical = 16.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(scrollState)
        ) {
            // Brand Indicator
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onExpandToggle() },
                contentAlignment = Alignment.Center
            ) {
                NexoraMediaLogo(
                    modifier = Modifier.size(36.dp)
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            // User Profile Avatar Circle with initials
            val displayName = if (userRole == "Admin") {
                if (isArabic) "مسؤول النظام" else "Administrator"
            } else {
                employeeUser?.let { if (isArabic) it.nameAr else it.nameEn } ?: "Employee"
            }
            val initials = displayName.split(" ")
                .filter { it.isNotEmpty() }
                .take(2)
                .map { it.take(1) }
                .joinToString("")
                .uppercase()

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials.take(2),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            // Compact Nav Items
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                navItems.forEach { item ->
                    val isSelected = activeTab == item.id
                    val bg = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent
                    val tc = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    val icon = if (isSelected) item.icon else item.outlineIcon

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .clickable { onTabSelected(item.id) }
                            .testTag("rail_tab_${item.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        BadgedBox(
                            badge = {
                                if (item.showBadge && notificationsCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.offset(x = (-4).dp, y = 4.dp)
                                    ) {
                                        Text(
                                            text = notificationsCount.toString(),
                                            color = Color.White,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = TranslationHelper.get(item.labelKey, isArabic),
                                tint = tc,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // Rail Footer actions
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            // Language quick icon
            IconButton(
                onClick = onLanguageToggle,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = "Toggle Language",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Logout icon
            IconButton(
                onClick = onLogout,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.08f))
                    .testTag("rail_logout_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.PowerSettingsNew,
                    contentDescription = "Logout",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun CompactBottomNavigationBar(
    isArabic: Boolean,
    activeTab: String,
    onTabSelected: (String) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        // Bottom Navigation limited to 5 high-importance anchors
        // 1. Dashboard Tab
        NavigationBarItem(
            selected = activeTab == "dashboard",
            onClick = { onTabSelected("dashboard") },
            icon = {
                Icon(
                    imageVector = if (activeTab == "dashboard") Icons.Filled.Dashboard else Icons.Outlined.Dashboard,
                    contentDescription = null
                )
            },
            label = { Text(TranslationHelper.get("nav_dashboard", isArabic), fontSize = 10.sp, maxLines = 1) },
            modifier = Modifier.testTag("nav_tab_dashboard")
        )

        // 2. Employees Tab
        NavigationBarItem(
            selected = activeTab == "employees",
            onClick = { onTabSelected("employees") },
            icon = {
                Icon(
                    imageVector = if (activeTab == "employees") Icons.Filled.Group else Icons.Outlined.Group,
                    contentDescription = null
                )
            },
            label = { Text(TranslationHelper.get("nav_employees", isArabic), fontSize = 10.sp, maxLines = 1) },
            modifier = Modifier.testTag("nav_tab_employees")
        )

        // 3. Attendance Tab
        NavigationBarItem(
            selected = activeTab == "attendance",
            onClick = { onTabSelected("attendance") },
            icon = {
                Icon(
                    imageVector = if (activeTab == "attendance") Icons.Filled.Fingerprint else Icons.Outlined.Fingerprint,
                    contentDescription = null
                )
            },
            label = { Text(TranslationHelper.get("nav_attendance", isArabic), fontSize = 10.sp, maxLines = 1) },
            modifier = Modifier.testTag("nav_tab_attendance")
        )

        // 4. Leaves Tab
        NavigationBarItem(
            selected = activeTab == "leaves",
            onClick = { onTabSelected("leaves") },
            icon = {
                Icon(
                    imageVector = if (activeTab == "leaves") Icons.Filled.EventNote else Icons.Outlined.EventNote,
                    contentDescription = null
                )
            },
            label = { Text(TranslationHelper.get("nav_leaves", isArabic), fontSize = 10.sp, maxLines = 1) },
            modifier = Modifier.testTag("nav_tab_leaves")
        )

        // 5. Dynamic Cycle Menu / More Options Selector
        val isMoreSelected = activeTab in listOf("payroll", "reports", "evaluations", "settings")
        NavigationBarItem(
            selected = isMoreSelected,
            onClick = {
                val nextTab = when (activeTab) {
                    "payroll" -> "reports"
                    "reports" -> "evaluations"
                    "evaluations" -> "settings"
                    "settings" -> "payroll"
                    else -> "payroll"
                }
                onTabSelected(nextTab)
            },
            icon = {
                Icon(
                    imageVector = when (activeTab) {
                        "payroll" -> Icons.Filled.Payments
                        "reports" -> Icons.Filled.BarChart
                        "evaluations" -> Icons.Filled.Grade
                        "settings" -> Icons.Filled.Settings
                        else -> Icons.Default.MoreHoriz
                    },
                    contentDescription = null
                )
            },
            label = {
                val label = when (activeTab) {
                    "payroll" -> TranslationHelper.get("nav_payroll", isArabic)
                    "reports" -> TranslationHelper.get("nav_reports", isArabic)
                    "evaluations" -> TranslationHelper.get("nav_evaluations", isArabic)
                    "settings" -> TranslationHelper.get("nav_settings", isArabic)
                    else -> if (isArabic) "المزيد" else "More"
                }
                Text(label, fontSize = 10.sp, maxLines = 1)
            },
            modifier = Modifier.testTag("nav_tab_more")
        )
    }
}

@Composable
fun ProfileCardView(
    isArabic: Boolean,
    userRole: String,
    employeeUser: Employee?,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
                RoundedCornerShape(12.dp)
            )
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                RoundedCornerShape(12.dp)
            )
            .padding(12.dp)
    ) {
        val displayName = if (userRole == "Admin") {
            if (isArabic) "مسؤول النظام" else "Administrator"
        } else {
            employeeUser?.let { if (isArabic) it.nameAr else it.nameEn } ?: "Employee"
        }

        val jobTitle = if (userRole == "Admin") {
            if (isArabic) "المسؤول الأعلى" else "Super Admin"
        } else {
            employeeUser?.let { if (isArabic) it.jobTitleAr else it.jobTitleEn } ?: userRole
        }

        val initials = displayName.split(" ")
            .filter { it.isNotEmpty() }
            .take(2)
            .map { it.take(1) }
            .joinToString("")
            .uppercase()

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials.take(2),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = displayName,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = jobTitle,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// Extension modifier to add dynamic layout direction sensitive TopBar shadows
@Composable
fun Modifier.shadowElevation(): Modifier {
    return this.background(MaterialTheme.colorScheme.surface)
}
