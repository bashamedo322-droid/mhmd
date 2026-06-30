package com.example.ui.screens

import androidx.compose.animation.*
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LeaveRequest
import com.example.ui.TranslationHelper
import com.example.ui.viewmodel.HRViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeavesScreen(viewModel: HRViewModel) {
    val isArabic by viewModel.currentLanguage.collectAsState()
    val role by viewModel.currentUserRole.collectAsState()
    val employeeUser by viewModel.currentEmployeeUser.collectAsState()
    val allLeaveRequests by viewModel.leaveRequests.collectAsState()

    var activeTab by remember { mutableStateOf("history") } // "history" or "request"
    var selectedStatusFilter by remember { mutableStateOf("All") } // "All", "Pending", "Approved", "Rejected"
    var selectedLeaveToProcess by remember { mutableStateOf<LeaveRequest?>(null) }

    // Form states
    var leaveTypeAr by remember { mutableStateOf("إجازة سنوية") }
    var leaveTypeEn by remember { mutableStateOf("Annual Leave") }
    
    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    var startDate by remember { mutableStateOf(todayStr) }
    var daysCount by remember { mutableStateOf(5) }
    var reasonText by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    // Manager review notes
    var managerComment by remember { mutableStateOf("") }

    // Calculate end date dynamically
    val computedEndDate = remember(startDate, daysCount) {
        calculateEndDate(startDate, daysCount)
    }

    // Filter requests
    val userRequests = if (role == "Employee" && employeeUser != null) {
        allLeaveRequests.filter { it.employeeId == employeeUser!!.id }
    } else {
        allLeaveRequests
    }

    val displayRequests = when (selectedStatusFilter) {
        "Pending" -> userRequests.filter { it.status == "Pending" }
        "Approved" -> userRequests.filter { it.status == "Approved" }
        "Rejected" -> userRequests.filter { it.status == "Rejected" }
        else -> userRequests
    }

    Scaffold { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)
            ) {
                // Header card with leave balances (For Employees only)
                if (role == "Employee") {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.Transparent
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.primaryContainer,
                                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                                            )
                                        )
                                    )
                                    .padding(20.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (isArabic) "رصيد إجازاتك السنوية المتبقي" else "Your Remaining Annual Leave",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "21",
                                                fontSize = 32.sp,
                                                fontWeight = FontWeight.Black,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = if (isArabic) "يوم" else "Days",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(bottom = 6.dp)
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.DateRange,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Multi-Tab Capsule Switcher for Employees
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .padding(4.dp)
                        ) {
                            // Tab 1: Submit Request
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (activeTab == "request") MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { activeTab = "request" }
                                    .padding(vertical = 10.dp)
                                    .testTag("leaves_tab_request"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.AddCircle,
                                        contentDescription = null,
                                        tint = if (activeTab == "request") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isArabic) "تقديم طلب إجازة" else "Submit Leave",
                                        color = if (activeTab == "request") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            // Tab 2: My History
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (activeTab == "history") MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { activeTab = "history" }
                                    .padding(vertical = 10.dp)
                                    .testTag("leaves_tab_history"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.History,
                                        contentDescription = null,
                                        tint = if (activeTab == "history") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isArabic) "سجل طلباتي" else "My Requests",
                                        color = if (activeTab == "history") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // If Employee role is active, render dynamically based on active tab selection
                if (role == "Employee") {
                    if (activeTab == "request") {
                        // Submit Leave Request Interactive Form Screen
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "تعبئة بيانات طلب الإجازة" else "Fill Leave Details",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))

                                    // Leave Type select cards
                                    Text(
                                        text = if (isArabic) "حدد نوع الإجازة المطلوبة:" else "Select Leave Type:",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    val isAnnual = leaveTypeEn == "Annual Leave"
                                    val isSick = leaveTypeEn == "Sick Leave"

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Annual Leave Selector Card
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isAnnual) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                                .border(
                                                    width = if (isAnnual) 2.dp else 1.dp,
                                                    color = if (isAnnual) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable {
                                                    leaveTypeAr = "إجازة سنوية"
                                                    leaveTypeEn = "Annual Leave"
                                                }
                                                .padding(12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.FlightTakeoff,
                                                    contentDescription = null,
                                                    tint = if (isAnnual) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Text(
                                                    text = if (isArabic) "إجازة سنوية" else "Annual Leave",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isAnnual) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        // Sick Leave Selector Card
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isSick) MaterialTheme.colorScheme.error.copy(alpha = 0.05f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                                .border(
                                                    width = if (isSick) 2.dp else 1.dp,
                                                    color = if (isSick) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable {
                                                    leaveTypeAr = "إجازة مرضية"
                                                    leaveTypeEn = "Sick Leave"
                                                }
                                                .padding(12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.LocalHospital,
                                                    contentDescription = null,
                                                    tint = if (isSick) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Text(
                                                    text = if (isArabic) "إجازة مرضية" else "Sick Leave",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSick) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    // Start Date input
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showDatePicker = true }
                                    ) {
                                        OutlinedTextField(
                                            value = startDate,
                                            onValueChange = {},
                                            readOnly = true,
                                            enabled = false,
                                            label = { Text(if (isArabic) "تاريخ البدء (YYYY-MM-DD)" else "Start Date (YYYY-MM-DD)") },
                                            leadingIcon = {
                                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            },
                                            modifier = Modifier.fillMaxWidth().testTag("leave_start_date_input"),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                disabledLeadingIconColor = MaterialTheme.colorScheme.primary
                                            )
                                        )
                                    }

                                    if (showDatePicker) {
                                        val datePickerState = rememberDatePickerState(
                                            initialSelectedDateMillis = try {
                                                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(startDate)?.time
                                            } catch (e: Exception) {
                                                null
                                            } ?: System.currentTimeMillis()
                                        )
                                        DatePickerDialog(
                                            onDismissRequest = { showDatePicker = false },
                                            confirmButton = {
                                                TextButton(
                                                    onClick = {
                                                        datePickerState.selectedDateMillis?.let { millis ->
                                                            startDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(millis))
                                                        }
                                                        showDatePicker = false
                                                    }
                                                ) {
                                                    Text(if (isArabic) "موافق" else "OK")
                                                }
                                            },
                                            dismissButton = {
                                                TextButton(onClick = { showDatePicker = false }) {
                                                    Text(if (isArabic) "إلغاء" else "Cancel")
                                                }
                                            }
                                        ) {
                                            DatePicker(state = datePickerState)
                                        }
                                    }

                                    // Days Stepper input
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (isArabic) "مدة الإجازة (بالأيام):" else "Duration of Leave (Days):",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Minus Button
                                            IconButton(
                                                onClick = { if (daysCount > 1) daysCount-- },
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                                    .testTag("leave_days_minus_btn")
                                            ) {
                                                Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }

                                            // Count text display
                                            Text(
                                                text = daysCount.toString(),
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Black,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 24.dp)
                                            )

                                            // Plus Button
                                            IconButton(
                                                onClick = { daysCount++ },
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                                    .testTag("leave_days_plus_btn")
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = "Increase", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }

                                        // Quick Presets
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            listOf(3, 5, 7, 14).forEach { count ->
                                                val isSelected = daysCount == count
                                                val presetLabel = when (count) {
                                                    3 -> if (isArabic) "3 أيام" else "3 Days"
                                                    5 -> if (isArabic) "5 أيام" else "5 Days"
                                                    7 -> if (isArabic) "أسبوع" else "1 Week"
                                                    else -> if (isArabic) "أسبوعين" else "2 Weeks"
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                                        .clickable { daysCount = count }
                                                        .padding(vertical = 6.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = presetLabel,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Dynamic End Date banner (Live interactive review logic)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
                                            .border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .padding(12.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Default.Info, 
                                                contentDescription = null, 
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = if (isArabic) 
                                                    "ستنتهي إجازتك في تاريخ: $computedEndDate ($daysCount يوم)" 
                                                    else "Your leave will end on: $computedEndDate ($daysCount days)",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                lineHeight = 14.sp
                                            )
                                        }
                                    }

                                    // Reason detailed field
                                    OutlinedTextField(
                                        value = reasonText,
                                        onValueChange = { reasonText = it },
                                        placeholder = { Text(if (isArabic) "اكتب سبب طلب الإجازة هنا..." else "Describe the reason for leave...") },
                                        label = { Text(if (isArabic) "سبب الإجازة" else "Reason for Leave") },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp)
                                            .testTag("leave_reason_input"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary
                                        ),
                                        maxLines = 4
                                    )

                                    // Action buttons (Cancel / Submit)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { activeTab = "history" },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(if (isArabic) "إلغاء" else "Cancel")
                                        }

                                        Button(
                                            onClick = {
                                                if (employeeUser != null) {
                                                    viewModel.submitLeave(
                                                        employeeUser!!,
                                                        leaveTypeAr,
                                                        leaveTypeEn,
                                                        startDate,
                                                        computedEndDate,
                                                        daysCount,
                                                        reasonText
                                                    )
                                                    // Reset states & swap back to history tab instantly to view status
                                                    reasonText = ""
                                                    activeTab = "history"
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1.5f)
                                                .testTag("leave_submit_form_btn"),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Text(if (isArabic) "إرسال طلب الإجازة" else "Send Request", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Header title or Filter options (History Screen / Managers List view)
                if (role != "Employee" || activeTab == "history") {
                    item {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (role == "Employee") {
                                    if (isArabic) "سجل طلبات الإجازة السابقة" else "Your Requests History"
                                } else {
                                    if (isArabic) "طلبات الإجازة الواردة للمراجعة" else "Incoming Requests for Review"
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onBackground
                            )

                            // Horizontally Scrollable Status filter chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf("All", "Pending", "Approved", "Rejected").forEach { filterKey ->
                                    val isSelected = selectedStatusFilter == filterKey
                                    val chipLabel = when (filterKey) {
                                        "Pending" -> if (isArabic) "قيد المراجعة" else "Under Review"
                                        "Approved" -> if (isArabic) "مقبول" else "Approved"
                                        "Rejected" -> if (isArabic) "مرفوض" else "Rejected"
                                        else -> if (isArabic) "الكل" else "All"
                                    }
                                    
                                    val chipColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    }

                                    val textColor = if (isSelected) {
                                        Color.White
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(chipColor)
                                            .clickable { selectedStatusFilter = filterKey }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("leave_filter_chip_$filterKey"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = chipLabel,
                                            color = textColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Leave requests lists
                    if (displayRequests.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(36.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Inbox, 
                                            contentDescription = null, 
                                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Text(
                                            text = if (isArabic) "لا توجد طلبات تطابق التصنيف المحدد" else "No matching requests found",
                                            color = MaterialTheme.colorScheme.outline,
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(displayRequests) { req ->
                            LeaveRequestItemCard(
                                request = req,
                                isArabic = isArabic,
                                userRole = role,
                                onClick = {
                                    if ((role == "Admin" || role == "HR") && req.status == "Pending") {
                                        selectedLeaveToProcess = req
                                        managerComment = ""
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Process Leave Request Dialog for Administrators / HR Managers
    selectedLeaveToProcess?.let { req ->
        AlertDialog(
            onDismissRequest = { selectedLeaveToProcess = null },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("admin_review_leave_dialog")
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "مراجعة ومعالجة الإجازة" else "Process Leave Request",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )

                        IconButton(onClick = { selectedLeaveToProcess = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))

                    // Employee Profile Box
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (if (isArabic) req.employeeNameAr else req.employeeNameEn).take(1).uppercase(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Column {
                            Text(
                                text = if (isArabic) req.employeeNameAr else req.employeeNameEn,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Code: ${req.employeeCode}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Leave Details List
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Type
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isArabic) "نوع الإجازة:" else "Leave Type:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isArabic) req.leaveTypeAr else req.leaveTypeEn,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Dates
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isArabic) "التاريخ والمدة:" else "Duration:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${req.startDate} ${if (isArabic) "إلى" else "to"} ${req.endDate} (${req.daysCount} ${if (isArabic) "يوم" else "Days"})",
                                fontSize = 11.sp
                            )
                        }

                        // Reason
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = 4.dp)) {
                            Text(
                                text = if (isArabic) "سبب الإجازة بالتفصيل:" else "Leave Reason:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = req.reason,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Input for Notes / Comments
                    OutlinedTextField(
                        value = managerComment,
                        onValueChange = { managerComment = it },
                        placeholder = { Text(if (isArabic) "اكتب ملاحظات الإدارة أو سبب الرفض/القبول..." else "Write approval/rejection notes...") },
                        label = { Text(if (isArabic) "ملاحظات الإدارة" else "Manager Notes") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_review_comment_input"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    // Buttons (Approve / Reject)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Reject Button
                        Button(
                            onClick = {
                                viewModel.approveRejectLeave(req, approved = false, comment = managerComment)
                                selectedLeaveToProcess = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_reject_leave_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(if (isArabic) "رفض" else "Reject", fontWeight = FontWeight.Bold)
                            }
                        }

                        // Approve Button
                        Button(
                            onClick = {
                                viewModel.approveRejectLeave(req, approved = true, comment = managerComment)
                                selectedLeaveToProcess = null
                            },
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("admin_approve_leave_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF10B981) // High contrast emerald green
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(if (isArabic) "اعتماد وموافقة" else "Approve", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LeaveRequestItemCard(
    request: LeaveRequest,
    isArabic: Boolean,
    userRole: String,
    onClick: () -> Unit
) {
    val isPending = request.status == "Pending"
    val isApproved = request.status == "Approved"

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("leave_item_card_${request.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header: Name & Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) request.employeeNameAr else request.employeeNameEn,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${request.employeeCode} • ${if (isArabic) request.leaveTypeAr else request.leaveTypeEn}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Dynamic Status Badge with Icons
                val statusContainerColor = when (request.status) {
                    "Pending" -> Color(0xFFF59E0B).copy(alpha = 0.12f)
                    "Approved" -> Color(0xFF10B981).copy(alpha = 0.12f)
                    else -> Color(0xFFEF4444).copy(alpha = 0.12f)
                }

                val statusTextColor = when (request.status) {
                    "Pending" -> Color(0xFFD97706)
                    "Approved" -> Color(0xFF059669)
                    else -> Color(0xFFDC2626)
                }

                val statusIcon = when (request.status) {
                    "Pending" -> Icons.Default.Pending
                    "Approved" -> Icons.Default.CheckCircle
                    else -> Icons.Default.Cancel
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(statusContainerColor)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            statusIcon, 
                            contentDescription = null, 
                            tint = statusTextColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = when (request.status) {
                                "Pending" -> if (isArabic) "قيد المراجعة" else "Pending"
                                "Approved" -> if (isArabic) "مقبول" else "Approved"
                                else -> if (isArabic) "مرفوض" else "Rejected"
                            },
                            color = statusTextColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.05f))

            // Timings info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp), 
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.DateRange, 
                            contentDescription = null, 
                            modifier = Modifier.size(11.dp), 
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                        Text(
                            text = "${if (isArabic) "تاريخ البدء:" else "Starts:"} ${request.startDate}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp), 
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.DateRange, 
                            contentDescription = null, 
                            modifier = Modifier.size(11.dp), 
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                        Text(
                            text = "${if (isArabic) "تاريخ الانتهاء:" else "Ends:"} ${request.endDate}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Days Counter Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${request.daysCount} ${if (isArabic) "يوم" else "Days"}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Reason Text
            if (request.reason.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "${if (isArabic) "السبب:" else "Reason:"}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = request.reason,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Manager Response Notes
            request.managerComment?.let { comment ->
                if (comment.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .padding(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Default.Notes, 
                                contentDescription = null, 
                                modifier = Modifier.size(12.dp), 
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = if (isArabic) "ملاحظات المسؤول المالي/الإداري:" else "Management Response:",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = comment,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Prompt manager to review if the request status is "Pending"
            if ((userRole == "Admin" || userRole == "HR") && isPending) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "انقر لمراجعة ومعالجة الإجازة ➔" else "Click to process request ➔",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Calculates end date by adding the duration of days to the start date
 */
private fun calculateEndDate(startDateStr: String, days: Int): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = sdf.parse(startDateStr) ?: Date()
        val calendar = Calendar.getInstance()
        calendar.time = date
        // Leave ending date should cover the days count (starts on startDateStr, covers 'days' amount of calendar days)
        calendar.add(Calendar.DAY_OF_YEAR, days - 1)
        sdf.format(calendar.time)
    } catch (e: Exception) {
        startDateStr
    }
}
