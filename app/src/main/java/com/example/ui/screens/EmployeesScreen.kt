package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Employee
import com.example.ui.TranslationHelper
import com.example.ui.viewmodel.HRViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeesScreen(viewModel: HRViewModel) {
    val isArabic by viewModel.currentLanguage.collectAsState()
    val userRole by viewModel.currentUserRole.collectAsState()
    val employeesList by viewModel.employees.collectAsState()

    val activeAndApprovedEmployees = remember(employeesList) {
        employeesList.filter { it.status != "PendingApproval" && it.status != "Rejected" }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedDeptFilter by remember { mutableStateOf("All") }
    var selectedBranchFilter by remember { mutableStateOf("All") }
    var selectedRoleFilter by remember { mutableStateOf("All") }
    var filtersExpanded by remember { mutableStateOf(false) }

    var selectedEmployeeForDetail by remember { mutableStateOf<Employee?>(null) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingEmployee by remember { mutableStateOf<Employee?>(null) }
    var showPrintCardDialog by remember { mutableStateOf<Employee?>(null) }

    // Filtered list
    val filteredEmployees = activeAndApprovedEmployees.filter { emp ->
        val matchesQuery = if (isArabic) {
            emp.nameAr.contains(searchQuery, ignoreCase = true) || 
            emp.employeeCode.contains(searchQuery, ignoreCase = true) ||
            emp.departmentAr.contains(searchQuery, ignoreCase = true) ||
            emp.jobTitleAr.contains(searchQuery, ignoreCase = true) ||
            emp.email.contains(searchQuery, ignoreCase = true) ||
            emp.phone.contains(searchQuery, ignoreCase = true)
        } else {
            emp.nameEn.contains(searchQuery, ignoreCase = true) || 
            emp.employeeCode.contains(searchQuery, ignoreCase = true) ||
            emp.departmentEn.contains(searchQuery, ignoreCase = true) ||
            emp.jobTitleEn.contains(searchQuery, ignoreCase = true) ||
            emp.email.contains(searchQuery, ignoreCase = true) ||
            emp.phone.contains(searchQuery, ignoreCase = true)
        }
        val matchesDept = selectedDeptFilter == "All" || emp.departmentAr == selectedDeptFilter || emp.departmentEn == selectedDeptFilter
        val matchesBranch = selectedBranchFilter == "All" || emp.branchAr == selectedBranchFilter || emp.branchEn == selectedBranchFilter
        val matchesRole = selectedRoleFilter == "All" || emp.jobTitleAr == selectedRoleFilter || emp.jobTitleEn == selectedRoleFilter
        
        matchesQuery && matchesDept && matchesBranch && matchesRole
    }

    Scaffold(
        floatingActionButton = {
            if (userRole == "Admin" || userRole == "HR") {
                FloatingActionButton(
                    onClick = {
                        editingEmployee = null
                        showAddEditDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_employee_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val activeFiltersCount = (if (selectedDeptFilter != "All") 1 else 0) +
                                     (if (selectedBranchFilter != "All") 1 else 0) +
                                     (if (selectedRoleFilter != "All") 1 else 0)

            // Search Bar & Filter Toggle Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(TranslationHelper.get("search_placeholder", isArabic)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("employee_search_bar")
                )

                // Advanced filters toggle button with active badge
                Box(contentAlignment = Alignment.TopEnd) {
                    IconButton(
                        onClick = { filtersExpanded = !filtersExpanded },
                        modifier = Modifier
                            .size(52.dp)
                            .background(
                                if (filtersExpanded || activeFiltersCount > 0) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = if (filtersExpanded || activeFiltersCount > 0) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .testTag("filter_toggle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Toggle Filters",
                            tint = if (filtersExpanded || activeFiltersCount > 0) MaterialTheme.colorScheme.primary
                                   else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (activeFiltersCount > 0) {
                        Box(
                            modifier = Modifier
                                .offset(x = 2.dp, y = (-2).dp)
                                .size(18.dp)
                                .background(MaterialTheme.colorScheme.error, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeFiltersCount.toString(),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Quick Department Directory Filters
            val departments = remember(activeAndApprovedEmployees, isArabic) {
                listOf("All") + activeAndApprovedEmployees.map { if (isArabic) it.departmentAr else it.departmentEn }.distinct()
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(departments) { dept ->
                    val isSelected = if (dept == "All") {
                        selectedDeptFilter == "All"
                    } else {
                        selectedDeptFilter == dept || 
                        activeAndApprovedEmployees.any { (if (isArabic) it.departmentAr else it.departmentEn) == dept && (it.departmentAr == selectedDeptFilter || it.departmentEn == selectedDeptFilter) }
                    }

                    val containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(containerColor)
                            .then(
                                if (!isSelected) Modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                else Modifier
                            )
                            .clickable {
                                selectedDeptFilter = if (dept == "All") "All" else dept
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("quick_dept_filter_$dept"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (dept == "All") Icons.Default.AllInbox else Icons.Default.CorporateFare,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (dept == "All") (if (isArabic) "كل الأقسام" else "All Departments") else dept,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = contentColor
                            )
                        }
                    }
                }
            }

            // Expandable Advanced Filters Panel
            AnimatedVisibility(
                visible = filtersExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = TranslationHelper.get("advanced_filters", isArabic),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (activeFiltersCount > 0) {
                                Text(
                                    text = TranslationHelper.get("clear_filters", isArabic),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clickable {
                                            selectedDeptFilter = "All"
                                            selectedBranchFilter = "All"
                                            selectedRoleFilter = "All"
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                        .testTag("clear_filters_btn")
                                )
                            }
                        }

                        // Row of 3 dropdown filters
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Dept filter dropdown
                            Box(modifier = Modifier.weight(1f)) {
                                var deptMenuExpanded by remember { mutableStateOf(false) }
                                FilterSelectButton(
                                    label = (if (selectedDeptFilter == "All") (if (isArabic) "القسم: الكل" else "Dept: All") else selectedDeptFilter),
                                    icon = Icons.Default.Group,
                                    onClick = { deptMenuExpanded = true },
                                    modifier = Modifier.testTag("dept_filter_btn")
                                )
                                DropdownMenu(
                                    expanded = deptMenuExpanded,
                                    onDismissRequest = { deptMenuExpanded = false }
                                ) {
                                    val depts = listOf("All") + activeAndApprovedEmployees.map { if (isArabic) it.departmentAr else it.departmentEn }.distinct()
                                    depts.forEach { d ->
                                        DropdownMenuItem(
                                            text = { Text(if (d == "All") (if (isArabic) "الكل" else "All") else d, fontSize = 12.sp) },
                                            onClick = {
                                                selectedDeptFilter = d
                                                deptMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Branch filter dropdown
                            Box(modifier = Modifier.weight(1f)) {
                                var branchMenuExpanded by remember { mutableStateOf(false) }
                                FilterSelectButton(
                                    label = (if (selectedBranchFilter == "All") (if (isArabic) "الفرع: الكل" else "Branch: All") else selectedBranchFilter),
                                    icon = Icons.Default.CorporateFare,
                                    onClick = { branchMenuExpanded = true },
                                    modifier = Modifier.testTag("branch_filter_btn")
                                )
                                DropdownMenu(
                                    expanded = branchMenuExpanded,
                                    onDismissRequest = { branchMenuExpanded = false }
                                ) {
                                    val branches = listOf("All") + activeAndApprovedEmployees.map { if (isArabic) it.branchAr else it.branchEn }.distinct()
                                    branches.forEach { b ->
                                        DropdownMenuItem(
                                            text = { Text(if (b == "All") (if (isArabic) "الكل" else "All") else b, fontSize = 12.sp) },
                                            onClick = {
                                                selectedBranchFilter = b
                                                branchMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Role filter dropdown
                            Box(modifier = Modifier.weight(1f)) {
                                var roleMenuExpanded by remember { mutableStateOf(false) }
                                FilterSelectButton(
                                    label = (if (selectedRoleFilter == "All") (if (isArabic) "الوظيفة: الكل" else "Role: All") else selectedRoleFilter),
                                    icon = Icons.Default.Badge,
                                    onClick = { roleMenuExpanded = true },
                                    modifier = Modifier.testTag("role_filter_btn")
                                )
                                DropdownMenu(
                                    expanded = roleMenuExpanded,
                                    onDismissRequest = { roleMenuExpanded = false }
                                ) {
                                    val roles = listOf("All") + activeAndApprovedEmployees.map { if (isArabic) it.jobTitleAr else it.jobTitleEn }.distinct()
                                    roles.forEach { r ->
                                        DropdownMenuItem(
                                            text = { Text(if (r == "All") (if (isArabic) "الكل" else "All") else r, fontSize = 12.sp) },
                                            onClick = {
                                                selectedRoleFilter = r
                                                roleMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Employees List
            if (filteredEmployees.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.SearchOff, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.outline)
                        Text(
                            text = if (isArabic) "لا يوجد موظفون يطابقون خيارات البحث" else "No employees match your filter options",
                            color = MaterialTheme.colorScheme.outline,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filteredEmployees) { emp ->
                        EmployeeItemCard(
                            employee = emp,
                            isArabic = isArabic,
                            onClick = { selectedEmployeeForDetail = emp }
                        )
                    }
                }
            }
        }
    }

    // Detail Profile Dialog
    selectedEmployeeForDetail?.let { emp ->
        EmployeeDetailDialog(
            employee = emp,
            isArabic = isArabic,
            userRole = userRole,
            onDismiss = { selectedEmployeeForDetail = null },
            onEdit = {
                selectedEmployeeForDetail = null
                editingEmployee = emp
                showAddEditDialog = true
            },
            onDelete = {
                viewModel.deleteEmployee(emp)
                selectedEmployeeForDetail = null
            },
            onPrintCard = {
                showPrintCardDialog = emp
            }
        )
    }

    // Print Badge Card Simulation Dialog
    showPrintCardDialog?.let { emp ->
        PrintCardDialog(
            employee = emp,
            isArabic = isArabic,
            onDismiss = { showPrintCardDialog = null }
        )
    }

    // Add or Edit Employee Dialog
    if (showAddEditDialog) {
        AddEditEmployeeDialog(
            employee = editingEmployee,
            isArabic = isArabic,
            onDismiss = { showAddEditDialog = false },
            onConfirm = { code, nameAr, nameEn, natId, deptAr, deptEn, jobAr, jobEn, branchAr, branchEn, manager, email, phone, addr, salary, allowances, bdate, hdate, status, qual, skills ->
                if (editingEmployee == null) {
                    viewModel.createEmployee(
                        code, nameAr, nameEn, natId, deptAr, deptEn, jobAr, jobEn, branchAr, branchEn, manager, email, phone, addr, salary, allowances, bdate, hdate, status, qual, skills
                    )
                } else {
                    val updated = editingEmployee!!.copy(
                        employeeCode = code,
                        nameAr = nameAr,
                        nameEn = nameEn,
                        nationalId = natId,
                        departmentAr = deptAr,
                        departmentEn = deptEn,
                        jobTitleAr = jobAr,
                        jobTitleEn = jobEn,
                        branchAr = branchAr,
                        branchEn = branchEn,
                        managerName = manager,
                        email = email,
                        phone = phone,
                        address = addr,
                        basicSalary = salary,
                        allowances = allowances,
                        birthDate = bdate,
                        hireDate = hdate,
                        status = status,
                        qualification = qual,
                        skills = skills
                    )
                    viewModel.updateEmployeeDetails(updated)
                }
                showAddEditDialog = false
            }
        )
    }
}

@Composable
fun EmployeeItemCard(
    employee: Employee,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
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
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circle Avatar
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = (if (isArabic) employee.nameAr else employee.nameEn).take(1).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isArabic) employee.nameAr else employee.nameEn,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${if (isArabic) employee.jobTitleAr else employee.jobTitleEn} • ${employee.employeeCode}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = if (isArabic) employee.departmentAr else employee.departmentEn,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Directory Contact Information Row with Dial/Email actions
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Quick Call dialer action
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.06f))
                            .clickable {
                                try {
                                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${employee.phone}"))
                                    context.startActivity(dialIntent)
                                } catch (e: Exception) {
                                    // Fallback
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "Call",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = employee.phone,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Quick Email compose action
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.06f))
                            .clickable {
                                try {
                                    val emailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${employee.email}"))
                                    context.startActivity(emailIntent)
                                } catch (e: Exception) {
                                    // Fallback
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = "Email",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = employee.email,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Status Badge
            val isActive = employee.status == "Active"
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (isActive) Color(0xFF10B981).copy(alpha = 0.12f)
                        else Color(0xFFF59E0B).copy(alpha = 0.12f)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isActive) {
                        if (isArabic) "نشط" else "Active"
                    } else {
                        if (isArabic) "معلق" else "Suspended"
                    },
                    color = if (isActive) Color(0xFF10B981) else Color(0xFFF59E0B),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeDetailDialog(
    employee: Employee,
    isArabic: Boolean,
    userRole: String,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPrintCard: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header profile card
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (if (isArabic) employee.nameAr else employee.nameEn).take(1).uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) employee.nameAr else employee.nameEn,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${TranslationHelper.get("employee_id", isArabic)} ${employee.employeeCode}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = null)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                // Metadata list
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DetailRow(TranslationHelper.get("national_id", isArabic), employee.nationalId)
                    DetailRow(TranslationHelper.get("department", isArabic), if (isArabic) employee.departmentAr else employee.departmentEn)
                    DetailRow(TranslationHelper.get("job_title", isArabic), if (isArabic) employee.jobTitleAr else employee.jobTitleEn)
                    DetailRow(TranslationHelper.get("branch", isArabic), if (isArabic) employee.branchAr else employee.branchEn)
                    DetailRow(TranslationHelper.get("manager", isArabic), employee.managerName)
                    DetailRow(TranslationHelper.get("email", isArabic), employee.email)
                    DetailRow(TranslationHelper.get("phone", isArabic), employee.phone)
                    DetailRow(TranslationHelper.get("address", isArabic), employee.address)
                    DetailRow(TranslationHelper.get("basic_salary", isArabic), "${employee.basicSalary} SAR")
                    DetailRow(TranslationHelper.get("allowances", isArabic), "${employee.allowances} SAR")
                    DetailRow(TranslationHelper.get("birth_date", isArabic), employee.birthDate)
                    DetailRow(TranslationHelper.get("hire_date", isArabic), employee.hireDate)
                    DetailRow(TranslationHelper.get("qualification", isArabic), employee.qualification)
                    DetailRow(TranslationHelper.get("skills", isArabic), employee.skills)
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Printable Card Trigger Button
                Button(
                    onClick = {
                        onDismiss()
                        onPrintCard()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.QrCode, contentDescription = null)
                        Text(TranslationHelper.get("print_card", isArabic), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Edit/Delete for Admin/HR only
                if (userRole == "Admin" || userRole == "HR") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onEdit,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isArabic) "تعديل" else "Edit", fontSize = 12.sp)
                        }

                        Button(
                            onClick = onDelete,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isArabic) "حذف" else "Delete", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(100.dp))
        Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrintCardDialog(
    employee: Employee,
    isArabic: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth().padding(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text(
                    text = if (isArabic) "بطاقة عمل الموظف المعتمدة" else "Official Employee ID Card",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // ID Card Design Layer
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF0F172A) // Dark Slate Brand
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Logo Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0EA5E9)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.CorporateFare, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                                Text("NEXORA HR", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("OFFICIAL ID", color = Color(0xFF0EA5E9), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }

                        // Picture Frame
                        Box(
                            modifier = Modifier
                                .size(90.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(width = 2.dp, color = Color(0xFF0EA5E9), shape = CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (if (isArabic) employee.nameAr else employee.nameEn).take(1).uppercase(),
                                color = Color.White,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Text details
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isArabic) employee.nameAr else employee.nameEn,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = if (isArabic) employee.jobTitleAr else employee.jobTitleEn,
                                color = Color(0xFF38BDF8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "Code: ${employee.employeeCode}",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 10.sp
                            )
                        }

                        // Simulated QR Code vector drawing
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .background(Color.White, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val size = size.width
                                val step = size / 5f
                                
                                // Simple mock QR patterns
                                for (i in 0..4) {
                                    for (j in 0..4) {
                                        if ((i + j) % 2 == 0) {
                                            drawRect(
                                                color = Color.Black,
                                                topLeft = Offset(i * step, j * step),
                                                size = androidx.compose.ui.geometry.Size(step * 0.8f, step * 0.8f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Nexora MS Security Standard 2026",
                            color = Color.White.copy(alpha = 0.3f),
                            fontSize = 8.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Print Trigger
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isArabic) "إرسال إلى طابعة البطاقات" else "Print to Card Printer", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditEmployeeDialog(
    employee: Employee?,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        code: String, nameAr: String, nameEn: String, natId: String,
        deptAr: String, deptEn: String, jobAr: String, jobEn: String,
        branchAr: String, branchEn: String, manager: String,
        email: String, phone: String, address: String,
        basicSalary: Double, allowances: Double, birthDate: String,
        hireDate: String, status: String, qualification: String, skills: String
    ) -> Unit
) {
    var code by remember { mutableStateOf(employee?.employeeCode ?: "NX-") }
    var nameAr by remember { mutableStateOf(employee?.nameAr ?: "") }
    var nameEn by remember { mutableStateOf(employee?.nameEn ?: "") }
    var nationalId by remember { mutableStateOf(employee?.nationalId ?: "") }
    var deptAr by remember { mutableStateOf(employee?.departmentAr ?: "تقنية المعلومات") }
    var deptEn by remember { mutableStateOf(employee?.departmentEn ?: "Information Technology") }
    var jobAr by remember { mutableStateOf(employee?.jobTitleAr ?: "") }
    var jobEn by remember { mutableStateOf(employee?.jobTitleEn ?: "") }
    var branchAr by remember { mutableStateOf(employee?.branchAr ?: "الفرع الرئيسي - الرياض") }
    var branchEn by remember { mutableStateOf(employee?.branchEn ?: "Main Branch - Riyadh") }
    var manager by remember { mutableStateOf(employee?.managerName ?: "أحمد محمد العتيبي") }
    var email by remember { mutableStateOf(employee?.email ?: "") }
    var phone by remember { mutableStateOf(employee?.phone ?: "") }
    var address by remember { mutableStateOf(employee?.address ?: "") }
    var basicSalary by remember { mutableStateOf(employee?.basicSalary?.toString() ?: "10000") }
    var allowances by remember { mutableStateOf(employee?.allowances?.toString() ?: "1500") }
    var birthDate by remember { mutableStateOf(employee?.birthDate ?: "1995-01-01") }
    var hireDate by remember { mutableStateOf(employee?.hireDate ?: "2026-01-01") }
    var status by remember { mutableStateOf(employee?.status ?: "Active") }
    var qual by remember { mutableStateOf(employee?.qualification ?: "بكالوريوس هندسة حاسب") }
    var skills by remember { mutableStateOf(employee?.skills ?: "Kotlin, Android, Git") }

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
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (employee == null) {
                        TranslationHelper.get("add_employee", isArabic)
                    } else {
                        TranslationHelper.get("edit_employee", isArabic)
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text(if (isArabic) "الكود الوظيفي" else "Employee Code") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text(if (isArabic) "الاسم الكامل (عربي)" else "Full Name (Arabic)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(if (isArabic) "الاسم الكامل (إنجليزي)" else "Full Name (English)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nationalId, onValueChange = { nationalId = it }, label = { Text(if (isArabic) "الرقم القومي" else "National ID") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = deptAr, onValueChange = { deptAr = it }, label = { Text(if (isArabic) "القسم (عربي)" else "Department (Arabic)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = deptEn, onValueChange = { deptEn = it }, label = { Text(if (isArabic) "القسم (إنجليزي)" else "Department (English)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = jobAr, onValueChange = { jobAr = it }, label = { Text(if (isArabic) "المسمى الوظيفي (عربي)" else "Job Title (Arabic)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = jobEn, onValueChange = { jobEn = it }, label = { Text(if (isArabic) "المسمى الوظيفي (إنجليزي)" else "Job Title (English)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = branchAr, onValueChange = { branchAr = it }, label = { Text(if (isArabic) "الفرع (عربي)" else "Branch (Arabic)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = branchEn, onValueChange = { branchEn = it }, label = { Text(if (isArabic) "الفرع (إنجليزي)" else "Branch (English)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = manager, onValueChange = { manager = it }, label = { Text(if (isArabic) "المدير المباشر" else "Direct Manager") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = basicSalary, onValueChange = { basicSalary = it }, label = { Text(if (isArabic) "الراتب الأساسي" else "Basic Salary") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = allowances, onValueChange = { allowances = it }, label = { Text(if (isArabic) "البدلات" else "Allowances") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = birthDate, onValueChange = { birthDate = it }, label = { Text(if (isArabic) "تاريخ الميلاد (YYYY-MM-DD)" else "Birth Date") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hireDate, onValueChange = { hireDate = it }, label = { Text(if (isArabic) "تاريخ التعيين (YYYY-MM-DD)" else "Hire Date") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = qual, onValueChange = { qual = it }, label = { Text(if (isArabic) "المؤهل الدراسي" else "Qualification") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = skills, onValueChange = { skills = it }, label = { Text(if (isArabic) "المهارات (مفصولة بفاصلة)" else "Skills (comma separated)") }, modifier = Modifier.fillMaxWidth())

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(TranslationHelper.get("cancel", isArabic))
                    }

                    Button(
                        onClick = {
                            val sal = basicSalary.toDoubleOrNull() ?: 10000.0
                            val allow = allowances.toDoubleOrNull() ?: 1500.0
                            onConfirm(
                                code, nameAr, nameEn, nationalId, deptAr, deptEn, jobAr, jobEn, branchAr, branchEn, manager, email, phone, address, sal, allow, birthDate, hireDate, status, qual, skills
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(TranslationHelper.get("save_changes", isArabic))
                    }
                }
            }
        }
    }
}

@Composable
fun FilterSelectButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
                shape = RoundedCornerShape(10.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
