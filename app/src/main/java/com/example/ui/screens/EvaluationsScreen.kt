package com.example.ui.screens

import androidx.compose.animation.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Employee
import com.example.data.model.PerformanceEvaluation
import com.example.ui.TranslationHelper
import com.example.ui.viewmodel.HRViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EvaluationsScreen(viewModel: HRViewModel) {
    val isArabic by viewModel.currentLanguage.collectAsState()
    val userRole by viewModel.currentUserRole.collectAsState()
    val currentUser by viewModel.currentEmployeeUser.collectAsState()
    
    val employees by viewModel.employees.collectAsState()
    val evaluations by viewModel.performanceEvaluations.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var selectedEvaluationForFeedback by remember { mutableStateOf<PerformanceEvaluation?>(null) }
    var showFeedbackDialog by remember { mutableStateOf(false) }

    // Filter evaluations based on login status
    val visibleEvaluations = remember(evaluations, userRole, currentUser) {
        val user = currentUser
        if (userRole == "Employee" && user != null) {
            evaluations.filter { it.employeeId == user.id }
        } else {
            evaluations
        }
    }

    Scaffold(
        floatingActionButton = {
            if (userRole != "Employee") {
                ExtendedFloatingActionButton(
                    onClick = { showAddDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(TranslationHelper.get("evaluate_employee", isArabic), fontSize = 13.sp) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_evaluation_fab")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Card with overall stats
            EvaluationHeaderStats(
                isArabic = isArabic,
                evaluations = visibleEvaluations,
                userRole = userRole
            )

            // Screen Content
            if (visibleEvaluations.isEmpty()) {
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
                        Icon(
                            Icons.Default.Grade,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            text = TranslationHelper.get("no_evaluations", isArabic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(visibleEvaluations) { eval ->
                        val targetEmp = employees.find { it.id == eval.employeeId }
                        EvaluationListItemCard(
                            evaluation = eval,
                            employee = targetEmp,
                            isArabic = isArabic,
                            userRole = userRole,
                            onAddFeedback = {
                                selectedEvaluationForFeedback = eval
                                showFeedbackDialog = true
                            },
                            onDelete = {
                                viewModel.deletePerformanceEvaluation(eval.id)
                            }
                        )
                    }
                }
            }
        }
    }

    // Modal dialog to add evaluation (For Managers/Admins/HR)
    if (showAddDialog) {
        AddEvaluationDialog(
            isArabic = isArabic,
            employees = employees,
            onDismiss = { showAddDialog = false },
            onSubmit = { newEval ->
                viewModel.insertPerformanceEvaluation(newEval)
                showAddDialog = false
            }
        )
    }

    // Modal dialog to submit feedback (For Employees)
    if (showFeedbackDialog && selectedEvaluationForFeedback != null) {
        EmployeeFeedbackDialog(
            isArabic = isArabic,
            evaluation = selectedEvaluationForFeedback!!,
            onDismiss = {
                showFeedbackDialog = false
                selectedEvaluationForFeedback = null
            },
            onSubmit = { updatedFeedback ->
                val updatedEval = selectedEvaluationForFeedback!!.copy(employeeFeedback = updatedFeedback)
                viewModel.updatePerformanceEvaluation(updatedEval)
                showFeedbackDialog = false
                selectedEvaluationForFeedback = null
            }
        )
    }
}

@Composable
fun EvaluationHeaderStats(
    isArabic: Boolean,
    evaluations: List<PerformanceEvaluation>,
    userRole: String
) {
    val avgScore = if (evaluations.isNotEmpty()) {
        evaluations.map { it.averageRating }.average().toFloat()
    } else 0f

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
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isArabic) "مؤشر الأداء العام" else "General Performance Index",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (userRole == "Employee") {
                            if (isArabic) "تقييماتك الرسمية المعتمدة" else "Your official approved ratings"
                        } else {
                            if (isArabic) "متوسط تقييم الكادر الوظيفي" else "Staff overall average rating"
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                }

                // Score Ring indicator
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = String.format(Locale.US, "%.1f", avgScore),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "/ 5.0",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EvaluationListItemCard(
    evaluation: PerformanceEvaluation,
    employee: Employee?,
    isArabic: Boolean,
    userRole: String,
    onAddFeedback: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    val employeeName = employee?.let { if (isArabic) it.nameAr else it.nameEn } ?: "Employee"
    val employeeTitle = employee?.let { if (isArabic) it.jobTitleAr else it.jobTitleEn } ?: ""
    val employeeCode = employee?.employeeCode ?: "NX-000"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { expanded = !expanded }
            .testTag("evaluation_item_${evaluation.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Score Avatar
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    evaluation.averageRating >= 4.5 -> Color(0xFF10B981).copy(alpha = 0.15f)
                                    evaluation.averageRating >= 3.5 -> Color(0xFFF59E0B).copy(alpha = 0.15f)
                                    else -> Color(0xFFEF4444).copy(alpha = 0.15f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f", evaluation.averageRating),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = when {
                                evaluation.averageRating >= 4.5 -> Color(0xFF059669)
                                evaluation.averageRating >= 3.5 -> Color(0xFFD97706)
                                else -> Color(0xFFDC2626)
                            }
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = employeeName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$employeeTitle • $employeeCode",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = evaluation.evaluationPeriod,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = { expanded = !expanded }
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Expand details"
                    )
                }
            }

            // Summary of Comments (collapsed)
            if (!expanded) {
                Text(
                    text = evaluation.comments,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Expanded Details Section
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))

                    // Ratings Criteria visual layout
                    Text(
                        text = if (isArabic) "معايير تقييم الأداء بالتفصيل:" else "Detailed Performance Criteria:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RatingBarRow(
                            label = TranslationHelper.get("productivity_rating", isArabic),
                            rating = evaluation.productivityRating,
                            color = Color(0xFF2DD4BF)
                        )
                        RatingBarRow(
                            label = TranslationHelper.get("quality_rating", isArabic),
                            rating = evaluation.qualityRating,
                            color = Color(0xFF818CF8)
                        )
                        RatingBarRow(
                            label = TranslationHelper.get("attendance_rating", isArabic),
                            rating = evaluation.attendanceRating,
                            color = Color(0xFFF59E0B)
                        )
                        RatingBarRow(
                            label = TranslationHelper.get("collaboration_rating", isArabic),
                            rating = evaluation.collaborationRating,
                            color = Color(0xFF10B981)
                        )
                        RatingBarRow(
                            label = TranslationHelper.get("initiative_rating", isArabic),
                            rating = evaluation.initiativeRating,
                            color = Color(0xFFFB7185)
                        )
                    }

                    // Comments Box
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = TranslationHelper.get("manager_feedback", isArabic),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = evaluation.comments,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${if (isArabic) "بواسطة" else "By"}: ${evaluation.evaluatorName} • ${evaluation.evaluationDate}",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Confidential Management Notes (Only visible to non-employees)
                    if (userRole != "Employee" && evaluation.managementNotes.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f))
                                .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = TranslationHelper.get("confidential_notes", isArabic),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = evaluation.managementNotes,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    // Employee Feedback (if any)
                    if (evaluation.employeeFeedback.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF10B981).copy(alpha = 0.08f))
                                .border(1.dp, Color(0xFF10B981).copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = TranslationHelper.get("employee_feedback", isArabic),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF059669)
                            )
                            Text(
                                text = evaluation.employeeFeedback,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else if (userRole == "Employee") {
                        // Action button to write reply
                        Button(
                            onClick = onAddFeedback,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("add_employee_feedback_btn")
                        ) {
                            Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(TranslationHelper.get("add_feedback", isArabic), fontSize = 11.sp)
                        }
                    }

                    // Delete Evaluation Button (For Admin/HR)
                    if (userRole in listOf("Admin", "HR")) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                        TextButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.align(Alignment.End).testTag("delete_evaluation_btn")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isArabic) "حذف التقييم" else "Delete Evaluation", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RatingBarRow(
    label: String,
    rating: Int,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1.5f)
        )

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Draw ratings dots or stars
            (1..5).forEach { index ->
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = if (index <= rating) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$rating/5",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(30.dp),
                textAlign = TextAlign.End
            )
        }
    }
}

// Dialog for adding a new evaluation
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEvaluationDialog(
    isArabic: Boolean,
    employees: List<Employee>,
    onDismiss: () -> Unit,
    onSubmit: (PerformanceEvaluation) -> Unit
) {
    val scrollState = rememberScrollState()

    var selectedEmployee by remember { mutableStateOf<Employee?>(null) }
    var employeeMenuExpanded by remember { mutableStateOf(false) }

    var period by remember { mutableStateOf("June 2026") }
    var comments by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var ratingProductivity by remember { mutableStateOf(4) }
    var ratingQuality by remember { mutableStateOf(4) }
    var ratingAttendance by remember { mutableStateOf(4) }
    var ratingCollaboration by remember { mutableStateOf(4) }
    var ratingInitiative by remember { mutableStateOf(4) }

    val average = remember(ratingProductivity, ratingQuality, ratingAttendance, ratingCollaboration, ratingInitiative) {
        (ratingProductivity + ratingQuality + ratingAttendance + ratingCollaboration + ratingInitiative) / 5.0f
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = TranslationHelper.get("evaluate_employee", isArabic),
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.primary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Employee Selector Spinner/Dropdown
                ExposedDropdownMenuBox(
                    expanded = employeeMenuExpanded,
                    onExpandedChange = { employeeMenuExpanded = !employeeMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedEmployee?.let { if (isArabic) it.nameAr else it.nameEn } ?: (if (isArabic) "اختر موظفاً" else "Select Employee"),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (isArabic) "اسم الموظف" else "Employee Name") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = employeeMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                            .testTag("dialog_employee_selector")
                    )

                    ExposedDropdownMenu(
                        expanded = employeeMenuExpanded,
                        onDismissRequest = { employeeMenuExpanded = false }
                    ) {
                        employees.forEach { emp ->
                            DropdownMenuItem(
                                text = { Text(if (isArabic) emp.nameAr else emp.nameEn) },
                                onClick = {
                                    selectedEmployee = emp
                                    employeeMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Evaluation Period Field
                OutlinedTextField(
                    value = period,
                    onValueChange = { period = it },
                    label = { Text(TranslationHelper.get("evaluation_period", isArabic)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_evaluation_period_input")
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))

                // Ratings Selection Slides / Selectors
                Text(
                    text = if (isArabic) "الدرجات والتقييمات الفنية (من ١ إلى ٥):" else "Ratings and Core KPIs (1 to 5):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                DialogRatingSelector(
                    label = TranslationHelper.get("productivity_rating", isArabic),
                    rating = ratingProductivity,
                    onRatingChanged = { ratingProductivity = it }
                )

                DialogRatingSelector(
                    label = TranslationHelper.get("quality_rating", isArabic),
                    rating = ratingQuality,
                    onRatingChanged = { ratingQuality = it }
                )

                DialogRatingSelector(
                    label = TranslationHelper.get("attendance_rating", isArabic),
                    rating = ratingAttendance,
                    onRatingChanged = { ratingAttendance = it }
                )

                DialogRatingSelector(
                    label = TranslationHelper.get("collaboration_rating", isArabic),
                    rating = ratingCollaboration,
                    onRatingChanged = { ratingCollaboration = it }
                )

                DialogRatingSelector(
                    label = TranslationHelper.get("initiative_rating", isArabic),
                    rating = ratingInitiative,
                    onRatingChanged = { ratingInitiative = it }
                )

                // Computed Score View
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = TranslationHelper.get("average_score", isArabic),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f / 5.0", average),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))

                // Feedback Comments Input
                OutlinedTextField(
                    value = comments,
                    onValueChange = { comments = it },
                    label = { Text(if (isArabic) "تعليقات وملاحظات عامة للموظف" else "Comments & Feedback for employee") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .testTag("dialog_comments_input"),
                    maxLines = 4
                )

                // Private Management Notes Input
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isArabic) "ملاحظات إدارية سرية (للمسؤولين فقط)" else "Private Confidential Notes (Admin only)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .testTag("dialog_private_notes_input"),
                    maxLines = 4
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val employeeId = selectedEmployee?.id ?: return@Button
                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val today = sdf.format(Date())

                    val eval = PerformanceEvaluation(
                        employeeId = employeeId,
                        evaluatorId = "manager",
                        evaluatorName = if (isArabic) "أحمد محمد العتيبي" else "Ahmed Mohammed Al-Otaibi",
                        evaluationPeriod = period,
                        evaluationDate = today,
                        productivityRating = ratingProductivity,
                        qualityRating = ratingQuality,
                        attendanceRating = ratingAttendance,
                        collaborationRating = ratingCollaboration,
                        initiativeRating = ratingInitiative,
                        averageRating = average,
                        comments = comments.ifEmpty { if (isArabic) "أداء متميز وعمل مستمر" else "Excellent performance and continuous effort." },
                        managementNotes = notes
                    )
                    onSubmit(eval)
                },
                enabled = selectedEmployee != null,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("dialog_submit_evaluation_btn")
            ) {
                Text(TranslationHelper.get("submit_evaluation", isArabic), fontSize = 12.sp)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dialog_cancel_evaluation_btn")
            ) {
                Text(TranslationHelper.get("cancel", isArabic))
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

@Composable
fun DialogRatingSelector(
    label: String,
    rating: Int,
    onRatingChanged: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            (1..5).forEach { index ->
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (index <= rating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable { onRatingChanged(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$index",
                        color = if (index <= rating) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// Dialog for employee feedback response input
@Composable
fun EmployeeFeedbackDialog(
    isArabic: Boolean,
    evaluation: PerformanceEvaluation,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var feedback by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = TranslationHelper.get("add_feedback", isArabic),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isArabic) {
                        "اكتب تعليقك أو إقرارك على تقييم أداء شهر ${evaluation.evaluationPeriod}:"
                    } else {
                        "Write your comment or acknowledgment regarding your performance rating for ${evaluation.evaluationPeriod}:"
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = feedback,
                    onValueChange = { feedback = it },
                    label = { Text(if (isArabic) "التعليق والرد" else "Your Response") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .testTag("feedback_dialog_text_input"),
                    maxLines = 5
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(feedback) },
                enabled = feedback.isNotEmpty(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("feedback_dialog_submit_btn")
            ) {
                Text(if (isArabic) "تقديم الرد" else "Submit Reply", fontSize = 12.sp)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("feedback_dialog_cancel_btn")
            ) {
                Text(TranslationHelper.get("cancel", isArabic))
            }
        },
        shape = RoundedCornerShape(16.dp)
    )
}
