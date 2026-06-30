package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.TranslationHelper
import com.example.ui.viewmodel.HRViewModel
import com.example.data.model.Announcement
import java.text.SimpleDateFormat
import java.util.*
import android.content.Context
import android.content.Intent

@Composable
fun DashboardScreen(
    viewModel: HRViewModel,
    onNavigateToTab: (String) -> Unit
) {
    val isArabic by viewModel.currentLanguage.collectAsState()
    val role by viewModel.currentUserRole.collectAsState()
    val employeeUser by viewModel.currentEmployeeUser.collectAsState()
    
    val announcementsList by viewModel.announcements.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedAnnouncement by remember { mutableStateOf<Announcement?>(null) }
    var showAllActivitiesDialog by remember { mutableStateOf(false) }
    
    val employeesList by viewModel.employees.collectAsState()
    val attendanceList by viewModel.attendance.collectAsState()
    val leavesList by viewModel.leaveRequests.collectAsState()
    val auditLogsList by viewModel.auditLogs.collectAsState()
    val sentEmailsList by viewModel.sentEmails.collectAsState()

    // Derived Statistics
    val totalEmp = employeesList.count { it.status != "PendingApproval" && it.status != "Rejected" }
    val activeEmp = employeesList.count { it.status == "Active" }
    
    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    val todayAttendance = attendanceList.filter { it.date == todayStr }
    
    val presentCount = todayAttendance.size
    val lateCount = todayAttendance.count { it.isLate }
    val absentCount = maxOf(0, activeEmp - presentCount)
    
    val activeLeavesCount = leavesList.count { it.status == "Approved" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("dashboard_screen_scroll"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Welcome Header Banner
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val welcomeText = if (isArabic) {
                            if (role == "Employee") "مرحباً، ${employeeUser?.nameAr}" else "مرحباً، المسؤول"
                        } else {
                            if (role == "Employee") "Welcome, ${employeeUser?.nameEn}" else "Welcome, Administrator"
                        }

                        Text(
                            text = welcomeText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        val subtitleText = if (isArabic) {
                            "تاريخ اليوم: ${SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar")).format(Date())}"
                        } else {
                            "Today: ${SimpleDateFormat("EEEE, d MMMM yyyy", Locale.US).format(Date())}"
                        }

                        Text(
                            text = subtitleText,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (role == "Employee") Icons.Default.Badge else Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }

        // Onboarding Progress Widget (Only for Employee role)
        if (role == "Employee") {
            item {
                OnboardingProgressWidget(
                    isArabic = isArabic,
                    employeeUser = employeeUser,
                    onNavigateToTab = onNavigateToTab
                )
            }
        }

        // Live FCM Notification Simulation Console
        item {
            var expandedSim by remember { mutableStateOf(false) }
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedSim = !expandedSim },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SettingsSuggest, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (isArabic) "محاكي الإشعارات والتنبيهات المباشرة (FCM)" else "FCM Live Notification Simulator",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (expandedSim) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (expandedSim) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isArabic) "انقر لمحاكاة استلام إشعار FCM تفاعلي مباشر يفتح التبويب المقابل تلقائياً:" else "Tap to simulate receiving an actionable real-time FCM notification that opens the corresponding tab:",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        val context = androidx.compose.ui.platform.LocalContext.current

                        val simulatePush = { titleAr: String, titleEn: String, msgAr: String, msgEn: String, type: String, tab: String ->
                            val triggerIntent = Intent("com.example.UPDATE_NOTIFICATIONS")
                            val newAlert = com.example.ui.viewmodel.NotificationAlert(
                                id = UUID.randomUUID().toString(),
                                titleAr = titleAr,
                                titleEn = titleEn,
                                messageAr = msgAr,
                                messageEn = msgEn,
                                timestamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
                                type = type,
                                actionableTab = tab
                            )
                            com.example.ui.NotificationStore.addNotification(context, newAlert)
                            viewModel.reloadNotifications()

                            // Build a native system drawer notification as well!
                            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                            val channelId = "nexora_hr_alerts"
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                val channel = android.app.NotificationChannel(
                                    channelId,
                                    "Nexora HR Alerts",
                                    android.app.NotificationManager.IMPORTANCE_HIGH
                                )
                                notificationManager.createNotificationChannel(channel)
                            }
                            val launchIntent = Intent(context, com.example.MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                putExtra("tab_to_open", tab)
                            }
                            val pendingIntent = android.app.PendingIntent.getActivity(
                                context,
                                System.currentTimeMillis().toInt(),
                                launchIntent,
                                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                            )
                            val notificationBuilder = androidx.core.app.NotificationCompat.Builder(context, channelId)
                                .setSmallIcon(android.R.drawable.ic_dialog_info)
                                .setContentTitle(if (isArabic) titleAr else titleEn)
                                .setContentText(if (isArabic) msgAr else msgEn)
                                .setAutoCancel(true)
                                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                                .setContentIntent(pendingIntent)

                            notificationManager.notify(System.currentTimeMillis().toInt(), notificationBuilder.build())
                        }

                        // Simulation Grid Buttons
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    simulatePush(
                                        "موافقة على طلب إجازة", "Leave Approved",
                                        "تمت الموافقة على طلب إجازتك السنوية من قبل الإدارة", "Your annual leave request has been approved by management.",
                                        "success", "leaves"
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(40.dp).testTag("sim_leave_approved_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), contentColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(if (isArabic) "محاكاة: الموافقة على الإجازة (يفتح الإجازات)" else "Simulate: Leave Approved (Actionable)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Button(
                                onClick = {
                                    simulatePush(
                                        "تذكير بتسجيل الحضور", "Attendance Reminder",
                                        "يرجى تسجيل حضورك اليوم لتفادي الغياب أو التأخير", "Please record your attendance today to avoid late or absent logs.",
                                        "warning", "attendance"
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(40.dp).testTag("sim_attendance_reminder_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f), contentColor = MaterialTheme.colorScheme.secondary),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(if (isArabic) "محاكاة: تذكير الحضور (يفتح الحضور)" else "Simulate: Attendance Reminder (Actionable)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Button(
                                onClick = {
                                    simulatePush(
                                        "اقتراب انتهاء العقد الوظيفي", "Contract Expiration Warning",
                                        "تنبيه: سينتهي عقد عملك خلال 30 يوماً القادمة. يرجى مراجعة إدارة الموارد البشرية", "Warning: Your employment contract expires in 30 days. Please review with HR.",
                                        "danger", "settings"
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(40.dp).testTag("sim_contract_exp_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.1f), contentColor = MaterialTheme.colorScheme.error),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(if (isArabic) "محاكاة: انتهاء العقد (يفتح الإعدادات)" else "Simulate: Contract Expiry (Actionable)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Button(
                                onClick = {
                                    simulatePush(
                                        "إعلان إداري جديد", "New Official Announcement",
                                        "تعلن الشركة عن بدء العمل بالهوية البصرية الجديدة لجميع المكاتب والمواقع", "Company announces the official rollout of the new brand identity across all offices.",
                                        "info", "dashboard"
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(40.dp).testTag("sim_announcement_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f), contentColor = MaterialTheme.colorScheme.tertiary),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(if (isArabic) "محاكاة: إعلان إداري (يفتح الرئيسية)" else "Simulate: Admin Announcement (Actionable)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Announcements Section Title and Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = TranslationHelper.get("nav_announcements", isArabic),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    
                    // Small badge showing number of active announcements
                    if (announcementsList.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${announcementsList.size}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // If user is HR manager/Admin/Supervisor, show Post button
                if (role != "Employee") {
                    TextButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("dashboard_post_announcement_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = TranslationHelper.get("add_announcement", isArabic),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Announcements List / Empty State
        if (announcementsList.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp)
                        ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = TranslationHelper.get("no_announcements", isArabic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // Stack the announcements. Show latest up to 3 cards for clean dashboard density,
            // with a nice horizontal scroll or simple stacked list. Let's make it a stacked list of up to 3 latest announcements,
            // so they don't take up too much vertical space but remain extremely legible!
            val latestAnnouncements = announcementsList.take(3)
            items(latestAnnouncements) { announcement ->
                val priorityColor = when (announcement.priority) {
                    "Urgent" -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                    "Important" -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                }

                val priorityText = when (announcement.priority) {
                    "Urgent" -> TranslationHelper.get("priority_urgent", isArabic)
                    "Important" -> TranslationHelper.get("priority_important", isArabic)
                    else -> TranslationHelper.get("priority_normal", isArabic)
                }

                val priorityTextColor = when (announcement.priority) {
                    "Urgent" -> MaterialTheme.colorScheme.error
                    "Important" -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                val icon = when (announcement.priority) {
                    "Urgent" -> Icons.Default.Campaign
                    "Important" -> Icons.Default.NotificationImportant
                    else -> Icons.Default.Info
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = priorityColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedAnnouncement = announcement }
                        .border(
                            width = 1.dp,
                            color = when (announcement.priority) {
                                "Urgent" -> MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                                "Important" -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(16.dp)
                        ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = priorityTextColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isArabic) announcement.titleAr else announcement.titleEn,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }

                            // Priority badge
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = when (announcement.priority) {
                                            "Urgent" -> MaterialTheme.colorScheme.error
                                            "Important" -> MaterialTheme.colorScheme.tertiary
                                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                        },
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = priorityText,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (announcement.priority in listOf("Urgent", "Important")) {
                                        Color.White
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }

                        Text(
                            text = if (isArabic) announcement.contentAr else announcement.contentEn,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 16.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (isArabic) announcement.authorNameAr else announcement.authorNameEn,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = announcement.postedDate,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Stats Title
        item {
            Text(
                text = TranslationHelper.get("quick_stats", isArabic),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Quad Metric Cards Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardMetricCard(
                        title = TranslationHelper.get("total_employees", isArabic),
                        value = totalEmp.toString(),
                        icon = Icons.Default.Group,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTab("employees") }
                    )

                    DashboardMetricCard(
                        title = TranslationHelper.get("present_employees", isArabic),
                        value = presentCount.toString(),
                        icon = Icons.Default.FactCheck,
                        color = Color(0xFF10B981), // success color
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTab("attendance") }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardMetricCard(
                        title = TranslationHelper.get("late_employees", isArabic),
                        value = lateCount.toString(),
                        icon = Icons.Default.Schedule,
                        color = Color(0xFFF59E0B), // warning amber
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTab("attendance") }
                    )

                    DashboardMetricCard(
                        title = TranslationHelper.get("active_leaves", isArabic),
                        value = activeLeavesCount.toString(),
                        icon = Icons.Default.EventAvailable,
                        color = Color(0xFF818CF8), // indigo
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTab("leaves") }
                    )
                }
            }
        }

        // Employee Quick Panel vs Manager Overview Charts
        item {
            if (role == "Employee") {
                // Quick actions for employee
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (isArabic) "إجراءات سريعة لموظفي نيكسورا" else "Nexora Employee Shortcuts",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Check-in shortcut
                            Button(
                                onClick = { onNavigateToTab("attendance") },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Fingerprint, contentDescription = null)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = TranslationHelper.get("nav_attendance", isArabic),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Request leave shortcut
                            Button(
                                onClick = { onNavigateToTab("leaves") },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f),
                                    contentColor = MaterialTheme.colorScheme.secondary
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.CalendarToday, contentDescription = null)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isArabic) "طلب إجازة" else "Ask Leave",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Payslip shortcut
                            Button(
                                onClick = { onNavigateToTab("payroll") },
                                modifier = Modifier.weight(1.5f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f),
                                    contentColor = MaterialTheme.colorScheme.tertiary
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Payments, contentDescription = null)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = TranslationHelper.get("nav_payroll", isArabic),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Evaluations shortcut
                            Button(
                                onClick = { onNavigateToTab("evaluations") },
                                modifier = Modifier.weight(1.5f).testTag("dashboard_evaluations_shortcut_btn"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Grade, contentDescription = null)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = TranslationHelper.get("nav_evaluations", isArabic),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Interactive Performance Ring / Radial Chart for Admins/HR
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Drawing Radial Ring
                        val activeCount = maxOf(1, activeEmp)
                        val attendancePercent = (presentCount.toFloat() / activeCount)

                        Box(
                            modifier = Modifier.size(110.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val ringPrimary = MaterialTheme.colorScheme.primary
                            val ringBackground = MaterialTheme.colorScheme.surfaceVariant

                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = ringBackground,
                                    radius = size.width * 0.4f,
                                    style = Stroke(width = 10.dp.toPx())
                                )
                                drawArc(
                                    color = ringPrimary,
                                    startAngle = -90f,
                                    sweepAngle = 360f * attendancePercent,
                                    useCenter = false,
                                    style = Stroke(width = 10.dp.toPx())
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${(attendancePercent * 100).toInt()}%",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isArabic) "حاضر اليوم" else "Present",
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Statistics details
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = TranslationHelper.get("performance_summary", isArabic),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(8.dp).background(Color(0xFF10B981), CircleShape))
                                    Text(if (isArabic) "حاضرون" else "Present", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("$presentCount", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(8.dp).background(Color(0xFFEF4444), CircleShape))
                                    Text(if (isArabic) "غائبون" else "Absent", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("$absentCount", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(8.dp).background(Color(0xFFF59E0B), CircleShape))
                                    Text(if (isArabic) "متأخرون" else "Late", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("$lateCount", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        val pendingRequests = employeesList.filter { it.status == "PendingApproval" }
        if (role == "Admin" && pendingRequests.isNotEmpty()) {
            item {
                Text(
                    text = if (isArabic) "طلبات الانضمام المعلقة (جديد)" else "Pending Join Requests (New)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )
            }
            items(pendingRequests) { request ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (isArabic) request.nameAr else request.nameEn,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${if (isArabic) request.jobTitleAr else request.jobTitleEn} • ${if (isArabic) request.departmentAr else request.departmentEn}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            // Status tag
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "قيد الانتظار" else "Pending",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Additional candidate info
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "البريد الإلكتروني" else "Email",
                                    fontSize = 10.sp,
                                    color = Color.Gray
                                )
                                Text(text = request.email, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "رقم الهاتف" else "Phone",
                                    fontSize = 10.sp,
                                    color = Color.Gray
                                )
                                Text(text = request.phone, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "المؤهل الدراسي" else "Qualification",
                                    fontSize = 10.sp,
                                    color = Color.Gray
                                )
                                Text(text = request.qualification, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "الراتب المتوقع" else "Expected Salary",
                                    fontSize = 10.sp,
                                    color = Color.Gray
                                )
                                Text(text = "%.2f SAR".format(request.basicSalary), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                        // Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    val nextCodeNumber = employeesList.filter { it.status != "PendingApproval" && it.status != "Rejected" }.size + 1
                                    val newCode = "NX-${String.format("%03d", nextCodeNumber)}"
                                    viewModel.updateEmployeeDetails(
                                        request.copy(
                                            status = "Active",
                                            employeeCode = newCode,
                                            hireDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                                        )
                                    )
                                    viewModel.logActivity(
                                        "قبول طلب انضمام",
                                        "Approve Join Request",
                                        "تم قبول طلب انضمام المتقدم ${request.nameAr} وتعيين الرقم الوظيفي $newCode",
                                        "Approved join request for ${request.nameEn} and assigned code $newCode"
                                    )
                                    viewModel.sendNotification(
                                        if (isArabic) "تم قبول الموظف الجديد" else "New Employee Approved",
                                        if (isArabic) "طلب انضمام مقبول" else "Join Request Approved",
                                        if (isArabic) "تم تفعيل ملف الموظف ${request.nameAr} بنجاح برقم $newCode" else "Employee ${request.nameEn} profile is now active with code $newCode",
                                        if (isArabic) "تم تفعيل ملف الموظف ${request.nameAr} بنجاح برقم $newCode" else "Employee ${request.nameEn} profile is now active with code $newCode",
                                        "success"
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF10B981)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isArabic) "قبول" else "Approve", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    viewModel.updateEmployeeDetails(
                                        request.copy(status = "Rejected")
                                    )
                                    viewModel.logActivity(
                                        "رفض طلب انضمام",
                                        "Reject Join Request",
                                        "تم رفض طلب انضمام المتقدم ${request.nameAr}",
                                        "Rejected join request for ${request.nameEn}"
                                    )
                                    viewModel.sendNotification(
                                        if (isArabic) "تم رفض طلب انضمام" else "Join Request Rejected",
                                        if (isArabic) "طلب انضمام مرفوض" else "Join Request Rejected",
                                        if (isArabic) "تم رفض طلب انضمام المتقدم ${request.nameAr}" else "Rejected join request for ${request.nameEn}",
                                        if (isArabic) "تم رفض طلب انضمام المتقدم ${request.nameAr}" else "Rejected join request for ${request.nameEn}",
                                        "error"
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFEF4444)
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isArabic) "رفض" else "Reject", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }

        if (role != "Employee") {
            // Outgoing Email Alerts Log Section
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isArabic) "سجل التنبيهات البريدية الصادرة" else "Outgoing Email Alerts Log",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = if (isArabic) "إجمالي: ${sentEmailsList.size}" else "Total: ${sentEmailsList.size}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            if (sentEmailsList.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mail,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = if (isArabic) "لم يتم إرسال أي تنبيهات بريدية بعد" else "No email alerts sent yet",
                                    color = MaterialTheme.colorScheme.outline,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            } else {
                items(sentEmailsList.reversed()) { email ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Send,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    Text(
                                        text = email.subject,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val formattedTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(email.timestamp))
                                Text(
                                    text = formattedTime,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                            
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.05f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${if (isArabic) "المرسل إليه:" else "To:"} ${email.recipient}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isArabic) "الحالة: تم الإرسال ✓" else "Status: Sent ✓",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.02f))
                                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = email.body,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }

        // Audit Logs (Activity Log - سجل العمليات) Title
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = TranslationHelper.get("recent_activity", isArabic),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = { showAllActivitiesDialog = true }
                ) {
                    Text(
                        text = if (isArabic) "عرض السجل بالكامل" else "View Full Log",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // List of Audit Logs
        if (auditLogsList.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = TranslationHelper.get("no_activities", isArabic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            // Display top 5 logs
            val topLogs = auditLogsList.take(5)
            items(topLogs) { log ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Timeline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) log.actionAr else log.actionEn,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
                                Text(
                                    text = sdf.format(Date(log.timestamp)),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = if (isArabic) log.detailsAr else log.detailsEn,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(10.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "${log.userName} (${log.userRole})",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAllActivitiesDialog) {
        FullActivitiesDialog(
            isArabic = isArabic,
            activities = auditLogsList,
            onDismiss = { showAllActivitiesDialog = false }
        )
    }

    if (selectedAnnouncement != null) {
        val announcement = selectedAnnouncement!!
        AlertDialog(
            onDismissRequest = { selectedAnnouncement = null },
            icon = {
                Icon(
                    imageVector = when (announcement.priority) {
                        "Urgent" -> Icons.Default.Campaign
                        "Important" -> Icons.Default.NotificationImportant
                        else -> Icons.Default.Info
                    },
                    contentDescription = null,
                    tint = when (announcement.priority) {
                        "Urgent" -> MaterialTheme.colorScheme.error
                        "Important" -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = if (isArabic) announcement.titleAr else announcement.titleEn,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Meta Row
                    Row(
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp)).padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isArabic) "الناشر:" else "Posted By:",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isArabic) announcement.authorNameAr else announcement.authorNameEn,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isArabic) "التاريخ:" else "Date:",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = announcement.postedDate,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Content text
                    Text(
                        text = if (isArabic) announcement.contentAr else announcement.contentEn,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 20.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedAnnouncement = null }
                ) {
                    Text(if (isArabic) "إغلاق" else "Close")
                }
            },
            dismissButton = {
                // If HR/Manager/Admin, show a delete button
                if (role != "Employee") {
                    TextButton(
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            viewModel.deleteAnnouncement(announcement.id)
                            selectedAnnouncement = null
                        }
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isArabic) "حذف الإعلان" else "Delete Announcement")
                    }
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }

    if (showCreateDialog) {
        var titleAr by remember { mutableStateOf("") }
        var titleEn by remember { mutableStateOf("") }
        var contentAr by remember { mutableStateOf("") }
        var contentEn by remember { mutableStateOf("") }
        var priority by remember { mutableStateOf("Normal") }
        
        val defaultAuthorAr = employeeUser?.nameAr ?: "إدارة الموارد البشرية"
        val defaultAuthorEn = employeeUser?.nameEn ?: "HR Department"
        var authorAr by remember { mutableStateOf(defaultAuthorAr) }
        var authorEn by remember { mutableStateOf(defaultAuthorEn) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = {
                Text(
                    text = TranslationHelper.get("add_announcement", isArabic),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                // Scrollable Column to support smaller screens cleanly!
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = titleAr,
                            onValueChange = { titleAr = it },
                            label = { Text(TranslationHelper.get("announcement_title_ar", isArabic)) },
                            modifier = Modifier.fillMaxWidth().testTag("announcement_title_ar_field")
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = titleEn,
                            onValueChange = { titleEn = it },
                            label = { Text(TranslationHelper.get("announcement_title_en", isArabic)) },
                            modifier = Modifier.fillMaxWidth().testTag("announcement_title_en_field")
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = contentAr,
                            onValueChange = { contentAr = it },
                            label = { Text(TranslationHelper.get("announcement_content_ar", isArabic)) },
                            modifier = Modifier.fillMaxWidth().height(100.dp).testTag("announcement_content_ar_field"),
                            maxLines = 5
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = contentEn,
                            onValueChange = { contentEn = it },
                            label = { Text(TranslationHelper.get("announcement_content_en", isArabic)) },
                            modifier = Modifier.fillMaxWidth().height(100.dp).testTag("announcement_content_en_field"),
                            maxLines = 5
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = authorAr,
                            onValueChange = { authorAr = it },
                            label = { Text(TranslationHelper.get("announcement_author_ar", isArabic)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = authorEn,
                            onValueChange = { authorEn = it },
                            label = { Text(TranslationHelper.get("announcement_author_en", isArabic)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text(
                            text = TranslationHelper.get("announcement_priority", isArabic),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Normal", "Important", "Urgent").forEach { p ->
                                val isSelected = priority == p
                                val color = when (p) {
                                    "Urgent" -> MaterialTheme.colorScheme.error
                                    "Important" -> MaterialTheme.colorScheme.tertiary
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                val pText = when (p) {
                                    "Urgent" -> TranslationHelper.get("priority_urgent", isArabic)
                                    "Important" -> TranslationHelper.get("priority_important", isArabic)
                                    else -> TranslationHelper.get("priority_normal", isArabic)
                                }

                                Button(
                                    onClick = { priority = p },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) color else color.copy(alpha = 0.1f),
                                        contentColor = if (isSelected) Color.White else color
                                    ),
                                    modifier = Modifier.weight(1f).testTag("priority_chip_$p"),
                                    contentPadding = PaddingValues(horizontal = 4.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(text = pText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (titleAr.isNotBlank() && titleEn.isNotBlank() && contentAr.isNotBlank() && contentEn.isNotBlank()) {
                            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                            val currentDateTime = sdf.format(Date())
                            val newAnnouncement = Announcement(
                                titleAr = titleAr,
                                titleEn = titleEn,
                                contentAr = contentAr,
                                contentEn = contentEn,
                                postedDate = currentDateTime,
                                authorNameAr = authorAr.ifBlank { defaultAuthorAr },
                                authorNameEn = authorEn.ifBlank { defaultAuthorEn },
                                priority = priority
                            )
                            viewModel.insertAnnouncement(newAnnouncement)
                            showCreateDialog = false
                        }
                    },
                    modifier = Modifier.testTag("submit_announcement_btn")
                ) {
                    Text(TranslationHelper.get("submit_announcement", isArabic))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
fun DashboardMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .clickable { onClick() }
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column {
                Text(
                    text = value,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = title,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingProgressWidget(
    isArabic: Boolean,
    employeeUser: com.example.data.model.Employee?,
    onNavigateToTab: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val empId = employeeUser?.id ?: "guest"
    val sharedPrefs = remember(empId) {
        context.getSharedPreferences("onboarding_prefs_$empId", Context.MODE_PRIVATE)
    }

    var profileCompleted by remember(empId) { mutableStateOf(sharedPrefs.getBoolean("profile_completed", false)) }
    var contractSigned by remember(empId) { mutableStateOf(sharedPrefs.getBoolean("contract_signed", false)) }
    var orientationDone by remember(empId) { mutableStateOf(sharedPrefs.getBoolean("orientation_done", false)) }
    var directDepositSetup by remember(empId) { mutableStateOf(sharedPrefs.getBoolean("direct_deposit_setup", false)) }
    var conductQuizCompleted by remember(empId) { mutableStateOf(sharedPrefs.getBoolean("conduct_quiz_completed", false)) }

    // Dialog trigger states
    var showProfileDialog by remember { mutableStateOf(false) }
    var showContractDialog by remember { mutableStateOf(false) }
    var showOrientationDialog by remember { mutableStateOf(false) }
    var showBankingDialog by remember { mutableStateOf(false) }
    var showQuizDialog by remember { mutableStateOf(false) }

    val saveTaskState = { key: String, value: Boolean ->
        sharedPrefs.edit().putBoolean(key, value).apply()
        when (key) {
            "profile_completed" -> profileCompleted = value
            "contract_signed" -> contractSigned = value
            "orientation_done" -> orientationDone = value
            "direct_deposit_setup" -> directDepositSetup = value
            "conduct_quiz_completed" -> conductQuizCompleted = value
        }
    }

    val completedCount = listOf(profileCompleted, contractSigned, orientationDone, directDepositSetup, conductQuizCompleted).count { it }
    val totalTasks = 5
    val percent = (completedCount * 100) / totalTasks

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                shape = RoundedCornerShape(20.dp)
            )
            .testTag("onboarding_progress_card"),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with Progress Circular Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = TranslationHelper.get("onboarding_title", isArabic),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = TranslationHelper.get("onboarding_subtitle", isArabic),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(60.dp)
                ) {
                    CircularProgressIndicator(
                        progress = percent / 100f,
                        modifier = Modifier.size(60.dp),
                        strokeWidth = 5.dp,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    )
                    Text(
                        text = "$percent%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Divider
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Celebration screen if 100% completed!
            if (percent == 100) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF4CAF50), // Nice green success color
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (isArabic) "تهانينا! لقد أكملت جميع مهام اليوم الأول" else "Congratulations! You're fully onboarded!",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isArabic) "مرحباً بك رسمياً في عائلة نيكسورا للموارد البشرية. نتمنى لك مسيرة مهنية حافلة بالنجاح والإنجازات!" else "Welcome officially to the Nexora HR family. We wish you a prosperous and successful career ahead!",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                        Button(
                            onClick = {
                                // Reset for demonstration / re-testing
                                saveTaskState("profile_completed", false)
                                saveTaskState("contract_signed", false)
                                saveTaskState("orientation_done", false)
                                saveTaskState("direct_deposit_setup", false)
                                saveTaskState("conduct_quiz_completed", false)
                            },
                            modifier = Modifier.height(36.dp).testTag("reset_onboarding_demo_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f),
                                contentColor = MaterialTheme.colorScheme.secondary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(if (isArabic) "إعادة تعيين للتجربة" else "Reset Onboarding (Demo)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // Task List Items
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Task 1: Profile Details Completion
                    OnboardingTaskRow(
                        title = TranslationHelper.get("onboarding_profile", isArabic),
                        desc = TranslationHelper.get("onboarding_profile_desc", isArabic),
                        isCompleted = profileCompleted,
                        isArabic = isArabic,
                        icon = Icons.Default.Person,
                        onClick = { showProfileDialog = true },
                        testTag = "onboarding_task_profile"
                    )

                    // Task 2: HR Contract Signing
                    OnboardingTaskRow(
                        title = TranslationHelper.get("onboarding_contract", isArabic),
                        desc = TranslationHelper.get("onboarding_contract_desc", isArabic),
                        isCompleted = contractSigned,
                        isArabic = isArabic,
                        icon = Icons.Default.Description,
                        onClick = { showContractDialog = true },
                        testTag = "onboarding_task_contract"
                    )

                    // Task 3: Office & Team Orientation
                    OnboardingTaskRow(
                        title = TranslationHelper.get("onboarding_orientation", isArabic),
                        desc = TranslationHelper.get("onboarding_orientation_desc", isArabic),
                        isCompleted = orientationDone,
                        isArabic = isArabic,
                        icon = Icons.Default.Place,
                        onClick = { showOrientationDialog = true },
                        testTag = "onboarding_task_orientation"
                    )

                    // Task 4: Direct Deposit / Banking Setup
                    OnboardingTaskRow(
                        title = TranslationHelper.get("onboarding_direct_deposit", isArabic),
                        desc = TranslationHelper.get("onboarding_direct_deposit_desc", isArabic),
                        isCompleted = directDepositSetup,
                        isArabic = isArabic,
                        icon = Icons.Default.CreditCard,
                        onClick = { showBankingDialog = true },
                        testTag = "onboarding_task_banking"
                    )

                    // Task 5: Code of Conduct Quiz
                    OnboardingTaskRow(
                        title = TranslationHelper.get("onboarding_quiz", isArabic),
                        desc = TranslationHelper.get("onboarding_quiz_desc", isArabic),
                        isCompleted = conductQuizCompleted,
                        isArabic = isArabic,
                        icon = Icons.Default.Info,
                        onClick = { showQuizDialog = true },
                        testTag = "onboarding_task_quiz"
                    )
                }
            }
        }
    }

    // Dialog 1: Profile details completion Dialog
    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            icon = { Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp)) },
            title = {
                Text(
                    text = TranslationHelper.get("onboarding_profile", isArabic),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) {
                            "لتسجيل بياناتك الشخصية بنجاح، يرجى الانتقال لتبويب الإعدادات ومراجعة بريدك الإلكتروني وهاتفك المحمول وعنوانك السكني ومهاراتك الفنية."
                        } else {
                            "To complete your profile, you can navigate to the Settings tab to update your email, phone, residential address, and technical skills."
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                    
                    if (employeeUser != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isArabic) "البيانات الحالية:" else "Current Details:",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(text = "${if (isArabic) "الاسم:" else "Name:"} ${if (isArabic) employeeUser.nameAr else employeeUser.nameEn}", fontSize = 11.sp)
                                Text(text = "${if (isArabic) "الهاتف:" else "Phone:"} ${employeeUser.phone}", fontSize = 11.sp)
                                Text(text = "${if (isArabic) "البريد:" else "Email:"} ${employeeUser.email}", fontSize = 11.sp)
                                Text(text = "${if (isArabic) "العنوان:" else "Address:"} ${employeeUser.address}", fontSize = 11.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        saveTaskState("profile_completed", true)
                        showProfileDialog = false
                    },
                    modifier = Modifier.testTag("profile_complete_confirm_btn")
                ) {
                    Text(if (isArabic) "تأكيد وإكمال المهمة" else "Verify & Complete Task")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showProfileDialog = false
                        onNavigateToTab("settings")
                    },
                    modifier = Modifier.testTag("profile_go_settings_btn")
                ) {
                    Text(if (isArabic) "الذهاب للإعدادات" else "Go to Settings")
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Dialog 2: Contract Signing Dialog
    if (showContractDialog) {
        var signatureName by remember { mutableStateOf("") }
        var signatureError by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showContractDialog = false },
            title = {
                Text(
                    text = TranslationHelper.get("onboarding_contract", isArabic),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 350.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isArabic) "يرجى قراءة بنود العقد الوظيفي الموحد ثم كتابة اسمك الكامل كخطوة لتوقيع العقد رقمياً:" else "Please read the official unified employment contract terms, then type your full name below to sign digitally:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Simulated Contract Document Viewer
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                Text(
                                    text = if (isArabic) "عقد عمل موحد - شركة نيكسورا" else "UNIFIED EMPLOYMENT CONTRACT - NEXORA INC.",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            item {
                                Text(
                                    text = if (isArabic) {
                                        "الطرف الأول: شركة نيكسورا لخدمات وحلول الموارد البشرية والتقنية.\n" +
                                        "الطرف الثاني: الموظف المذكور اسمه وبياناته أدناه.\n\n" +
                                        "البند الأول (طبيعة العمل): يلتزم الطرف الثاني بالعمل لدى الطرف الأول بموجب المسمى الوظيفي المعتمد، وأداء كافة المهام الموكلة إليه بمهنية وأمانة ووفقاً للسياسات المتبعة.\n\n" +
                                        "البند الثاني (السرية): يتعهد الطرف الثاني بالمحافظة التامة على سرية كافة المعلومات والبيانات الخاصة بالطرف الأول أو عملائه وعدم إفشائها بأي حال من الأحوال.\n\n" +
                                        "البند الثالث (الأجر والبدلات): يتقاضى الطرف الثاني الراتب والبدلات المتفق عليها والموضحة في سجل الرواتب الخاص به."
                                    } else {
                                        "Party A: Nexora HR Solutions and Technical Services Inc.\n" +
                                        "Party B: The Employee whose details and records are attached below.\n\n" +
                                        "Clause 1 (Nature of Work): Party B agrees to work for Party A in their approved job title, performing all assigned tasks with utmost professional integrity, honesty, and alignment with company policies.\n\n" +
                                        "Clause 2 (Confidentiality): Party B covenants to maintain strict confidentiality of all proprietary, technical, and client information of Party A and shall not disclose it under any circumstances.\n\n" +
                                        "Clause 3 (Compensation): Party B shall receive the basic monthly salary and allowances as detailed in their official digital payroll record."
                                    },
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 15.sp
                                )
                            }
                            if (employeeUser != null) {
                                item {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    HorizontalDivider()
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = "${if (isArabic) "اسم الموظف:" else "Employee Name:"} ${if (isArabic) employeeUser.nameAr else employeeUser.nameEn}", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(text = "${if (isArabic) "المسمى الوظيفي:" else "Job Title:"} ${if (isArabic) employeeUser.jobTitleAr else employeeUser.jobTitleEn}", fontSize = 10.sp)
                                    Text(text = "${if (isArabic) "الرقم القومي:" else "National ID:"} ${employeeUser.nationalId}", fontSize = 10.sp)
                                    Text(text = "${if (isArabic) "تاريخ التعيين:" else "Hire Date:"} ${employeeUser.hireDate}", fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    // Digital signature input field
                    OutlinedTextField(
                        value = signatureName,
                        onValueChange = {
                            signatureName = it
                            if (it.isNotBlank()) signatureError = false
                        },
                        label = { Text(if (isArabic) "اكتب اسمك الثلاثي للتوقيع" else "Type your full name to sign") },
                        modifier = Modifier.fillMaxWidth().testTag("contract_signature_field"),
                        singleLine = true,
                        isError = signatureError,
                        supportingText = {
                            if (signatureError) {
                                Text(if (isArabic) "يرجى كتابة الاسم للتوقيع" else "Please type your name to sign", color = MaterialTheme.colorScheme.error)
                            }
                        },
                        leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)) }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (signatureName.trim().length >= 4) {
                            saveTaskState("contract_signed", true)
                            showContractDialog = false
                        } else {
                            signatureError = true
                        }
                    },
                    modifier = Modifier.testTag("contract_sign_btn")
                ) {
                    Text(if (isArabic) "توقيع واعتماد العقد" else "Sign & Approve Contract")
                }
            },
            dismissButton = {
                TextButton(onClick = { showContractDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Dialog 3: Office & Team Orientation Walkthrough
    if (showOrientationDialog) {
        var tourStep by remember { mutableIntStateOf(1) }

        AlertDialog(
            onDismissRequest = { showOrientationDialog = false },
            title = {
                Text(
                    text = TranslationHelper.get("onboarding_orientation", isArabic),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isArabic) "اتبع خطوات الجولة لتتعرف على مقر عملك الجديد وزملائك في الفريق:" else "Follow these quick steps to get acquainted with your new workplace and teammates:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Card showing the active step
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Step Indicator Badge
                            Box(
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                                    .size(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$tourStep",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = when (tourStep) {
                                    1 -> if (isArabic) "الخطوة الأولى: مقابلة الفريق" else "Step 1: Meet the Team"
                                    2 -> if (isArabic) "الخطوة الثانية: استلام البطاقة التعريفية" else "Step 2: Get ID Badge"
                                    else -> if (isArabic) "الخطوة الثالثة: التعرف على المرافق" else "Step 3: Campus Tour"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = when (tourStep) {
                                    1 -> if (isArabic) {
                                        "توجه إلى مكتب مديرك المباشر ليعرفك بزملائك في القسم ويسلمك خطة العمل المبدئية للقسم."
                                    } else {
                                        "Head over to your direct manager's desk to meet your department teammates and receive your division's initial project plans."
                                    }
                                    2 -> if (isArabic) {
                                        "قم بزيارة مكتب الأمن أو إدارة الموارد البشرية للحصول على بطاقة الوصول الذكية (Access Badge) ومفتاح مكتبك الجديد."
                                    } else {
                                        "Visit the Security desk or HR office to collect your smart RFID Access Card/Badge and office keys."
                                    }
                                    else -> if (isArabic) {
                                        "قم بجولة حول المقر لتحديد موقع الكافيتريا، استراحة القهوة، صالات الاجتماعات، ومخارج الطوارئ."
                                    } else {
                                        "Explore the campus to find the main cafeteria, the best coffee machine, meeting rooms, and emergency escape exits."
                                    }
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    // Progress indicators
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(1, 2, 3).forEach { step ->
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (step == tourStep) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                    )
                                    .size(width = if (step == tourStep) 18.dp else 8.dp, height = 8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tourStep < 3) {
                            tourStep++
                        } else {
                            saveTaskState("orientation_done", true)
                            showOrientationDialog = false
                        }
                    },
                    modifier = Modifier.testTag("orientation_next_btn")
                ) {
                    Text(
                        if (tourStep < 3) (if (isArabic) "التالي" else "Next Step")
                        else (if (isArabic) "إكمال الجولة" else "Finish Tour")
                    )
                }
            },
            dismissButton = {
                if (tourStep > 1) {
                    TextButton(onClick = { tourStep-- }) {
                        Text(if (isArabic) "السابق" else "Back")
                    }
                } else {
                    TextButton(onClick = { showOrientationDialog = false }) {
                        Text(if (isArabic) "إلغاء" else "Cancel")
                    }
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Dialog 4: Banking / Direct Deposit Setup
    if (showBankingDialog) {
        var bankName by remember { mutableStateOf("") }
        var ibanNum by remember { mutableStateOf("") }
        var inputError by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showBankingDialog = false },
            title = {
                Text(
                    text = TranslationHelper.get("onboarding_direct_deposit", isArabic),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isArabic) "يرجى تقديم تفاصيل حسابك البنكي لتسهيل المعاملات المالية وإيداع راتبك الشهري عبر نظام الرواتب الذكي:" else "Please input your banking details below to facilitate direct deposit for your monthly salary via the smart payroll module:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = bankName,
                        onValueChange = {
                            bankName = it
                            if (it.isNotBlank()) inputError = false
                        },
                        label = { Text(if (isArabic) "اسم البنك" else "Bank Name") },
                        modifier = Modifier.fillMaxWidth().testTag("banking_bank_name_field"),
                        singleLine = true,
                        isError = inputError && bankName.isBlank(),
                        leadingIcon = { Icon(Icons.Default.CreditCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)) }
                    )

                    OutlinedTextField(
                        value = ibanNum,
                        onValueChange = {
                            ibanNum = it
                            if (it.isNotBlank()) inputError = false
                        },
                        label = { Text(if (isArabic) "رقم الآيبان الدولي (IBAN)" else "IBAN Number") },
                        placeholder = { Text("SA1234...") },
                        modifier = Modifier.fillMaxWidth().testTag("banking_iban_field"),
                        singleLine = true,
                        isError = inputError && ibanNum.isBlank(),
                        supportingText = {
                            if (inputError && (bankName.isBlank() || ibanNum.isBlank())) {
                                Text(if (isArabic) "يرجى ملء جميع الحقول المطلوبة" else "Please complete all required fields", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (bankName.isNotBlank() && ibanNum.isNotBlank()) {
                            // Persist banking details in SharedPreferences
                            sharedPrefs.edit()
                                .putString("saved_bank_name", bankName)
                                .putString("saved_iban", ibanNum)
                                .apply()

                            saveTaskState("direct_deposit_setup", true)
                            showBankingDialog = false
                        } else {
                            inputError = true
                        }
                    },
                    modifier = Modifier.testTag("banking_save_btn")
                ) {
                    Text(if (isArabic) "حفظ تفاصيل الراتب" else "Save Banking Info")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBankingDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Dialog 5: Code of Conduct Quiz
    if (showQuizDialog) {
        var activeQuestion by remember { mutableIntStateOf(1) }
        var selectedAnswer by remember { mutableStateOf("") }
        var quizCompletedSuccessfully by remember { mutableStateOf(false) }
        var quizErrorState by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showQuizDialog = false },
            title = {
                Text(
                    text = if (quizCompletedSuccessfully) (if (isArabic) "تهانينا! لقد اجتزت الاختبار" else "Quiz Passed Successfully!")
                           else TranslationHelper.get("onboarding_quiz", isArabic),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (quizCompletedSuccessfully) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFE8F5E9), RoundedCornerShape(12.dp))
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(44.dp))
                                Text(
                                    text = if (isArabic) "أحسنت صنعاً!" else "Fantastic Job!",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E7D32)
                                )
                                Text(
                                    text = if (isArabic) {
                                        "لقد أجبت بنجاح على جميع الأسئلة وحققت درجة كاملة 100%. أنت الآن ملم بالقيم والمعايير المهنية الأساسية للشركة."
                                    } else {
                                        "You have successfully answered all questions with a perfect score. You are now fully certified on Nexora's core behavioral standards and work ethics!"
                                    },
                                    fontSize = 11.sp,
                                    color = Color(0xFF388E3C),
                                    textAlign = TextAlign.Center,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    } else {
                        Text(
                            text = if (isArabic) "أجب عن الأسئلة القليلة التالية لاعتماد ميثاق العمل الأخلاقي:" else "Answer these simple questions to complete your ethical conduct certification:",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Question Block
                        val questionTitle = when (activeQuestion) {
                            1 -> if (isArabic) "س1: ما هي القيم الأساسية لأخلاقيات العمل في نيكسورا؟" else "Q1: What is Nexora's core workplace value?"
                            2 -> if (isArabic) "س2: ما هي سياسة الشركة تجاه خصوصية بيانات العملاء والموظفين؟" else "Q2: What is the policy regarding customer & employee data privacy?"
                            else -> if (isArabic) "س3: كيف يجب تقديم طلبات الإجازات السنوية أو المرضية؟" else "Q3: How should annual or sick leaves be requested?"
                        }

                        val options = when (activeQuestion) {
                            1 -> listOf(
                                "A" to if (isArabic) "الأمانة والنزاهة المهنية والعمل الجماعي" else "Honesty, professional integrity, and teamwork",
                                "B" to if (isArabic) "إنجاز المهام بأقصى سرعة بغض النظر عن الجودة" else "Completing tasks with maximum speed ignoring quality",
                                "C" to if (isArabic) "التواجد في المكتب للمظهر فقط" else "Being physically present merely for appearance"
                            )
                            2 -> listOf(
                                "A" to if (isArabic) "يمكن مشاركتها بحرية مع الأصدقاء والعائلة" else "Can be shared freely with friends and family",
                                "B" to if (isArabic) "تعتبر سرية للغاية ومحمية بموجب القانون الوظيفي" else "Strictly protected and private under policy guidelines",
                                "C" to if (isArabic) "متاحة بشكل علني على الإنترنت للجميع" else "Publicly accessible online to anyone interested"
                            )
                            else -> listOf(
                                "A" to if (isArabic) "مسبقاً وبشكل إلكتروني عبر تطبيق نيكسورا" else "In advance digitally via the Nexora HR App",
                                "B" to if (isArabic) "عبر مراسلة الزملاء في منصات التواصل بشكل غير رسمي" else "Via informal chat messaging to peers directly",
                                "C" to if (isArabic) "لا داعي للتقديم، يمكنك الغياب دون طلب" else "No formal request is required at all"
                            )
                        }

                        Text(
                            text = questionTitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            options.forEach { (key, label) ->
                                val isSelected = selectedAnswer == key
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            selectedAnswer = key
                                            quizErrorState = false
                                        }
                                        .padding(12.dp)
                                        .testTag("quiz_option_${activeQuestion}_$key"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = {
                                            selectedAnswer = key
                                            quizErrorState = false
                                        },
                                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                                    )
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (quizErrorState) {
                            Text(
                                text = if (isArabic) "الإجابة غير صحيحة، يرجى المحاولة مرة أخرى!" else "Incorrect answer, please try again!",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (quizCompletedSuccessfully) {
                            saveTaskState("conduct_quiz_completed", true)
                            showQuizDialog = false
                        } else {
                            if (selectedAnswer.isBlank()) return@Button
                            
                            // Correct answers are "A" for Q1, "B" for Q2, "A" for Q3
                            val isCorrect = when (activeQuestion) {
                                1 -> selectedAnswer == "A"
                                2 -> selectedAnswer == "B"
                                else -> selectedAnswer == "A"
                            }

                            if (isCorrect) {
                                if (activeQuestion < 3) {
                                    activeQuestion++
                                    selectedAnswer = ""
                                    quizErrorState = false
                                } else {
                                    quizCompletedSuccessfully = true
                                }
                            } else {
                                quizErrorState = true
                            }
                        }
                    },
                    modifier = Modifier.testTag("quiz_confirm_btn")
                ) {
                    Text(
                        if (quizCompletedSuccessfully) (if (isArabic) "تم" else "Dismiss")
                        else (if (isArabic) "تأكيد الإجابة" else "Submit Answer")
                    )
                }
            },
            dismissButton = {
                if (!quizCompletedSuccessfully) {
                    TextButton(onClick = { showQuizDialog = false }) {
                        Text(if (isArabic) "إلغاء" else "Cancel")
                    }
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
fun OnboardingTaskRow(
    title: String,
    desc: String,
    isCompleted: Boolean,
    isArabic: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) MaterialTheme.colorScheme.primary.copy(alpha = 0.03f)
                             else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isCompleted) Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                else Modifier
            )
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Task Icon / Completion Badge
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isCompleted) Color(0xFF4CAF50).copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Default.CheckCircle else icon,
                        contentDescription = null,
                        tint = if (isCompleted) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Task Details
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCompleted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = desc,
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isCompleted) 0.6f else 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Action Button
            if (isCompleted) {
                Box(
                    modifier = Modifier
                        .background(Color(0xFFE8F5E9), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = TranslationHelper.get("onboarding_done", isArabic),
                        color = Color(0xFF2E7D32),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = onClick,
                    modifier = Modifier.height(30.dp).testTag("${testTag}_action_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = TranslationHelper.get("onboarding_start_task", isArabic),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullActivitiesDialog(
    isArabic: Boolean,
    activities: List<com.example.data.model.AuditLog>,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(activities, searchQuery) {
        if (searchQuery.isBlank()) activities
        else activities.filter {
            it.actionAr.contains(searchQuery, ignoreCase = true) ||
            it.actionEn.contains(searchQuery, ignoreCase = true) ||
            it.detailsAr.contains(searchQuery, ignoreCase = true) ||
            it.detailsEn.contains(searchQuery, ignoreCase = true) ||
            it.userName.contains(searchQuery, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "سجل نشاطات الموظفين بالكامل" else "Full Employee Activity Log",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                // Search field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(if (isArabic) "بحث في النشاطات..." else "Search activities...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    ),
                    singleLine = true
                )

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isArabic) "لا توجد نشاطات تطابق البحث" else "No matching activities found",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered) { log ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Timeline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isArabic) log.actionAr else log.actionEn,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )

                                            val sdf = SimpleDateFormat("yyyy-MM-dd hh:mm a", Locale.getDefault())
                                            Text(
                                                text = sdf.format(Date(log.timestamp)),
                                                fontSize = 9.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Text(
                                            text = if (isArabic) log.detailsAr else log.detailsEn,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(10.dp), tint = MaterialTheme.colorScheme.primary)
                                            Text(
                                                text = "${log.userName} (${log.userRole})",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
