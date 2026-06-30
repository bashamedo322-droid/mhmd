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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Payroll
import com.example.ui.TranslationHelper
import com.example.ui.viewmodel.HRViewModel
import com.example.ui.DocumentExporter
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.widget.Toast

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayrollScreen(viewModel: HRViewModel) {
    val context = LocalContext.current
    val isArabic by viewModel.currentLanguage.collectAsState()
    val role by viewModel.currentUserRole.collectAsState()
    val employeeUser by viewModel.currentEmployeeUser.collectAsState()
    val allPayrolls by viewModel.payrolls.collectAsState()

    var selectedPayrollToView by remember { mutableStateOf<Payroll?>(null) }
    var selectedMonthYear by remember { mutableStateOf("2026-06") }
    var showSuccessExportDialog by remember { mutableStateOf(false) }
    var exportedUri by remember { mutableStateOf<android.net.Uri?>(null) }

    // Navigation and interactive states for Salary Calculator
    var activeTab by remember { mutableStateOf(0) } // 0: Payslips/Records, 1: Interactive Calculator
    var baseSalaryInput by remember { mutableStateOf("10000") }
    var bonusesInput by remember { mutableStateOf("1500") }
    var deductionsInput by remember { mutableStateOf("500") }
    var applyGosi by remember { mutableStateOf(true) }
    var applyTax by remember { mutableStateOf(false) }

    // Computed list
    val displayPayrolls = if (role == "Employee" && employeeUser != null) {
        allPayrolls.filter { it.employeeId == employeeUser!!.id }
    } else {
        allPayrolls
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Tab Selector Row
        item {
            TabRow(
                selectedTabIndex = activeTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(12.dp)),
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                indicator = {}
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isArabic) "مسيرات الرواتب" else "Payslips",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.6.dp))
                            Text(
                                text = TranslationHelper.get("salary_calculator", isArabic),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (activeTab == 0) {
            // Administration bar to generate payroll
            if (role == "Admin" || role == "HR") {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = TranslationHelper.get("select_month", isArabic),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                var dropdownExpanded by remember { mutableStateOf(false) }
                                Box(modifier = Modifier.weight(1f)) {
                                    Button(
                                        onClick = { dropdownExpanded = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.surface
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(selectedMonthYear, color = MaterialTheme.colorScheme.onSurface)
                                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = dropdownExpanded,
                                        onDismissRequest = { dropdownExpanded = false }
                                    ) {
                                        listOf("2026-06", "2026-07", "2026-08").forEach { m ->
                                            DropdownMenuItem(
                                                text = { Text(m) },
                                                onClick = {
                                                    selectedMonthYear = m
                                                    dropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = { viewModel.generatePayrolls(selectedMonthYear) },
                                    modifier = Modifier
                                        .weight(1.5f)
                                        .testTag("generate_payroll_btn"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.SettingsSuggest, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isArabic) "توليد الرواتب" else "Generate",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Title
            item {
                Text(
                    text = TranslationHelper.get("payroll_title", isArabic),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Payroll Cards List
            if (displayPayrolls.isEmpty()) {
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
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isArabic) "لا توجد مسيرات رواتب مسجلة لهذا الشهر" else "No payroll records generated yet",
                                color = MaterialTheme.colorScheme.outline,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                items(displayPayrolls) { p ->
                    PayrollItemCard(
                        payroll = p,
                        isArabic = isArabic,
                        onClick = { selectedPayrollToView = p }
                    )
                }
            }
        } else {
            // Salary Calculator Content Tab
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Header info
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Calculate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = TranslationHelper.get("salary_calculator", isArabic),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isArabic) "حساب تقديري لصافي مستحقاتك مع المزايا والاستقطاعات" else "Estimate net take-home salary with custom breakdowns",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Preset Buttons
                        Text(
                            text = if (isArabic) "نماذج وقوالب رواتب سريعة:" else "Quick Salary Profiles & Presets:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AssistChip(
                                onClick = {
                                    baseSalaryInput = "4500"
                                    bonusesInput = "800"
                                    deductionsInput = "150"
                                    applyGosi = true
                                    applyTax = false
                                },
                                label = { Text(if (isArabic) "مبتدئ (4.5K)" else "Junior (4.5K)", fontSize = 10.sp) },
                                leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(12.dp)) },
                                shape = RoundedCornerShape(8.dp)
                            )
                            AssistChip(
                                onClick = {
                                    baseSalaryInput = "10500"
                                    bonusesInput = "1800"
                                    deductionsInput = "300"
                                    applyGosi = true
                                    applyTax = false
                                },
                                label = { Text(if (isArabic) "متوسط (10.5K)" else "Mid (10.5K)", fontSize = 10.sp) },
                                leadingIcon = { Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(12.dp)) },
                                shape = RoundedCornerShape(8.dp)
                            )
                            AssistChip(
                                onClick = {
                                    baseSalaryInput = "22000"
                                    bonusesInput = "3500"
                                    deductionsInput = "500"
                                    applyGosi = true
                                    applyTax = true
                                },
                                label = { Text(if (isArabic) "متقدم (22K)" else "Senior (22K)", fontSize = 10.sp) },
                                leadingIcon = { Icon(Icons.Default.Stars, contentDescription = null, modifier = Modifier.size(12.dp)) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                        // Sliders and manual text fields
                        SliderWithInput(
                            label = TranslationHelper.get("basic_salary_input", isArabic),
                            value = baseSalaryInput,
                            onValueChange = { baseSalaryInput = it },
                            valueRange = 1000f..50000f,
                            isArabic = isArabic
                        )

                        SliderWithInput(
                            label = TranslationHelper.get("bonuses_input", isArabic),
                            value = bonusesInput,
                            onValueChange = { bonusesInput = it },
                            valueRange = 0f..20000f,
                            isArabic = isArabic
                        )

                        SliderWithInput(
                            label = TranslationHelper.get("deductions_input", isArabic),
                            value = deductionsInput,
                            onValueChange = { deductionsInput = it },
                            valueRange = 0f..10000f,
                            isArabic = isArabic
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                        // Additional Checklist options (GOSI / Tax)
                        Text(
                            text = if (isArabic) "الاستقطاعات القانونية والضرائب الشائعة:" else "Legal Deductions & Common Tax Offsets:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { applyGosi = !applyGosi }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = applyGosi,
                                onCheckedChange = { applyGosi = it }
                            )
                            Column {
                                Text(
                                    text = TranslationHelper.get("apply_gosi", isArabic),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isArabic) "اشتراك التأمينات للموظف السعودي (9.75% من الأساسي)" else "Saudi GOSI employee pension deduction (9.75% of Base)",
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { applyTax = !applyTax }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = applyTax,
                                onCheckedChange = { applyTax = it }
                            )
                            Column {
                                Text(
                                    text = TranslationHelper.get("apply_tax", isArabic),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isArabic) "اقتطاع اختياري مخصص للمكوس أو الضريبة الإضافية (5.0%)" else "Generic secondary income withholding or extra offset (5.0%)",
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Reset button
                        OutlinedButton(
                            onClick = {
                                baseSalaryInput = "10000"
                                bonusesInput = "1500"
                                deductionsInput = "500"
                                applyGosi = true
                                applyTax = false
                            },
                            modifier = Modifier.align(Alignment.End),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isArabic) "إعادة تعيين" else "Reset Values", fontSize = 11.sp)
                        }
                    }
                }
            }

            // Calculation and Table Visualization Card
            item {
                val baseSalary = baseSalaryInput.toDoubleOrNull() ?: 0.0
                val bonuses = bonusesInput.toDoubleOrNull() ?: 0.0
                val deductions = deductionsInput.toDoubleOrNull() ?: 0.0
                
                val gosiAmount = if (applyGosi) (baseSalary * 0.0975) else 0.0
                val taxAmount = if (applyTax) ((baseSalary + bonuses) * 0.05) else 0.0
                
                val totalEarnings = baseSalary + bonuses
                val totalDeductions = deductions + gosiAmount + taxAmount
                val netPay = (totalEarnings - totalDeductions).coerceAtLeast(0.0)

                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = TranslationHelper.get("summary_table_title", isArabic),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    SalarySummaryTable(
                        isArabic = isArabic,
                        baseSalary = baseSalary,
                        bonuses = bonuses,
                        gosiAmount = gosiAmount,
                        taxAmount = taxAmount,
                        deductions = deductions,
                        totalEarnings = totalEarnings,
                        totalDeductions = totalDeductions,
                        netPay = netPay
                    )
                }
            }
        }
    }

    // Detailed Payslip Modal Dialog
    selectedPayrollToView?.let { payroll ->
        AlertDialog(
            onDismissRequest = { selectedPayrollToView = null },
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = TranslationHelper.get("payslip_for", isArabic),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isArabic) payroll.employeeNameAr else payroll.employeeNameEn,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(onClick = { selectedPayrollToView = null }) {
                            Icon(Icons.Default.Close, contentDescription = null)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                    // Month info and Status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${TranslationHelper.get("month", isArabic)} ${payroll.monthYear}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        val isPaid = payroll.status == "Paid"
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (isPaid) Color(0xFF10B981).copy(alpha = 0.12f)
                                    else Color(0xFFF59E0B).copy(alpha = 0.12f)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isPaid) {
                                    TranslationHelper.get("paid", isArabic)
                                } else {
                                    TranslationHelper.get("pending_payment", isArabic)
                                },
                                color = if (isPaid) Color(0xFF10B981) else Color(0xFFF59E0B),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Calculations Table Card
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PayslipRow(TranslationHelper.get("basic_salary_val", isArabic), "+${payroll.basicSalary} SAR", Color(0xFF10B981))
                            PayslipRow(TranslationHelper.get("allowances_val", isArabic), "+${payroll.allowances} SAR", Color(0xFF10B981))
                            if (payroll.bonuses > 0) {
                                PayslipRow(TranslationHelper.get("bonuses_val", isArabic), "+${payroll.bonuses} SAR", Color(0xFF10B981))
                            }
                            if (payroll.deductions > 0) {
                                PayslipRow(TranslationHelper.get("deductions_val", isArabic), "-${payroll.deductions} SAR", Color(0xFFEF4444))
                            }
                            PayslipRow(TranslationHelper.get("taxes_val", isArabic), "-${payroll.taxes} SAR", Color(0xFFEF4444))

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = TranslationHelper.get("net_salary_val", isArabic),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                Text(
                                    text = "${payroll.netSalary} SAR",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Pay date if paid
                    if (payroll.status == "Paid" && payroll.payDate != null) {
                        Text(
                            text = "${if (isArabic) "تاريخ الإيداع الصرف:" else "Paid On:"} ${payroll.payDate}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Print / PDF Button
                    Button(
                        onClick = {
                            try {
                                val uri = DocumentExporter.exportSinglePayrollToPdf(context, payroll, isArabic)
                                exportedUri = uri
                                selectedPayrollToView = null
                                showSuccessExportDialog = true
                            } catch (e: Exception) {
                                Toast.makeText(context, "Failed to export: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.DownloadForOffline, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(TranslationHelper.get("print_payslip", isArabic), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    // Manager Disburse trigger
                    if ((role == "Admin" || role == "HR") && payroll.status == "Pending") {
                        Button(
                            onClick = {
                                viewModel.payEmployeePayroll(payroll)
                                selectedPayrollToView = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Payment, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(TranslationHelper.get("pay_now_btn", isArabic), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Export PDF success popup
    if (showSuccessExportDialog) {
        AlertDialog(
            onDismissRequest = { showSuccessExportDialog = false },
            title = {
                Text(
                    text = if (isArabic) "تم التصدير بنجاح" else "Export Successful",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF10B981)
                )
            },
            text = {
                Text(TranslationHelper.get("payslip_exported", isArabic))
            },
            confirmButton = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Share Button
                    Button(
                        onClick = {
                            exportedUri?.let { uri ->
                                try {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, if (isArabic) "مشاركة كشف الراتب" else "Share Payslip"))
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Share failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                }
                            }
                            showSuccessExportDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF10B981)
                        )
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isArabic) "مشاركة" else "Share", fontSize = 11.sp)
                    }

                    // Open Button
                    Button(
                        onClick = {
                            exportedUri?.let { uri ->
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, "application/pdf")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, if (isArabic) "لا يوجد تطبيق متوافق لفتح الملف" else "No matching app found to open this file", Toast.LENGTH_SHORT).show()
                                }
                            }
                            showSuccessExportDialog = false
                        }
                    ) {
                        Icon(Icons.Default.Launch, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isArabic) "فتح" else "Open", fontSize = 11.sp)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showSuccessExportDialog = false }) {
                    Text(if (isArabic) "إغلاق" else "Close")
                }
            }
        )
    }
}

@Composable
fun PayrollItemCard(payroll: Payroll, isArabic: Boolean, onClick: () -> Unit) {
    val isPaid = payroll.status == "Paid"

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isArabic) payroll.employeeNameAr else payroll.employeeNameEn,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "${payroll.employeeCode} • ${payroll.monthYear}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Salary and Status badge
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${payroll.netSalary} SAR",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (isPaid) Color(0xFF10B981).copy(alpha = 0.12f)
                            else Color(0xFFF59E0B).copy(alpha = 0.12f)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isPaid) {
                            TranslationHelper.get("paid", isArabic)
                        } else {
                            TranslationHelper.get("pending_payment", isArabic)
                        },
                        color = if (isPaid) Color(0xFF10B981) else Color(0xFFF59E0B),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun PayslipRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
fun SliderWithInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    isArabic: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            
            // Text input field for exact amount
            OutlinedTextField(
                value = value,
                onValueChange = { newValue ->
                    // Only allow digits or decimal point
                    if (newValue.isEmpty() || newValue.all { it.isDigit() || it == '.' }) {
                        onValueChange(newValue)
                    }
                },
                modifier = Modifier
                    .width(110.dp)
                    .height(48.dp),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                suffix = { Text("SAR", fontSize = 8.sp, color = Color.Gray) }
            )
        }

        // Slider
        val floatValue = value.toFloatOrNull() ?: 0f
        val sliderValue = if (floatValue in valueRange) floatValue else if (floatValue < valueRange.start) valueRange.start else valueRange.endInclusive
        Slider(
            value = sliderValue,
            onValueChange = { newVal ->
                onValueChange(newVal.toInt().toString())
            },
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
        )
    }
}

@Composable
fun SalarySummaryTable(
    isArabic: Boolean,
    baseSalary: Double,
    bonuses: Double,
    gosiAmount: Double,
    taxAmount: Double,
    deductions: Double,
    totalEarnings: Double,
    totalDeductions: Double,
    netPay: Double
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Table Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = TranslationHelper.get("col_component", isArabic),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1.5f)
                )
                Text(
                    text = TranslationHelper.get("col_type", isArabic),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = TranslationHelper.get("col_amount", isArabic),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1.2f),
                    textAlign = TextAlign.End
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

            // Rows list
            val rows = mutableListOf<Pair<String, Pair<String, Double>>>()
            rows.add(Pair(TranslationHelper.get("basic_salary_val", isArabic), Pair("earning", baseSalary)))
            if (bonuses > 0) {
                rows.add(Pair(TranslationHelper.get("bonuses_val", isArabic), Pair("earning", bonuses)))
            }
            if (gosiAmount > 0) {
                rows.add(Pair(if (isArabic) "التأمينات الاجتماعية (GOSI)" else "Social Insurance (GOSI)", Pair("deduction", gosiAmount)))
            }
            if (taxAmount > 0) {
                rows.add(Pair(if (isArabic) "استقطاع ضريبي (5.0%)" else "Income Tax (5.0%)", Pair("deduction", taxAmount)))
            }
            if (deductions > 0) {
                rows.add(Pair(TranslationHelper.get("deductions_val", isArabic), Pair("deduction", deductions)))
            }

            rows.forEachIndexed { index, row ->
                val (label, pair) = row
                val (type, value) = pair
                val isEarning = type == "earning"
                val bgColor = if (index % 2 == 1) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f) else Color.Transparent
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bgColor)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1.5f)
                    )
                    
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .wrapContentWidth(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (isEarning) Color(0xFF10B981).copy(alpha = 0.08f)
                                else Color(0xFFEF4444).copy(alpha = 0.08f)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isEarning) TranslationHelper.get("val_earning", isArabic) else TranslationHelper.get("val_deduction", isArabic),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isEarning) Color(0xFF10B981) else Color(0xFFEF4444)
                        )
                    }
                    
                    Text(
                        text = "%.2f SAR".format(value),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isEarning) Color(0xFF10B981) else Color(0xFFEF4444),
                        modifier = Modifier.weight(1.2f),
                        textAlign = TextAlign.End
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
            }

            // Total Earnings & Total Deductions subtotal rows
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = TranslationHelper.get("total_earnings_lbl", isArabic),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "%.2f SAR".format(totalEarnings),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF10B981)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = TranslationHelper.get("total_deductions_lbl", isArabic),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "%.2f SAR".format(totalDeductions),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFEF4444)
                )
            }

            // Net Pay highlighted row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = TranslationHelper.get("net_salary_val", isArabic),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1.5f)
                )
                Text(
                    text = if (isArabic) "صافي الراتب" else "Net Salary",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "%.2f SAR".format(netPay),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1.2f),
                    textAlign = TextAlign.End
                )
            }
        }
    }
}
