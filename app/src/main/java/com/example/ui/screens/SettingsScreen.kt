package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CompanyConfig
import com.example.data.model.DepartmentSchedule
import com.example.ui.TranslationHelper
import com.example.ui.viewmodel.HRViewModel

@Composable
fun SettingsScreen(viewModel: HRViewModel) {
    val isArabic by viewModel.currentLanguage.collectAsState()
    val isDark by viewModel.isDarkMode.collectAsState()
    val role by viewModel.currentUserRole.collectAsState()
    val configState by viewModel.companyConfig.collectAsState()

    // Form inputs for Company configurations
    var companyNameAr by remember { mutableStateOf("") }
    var companyNameEn by remember { mutableStateOf("") }
    var workStart by remember { mutableStateOf("") }
    var workEnd by remember { mutableStateOf("") }
    var weekends by remember { mutableStateOf("") }
    var gpsLat by remember { mutableStateOf("") }
    var gpsLng by remember { mutableStateOf("") }
    var gpsRadius by remember { mutableStateOf("") }

    // Synchronize inputs when config loads
    LaunchedEffect(configState) {
        configState?.let { config ->
            companyNameAr = config.companyNameAr
            companyNameEn = config.companyNameEn
            workStart = config.workingHoursStart
            workEnd = config.workingHoursEnd
            weekends = config.weekendDays
            gpsLat = config.gpsLatitude.toString()
            gpsLng = config.gpsLongitude.toString()
            gpsRadius = config.gpsRadiusMeters.toString()
        }
    }

    val departmentSchedules by viewModel.departmentSchedules.collectAsState()

    var editingSchedule by remember { mutableStateOf<DepartmentSchedule?>(null) }
    var isAddingNew by remember { mutableStateOf(false) }

    var editingDeptId by remember { mutableStateOf("") }
    var editingDeptNameAr by remember { mutableStateOf("") }
    var editingDeptNameEn by remember { mutableStateOf("") }
    var editingWorkStart by remember { mutableStateOf("") }
    var editingWorkEnd by remember { mutableStateOf("") }
    var editingWeekends by remember { mutableStateOf("") }

    LaunchedEffect(editingSchedule) {
        editingSchedule?.let { schedule ->
            editingDeptId = schedule.departmentId
            editingDeptNameAr = schedule.departmentNameAr
            editingDeptNameEn = schedule.departmentNameEn
            editingWorkStart = schedule.workingHoursStart
            editingWorkEnd = schedule.workingHoursEnd
            editingWeekends = schedule.weekendDays
        }
    }

    LaunchedEffect(isAddingNew) {
        if (isAddingNew) {
            editingDeptId = ""
            editingDeptNameAr = ""
            editingDeptNameEn = ""
            editingWorkStart = "08:00"
            editingWorkEnd = "16:00"
            editingWeekends = "Friday,Saturday"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Connected Account Banner
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }

                    Column {
                        Text(
                            text = TranslationHelper.get("logged_as", isArabic),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = when (role) {
                                "Admin" -> TranslationHelper.get("login_role_admin", isArabic)
                                "HR" -> TranslationHelper.get("login_role_hr", isArabic)
                                "Supervisor" -> TranslationHelper.get("login_role_supervisor", isArabic)
                                else -> TranslationHelper.get("login_role_employee", isArabic)
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Appearance Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = TranslationHelper.get("appearance", isArabic),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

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
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Switch Theme row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(TranslationHelper.get("dark_mode", isArabic), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Switch(
                                checked = isDark,
                                onCheckedChange = { viewModel.toggleTheme() },
                                modifier = Modifier.testTag("theme_toggle_switch")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                        // Switch Language row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleLanguage() }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(if (isArabic) "اللغة المفضلة" else "Preferred Language", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = TranslationHelper.get("switch_lang", isArabic),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("lang_toggle_btn")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                        // Switch Biometric Authentication row
                        val isBiometricEnabled by viewModel.isBiometricsEnabled.collectAsState()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(if (isArabic) "تسجيل الدخول بالبصمة" else "Biometric Login", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Switch(
                                checked = isBiometricEnabled,
                                onCheckedChange = { viewModel.setBiometricsEnabled(it) },
                                modifier = Modifier.testTag("biometric_toggle_switch")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                        // Switch Push Notifications row
                        val isPushNotificationsEnabled by viewModel.isPushNotificationsEnabled.collectAsState()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(if (isArabic) "الإشعارات التلقائية (Push)" else "Push Notifications", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Switch(
                                checked = isPushNotificationsEnabled,
                                onCheckedChange = { viewModel.setPushNotificationsEnabled(it) },
                                modifier = Modifier.testTag("push_notifications_toggle_switch")
                            )
                        }
                    }
                }
            }
        }

        // Security & Token Storage (JWT) Section
        item {
            val jwtToken by viewModel.jwtToken.collectAsState()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isArabic) "الأمان وتشفير البيانات" else "Security & Encryption",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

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
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (isArabic) "محرك التخزين الآمن (EncryptedSharedPreferences)" else "Secure Storage Engine",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = if (isArabic) {
                                "يتم تشفير رموز التحقق JWT والبيانات الحساسة على الجهاز تلقائياً باستخدام خوارزمية تشفير AES-256-GCM متوافقة مع معايير الأمان العالية ومخزنة في مساحة النظام الآمنة."
                            } else {
                                "JWT authentication tokens and sensitive credentials are encrypted natively using AES-256-GCM with KeyStore-backed master keys."
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isArabic) "رمز التحقق الحالي (JWT Token):" else "Current JWT Token:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (jwtToken.isNotEmpty()) {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = jwtToken.take(30) + "..." + jwtToken.takeLast(15),
                                            fontSize = 11.sp,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = Color(0xFF4CAF50),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = if (isArabic) "مشفر بأمان (AES-256-GCM)" else "Encrypted & Secured",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF4CAF50)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = if (isArabic) "لا يوجد رمز مخزن حالياً" else "No token stored currently",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.error,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                )
                            }
                        }
                    }
                }
            }
        }

        // Company and Geofence Configurations (Only for Admin & HR)
        if (role == "Admin" || role == "HR") {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = TranslationHelper.get("company_settings", isArabic),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = if (isArabic) companyNameAr else companyNameEn,
                                onValueChange = {
                                    if (isArabic) companyNameAr = it else companyNameEn = it
                                },
                                label = { Text(TranslationHelper.get("company_name", isArabic)) },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = workStart,
                                    onValueChange = { workStart = it },
                                    label = { Text(if (isArabic) "البدء (HH:MM)" else "Start") },
                                    modifier = Modifier.weight(1f)
                                )

                                OutlinedTextField(
                                    value = workEnd,
                                    onValueChange = { workEnd = it },
                                    label = { Text(if (isArabic) "الانتهاء (HH:MM)" else "End") },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedTextField(
                                value = weekends,
                                onValueChange = { weekends = it },
                                label = { Text(TranslationHelper.get("weekend_days", isArabic)) },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = gpsLat,
                                    onValueChange = { gpsLat = it },
                                    label = { Text("Lat") },
                                    modifier = Modifier.weight(1f)
                                )

                                OutlinedTextField(
                                    value = gpsLng,
                                    onValueChange = { gpsLng = it },
                                    label = { Text("Lng") },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedTextField(
                                value = gpsRadius,
                                onValueChange = { gpsRadius = it },
                                label = { Text(if (isArabic) "نصف قطر النطاق (متر)" else "Geofence Radius (meters)") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Button(
                                onClick = {
                                    val newConfig = CompanyConfig(
                                        id = 1,
                                        companyNameAr = companyNameAr,
                                        companyNameEn = companyNameEn,
                                        workingHoursStart = workStart,
                                        workingHoursEnd = workEnd,
                                        weekendDays = weekends,
                                        gpsLatitude = gpsLat.toDoubleOrNull() ?: 24.7136,
                                        gpsLongitude = gpsLng.toDoubleOrNull() ?: 46.6753,
                                        gpsRadiusMeters = gpsRadius.toDoubleOrNull() ?: 200.0
                                    )
                                    viewModel.updateOfficeConfig(newConfig)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_company_config_btn"),
                                shape = RoundedCornerShape(10.dp)
                              ) {
                                Text(TranslationHelper.get("save_config", isArabic), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = TranslationHelper.get("dept_schedules_title", isArabic),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = TranslationHelper.get("dept_schedules_desc", isArabic),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                lineHeight = 14.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    if (departmentSchedules.isEmpty()) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isArabic) "لا توجد جداول أقسام مخصصة" else "No custom department schedules configured",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        departmentSchedules.forEach { schedule ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.Schedule,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = if (isArabic) schedule.departmentNameAr else schedule.departmentNameEn,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp
                                                )
                                                Text(
                                                    text = "${TranslationHelper.get("department_name", isArabic)} Code: ${schedule.departmentId}",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            IconButton(
                                                onClick = { editingSchedule = schedule },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = "Edit",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    viewModel.deleteDepartmentSchedule(
                                                        schedule.departmentId,
                                                        schedule.departmentNameAr,
                                                        schedule.departmentNameEn
                                                    )
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Delete",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = if (isArabic) "ساعات العمل" else "Working Hours",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${schedule.workingHoursStart} - ${schedule.workingHoursEnd}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = if (isArabic) "أيام العطلة" else "Weekend Days",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            val translatedWeekends = schedule.weekendDays.split(",")
                                                .map { day ->
                                                    when (day.trim()) {
                                                        "Sunday" -> if (isArabic) "الأحد" else "Sunday"
                                                        "Monday" -> if (isArabic) "الاثنين" else "Monday"
                                                        "Tuesday" -> if (isArabic) "الثلاثاء" else "Tuesday"
                                                        "Wednesday" -> if (isArabic) "الأربعاء" else "Wednesday"
                                                        "Thursday" -> if (isArabic) "الخميس" else "Thursday"
                                                        "Friday" -> if (isArabic) "الجمعة" else "Friday"
                                                        "Saturday" -> if (isArabic) "السبت" else "Saturday"
                                                        else -> day
                                                    }
                                                }.joinToString(", ")
                                            Text(
                                                text = if (translatedWeekends.isBlank()) (if (isArabic) "لا توجد" else "None") else translatedWeekends,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = { isAddingNew = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("add_department_schedule_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(TranslationHelper.get("add_dept_schedule", isArabic), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Database Backup & Restore Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = TranslationHelper.get("system_backup", isArabic),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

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
                        Button(
                            onClick = { viewModel.backupDatabase() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("backup_db_btn"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            )
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(TranslationHelper.get("backup_now_btn", isArabic), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { viewModel.restoreDatabase() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("restore_db_btn"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary
                            )
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(TranslationHelper.get("restore_now_btn", isArabic), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (editingSchedule != null || isAddingNew) {
        val isEdit = editingSchedule != null
        AlertDialog(
            onDismissRequest = {
                editingSchedule = null
                isAddingNew = false
            },
            title = {
                Text(
                    text = if (isEdit) TranslationHelper.get("edit_dept_schedule", isArabic) else TranslationHelper.get("add_dept_schedule", isArabic),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Department Code
                    OutlinedTextField(
                        value = editingDeptId,
                        onValueChange = { editingDeptId = it },
                        label = { Text(if (isArabic) "رمز القسم (مثال: IT)" else "Department Code (e.g. IT)") },
                        enabled = !isEdit,
                        modifier = Modifier.fillMaxWidth().testTag("dept_code_field"),
                        singleLine = true
                    )

                    // Arabic Name
                    OutlinedTextField(
                        value = editingDeptNameAr,
                        onValueChange = { editingDeptNameAr = it },
                        label = { Text(if (isArabic) "اسم القسم بالعربية" else "Department Name (Arabic)") },
                        modifier = Modifier.fillMaxWidth().testTag("dept_name_ar_field"),
                        singleLine = true
                    )

                    // English Name
                    OutlinedTextField(
                        value = editingDeptNameEn,
                        onValueChange = { editingDeptNameEn = it },
                        label = { Text(if (isArabic) "اسم القسم بالإنجليزية" else "Department Name (English)") },
                        modifier = Modifier.fillMaxWidth().testTag("dept_name_en_field"),
                        singleLine = true
                    )

                    // Working Hours Start & End
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = editingWorkStart,
                            onValueChange = { editingWorkStart = it },
                            label = { Text(if (isArabic) "البدء (HH:MM)" else "Start") },
                            modifier = Modifier.weight(1f).testTag("dept_start_field"),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = editingWorkEnd,
                            onValueChange = { editingWorkEnd = it },
                            label = { Text(if (isArabic) "الانتهاء (HH:MM)" else "End") },
                            modifier = Modifier.weight(1f).testTag("dept_end_field"),
                            singleLine = true
                        )
                    }

                    // Weekend Days Selection
                    WeekendDaysSelector(
                        selectedDaysCsv = editingWeekends,
                        onDaysChanged = { editingWeekends = it },
                        isArabic = isArabic
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editingDeptId.isNotBlank() && editingDeptNameAr.isNotBlank() && editingDeptNameEn.isNotBlank()) {
                            val schedule = DepartmentSchedule(
                                departmentId = editingDeptId.trim().uppercase(),
                                departmentNameAr = editingDeptNameAr.trim(),
                                departmentNameEn = editingDeptNameEn.trim(),
                                workingHoursStart = editingWorkStart.trim(),
                                workingHoursEnd = editingWorkEnd.trim(),
                                weekendDays = editingWeekends
                            )
                            viewModel.updateDepartmentSchedule(schedule)
                            editingSchedule = null
                            isAddingNew = false
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("save_dept_schedule_confirm_btn")
                ) {
                    Text(TranslationHelper.get("save_changes", isArabic))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        editingSchedule = null
                        isAddingNew = false
                    }
                ) {
                    Text(TranslationHelper.get("cancel", isArabic))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun WeekendDaysSelector(
    selectedDaysCsv: String,
    onDaysChanged: (String) -> Unit,
    isArabic: Boolean
) {
    val daysList = listOf(
        "Sunday" to ("الأحد" to "Sunday"),
        "Monday" to ("الاثنين" to "Monday"),
        "Tuesday" to ("الثلاثاء" to "Tuesday"),
        "Wednesday" to ("الأربعاء" to "Wednesday"),
        "Thursday" to ("الخميس" to "Thursday"),
        "Friday" to ("الجمعة" to "Friday"),
        "Saturday" to ("السبت" to "Saturday")
    )
    val selectedDays = remember(selectedDaysCsv) {
        selectedDaysCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = TranslationHelper.get("weekly_holidays", isArabic),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            daysList.forEach { (dayEngKey, pair) ->
                val (dayAr, dayEn) = pair
                val isSelected = selectedDays.contains(dayEngKey)
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        val newSet = if (isSelected) {
                            selectedDays - dayEngKey
                        } else {
                            selectedDays + dayEngKey
                        }
                        onDaysChanged(newSet.joinToString(","))
                    },
                    label = { Text(if (isArabic) dayAr else dayEn, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }
    }
}
