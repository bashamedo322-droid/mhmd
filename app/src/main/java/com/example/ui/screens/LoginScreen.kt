package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Employee
import com.example.ui.TranslationHelper
import com.example.ui.viewmodel.HRViewModel
import com.example.ui.components.NexoraMediaLogo
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import com.example.ui.BiometricHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: HRViewModel,
    onNavigateToMain: () -> Unit
) {
    val isArabic by viewModel.currentLanguage.collectAsState()
    val isDark by viewModel.isDarkMode.collectAsState()
    val employeesList by viewModel.employees.collectAsState()

    var emailInput by remember { mutableStateOf("admin@nexora.com") }
    var passwordInput by remember { mutableStateOf("••••••••") }
    var passwordVisible by remember { mutableStateOf(false) }
    var selectedRoleSim by remember { mutableStateOf("Admin") }
    var selectedEmployeeSim by remember { mutableStateOf<Employee?>(null) }
    var showApplyDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    // Automatically assign first employee when role switched to Employee
    LaunchedEffect(selectedRoleSim, employeesList) {
        if (selectedRoleSim == "Employee" && employeesList.isNotEmpty()) {
            selectedEmployeeSim = employeesList.first()
            emailInput = selectedEmployeeSim?.email ?: ""
        } else if (selectedRoleSim == "Admin") {
            emailInput = "admin@nexora.com"
        } else if (selectedRoleSim == "HR") {
            emailInput = "hr@nexora.com"
        } else if (selectedRoleSim == "Supervisor") {
            emailInput = "supervisor@nexora.com"
        }
    }

    val primaryBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary
        )
    )

    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val isBiometricsEnabled by viewModel.isBiometricsEnabled.collectAsState()

    val triggerBiometricAuth = {
        if (activity != null) {
            if (isBiometricsEnabled) {
                if (BiometricHelper.isBiometricAvailable(context)) {
                    BiometricHelper.showBiometricPrompt(
                        activity = activity,
                        title = if (isArabic) "تسجيل الدخول بالبصمة" else "Biometric Authentication",
                        subtitle = if (isArabic) "يرجى تأكيد هويتك للاستمرار" else "Please authenticate to continue",
                        onSuccess = {
                            scope.launch {
                                viewModel.loginAs(selectedRoleSim, selectedEmployeeSim?.id)
                                onNavigateToMain()
                            }
                        },
                        onError = { _, err ->
                            scope.launch {
                                snackbarHostState.showSnackbar(err.toString())
                            }
                        },
                        onFailed = {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (isArabic) "فشلت عملية التحقق" else "Authentication failed"
                                )
                            }
                        }
                    )
                } else {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (isArabic) "المقاييس الحيوية غير متوفرة أو غير مجهزة في هذا الجهاز" else "Biometrics not available or not configured on this device"
                        )
                    }
                }
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (isArabic) "الدخول بالبصمة معطل. يرجى تفعيله من الإعدادات أولاً." else "Biometric Login is disabled. Please enable it in Settings first."
                    )
                }
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (isArabic) "غير قادر على تهيئة التحقق" else "Unable to initialize biometric verification"
                )
            }
        }
    }

    LaunchedEffect(isBiometricsEnabled) {
        if (isBiometricsEnabled && BiometricHelper.isBiometricAvailable(context)) {
            triggerBiometricAuth()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("") },
                actions = {
                    IconButton(
                        onClick = { viewModel.toggleLanguage() },
                        modifier = Modifier.testTag("login_lang_toggle")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = "Lang")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isArabic) "EN" else "AR",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    IconButton(
                        onClick = { viewModel.toggleTheme() },
                        modifier = Modifier.testTag("login_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Theme"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Heading (Nexora Media Monogram Logo)
            NexoraMediaLogo(
                modifier = Modifier
                    .size(96.dp)
                    .padding(4.dp),
                useDarkColors = isDark
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = TranslationHelper.get("welcome_back", isArabic),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = TranslationHelper.get("login_desc", isArabic),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Role Switching Simulation Banner
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = TranslationHelper.get("select_role", isArabic),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Role Selectors
                    val roles = listOf("Admin", "HR", "Supervisor", "Employee")
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(roles) { role ->
                            val isSelected = selectedRoleSim == role
                            val textKey = when (role) {
                                "Admin" -> "login_role_admin"
                                "HR" -> "login_role_hr"
                                "Supervisor" -> "login_role_supervisor"
                                else -> "login_role_employee"
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .clickable { selectedRoleSim = role }
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = TranslationHelper.get(textKey, isArabic),
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Employee Dropdown Sim if Employee Selected
                    AnimatedVisibility(visible = selectedRoleSim == "Employee") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f))
                            Text(
                                text = if (isArabic) "اختر ملف موظف للتجربة:" else "Select an employee profile:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                employeesList.forEach { emp ->
                                    val isEmpSelected = selectedEmployeeSim?.id == emp.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isEmpSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                                else MaterialTheme.colorScheme.surface
                                            )
                                            .clickable {
                                                selectedEmployeeSim = emp
                                                emailInput = emp.email
                                            }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.Person,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = if (isArabic) emp.nameAr else emp.nameEn,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${emp.employeeCode} • ${if (isArabic) emp.jobTitleAr else emp.jobTitleEn}",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        RadioButton(
                                            selected = isEmpSelected,
                                            onClick = {
                                                selectedEmployeeSim = emp
                                                emailInput = emp.email
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Input Fields
            OutlinedTextField(
                value = emailInput,
                onValueChange = { emailInput = it },
                label = { Text(if (isArabic) "البريد الإلكتروني" else "Email Address") },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_email_input"),
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = passwordInput,
                onValueChange = { passwordInput = it },
                label = { Text(if (isArabic) "كلمة المرور" else "Password") },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = null
                        )
                    }
                },
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_password_input"),
                shape = RoundedCornerShape(14.dp)
            )

            // Remember and Biometrics Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    var rememberMe by remember { mutableStateOf(true) }
                    Checkbox(checked = rememberMe, onCheckedChange = { rememberMe = it })
                    Text(
                        text = if (isArabic) "تذكرني" else "Remember me",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = if (isArabic) "نسيت كلمة المرور؟" else "Forgot password?",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { /* Simulate */ }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Login Button
            Button(
                onClick = {
                    if (selectedRoleSim == "Admin") {
                        if (emailInput.trim() == "admin@nexora.com" && (passwordInput == "admin" || passwordInput == "admin123" || passwordInput == "••••••••" || passwordInput == "admin@123")) {
                            viewModel.loginAs("Admin")
                            onNavigateToMain()
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (isArabic) "خطأ: البريد الإلكتروني أو كلمة المرور للمدير غير صحيحة (admin@nexora.com / admin123)" 
                                    else "Error: Invalid manager email or password (admin@nexora.com / admin123)"
                                )
                            }
                        }
                    } else {
                        viewModel.loginAs(selectedRoleSim, selectedEmployeeSim?.id)
                        onNavigateToMain()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("login_submit_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = TranslationHelper.get("login_btn", isArabic),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            // External Join/Job Request Button
            OutlinedButton(
                onClick = { showApplyDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("login_apply_button"),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.GroupAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isArabic) "تقديم طلب انضمام جديد (توظيف)" else "Submit New Join/Job Request",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Biometric Simulation Row
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isArabic) "أو الدخول السريع عبر المقاييس الحيوية" else "Or quick sign in via Biometrics",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            triggerBiometricAuth()
                        },
                        modifier = Modifier
                            .size(54.dp)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                CircleShape
                            )
                            .testTag("fingerprint_login_btn")
                    ) {
                        Icon(
                            Icons.Default.Fingerprint,
                            contentDescription = "Fingerprint",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            triggerBiometricAuth()
                        },
                        modifier = Modifier
                            .size(54.dp)
                            .background(
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f),
                                CircleShape
                            )
                            .testTag("faceid_login_btn")
                    ) {
                        Icon(
                            Icons.Default.Face,
                            contentDescription = "Face ID",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }

    if (showApplyDialog) {
        ApplyToJoinDialog(
            isArabic = isArabic,
            onDismiss = { showApplyDialog = false },
            onSubmit = { nameAr, nameEn, nationalId, email, phone, specialtyAr, specialtyEn, departmentAr, departmentEn, salary, qualification, skills ->
                viewModel.createEmployee(
                    employeeCode = "NX-PENDING",
                    nameAr = nameAr,
                    nameEn = nameEn,
                    nationalId = nationalId,
                    departmentAr = departmentAr,
                    departmentEn = departmentEn,
                    jobTitleAr = specialtyAr,
                    jobTitleEn = specialtyEn,
                    branchAr = if (isArabic) "الفرع الرئيسي - الرياض" else "Main Branch - Riyadh",
                    branchEn = "Main Branch - Riyadh",
                    managerName = if (isArabic) "أحمد محمد العتيبي" else "Ahmed Al-Otaibi",
                    email = email,
                    phone = phone,
                    address = if (isArabic) "الرياض، المملكة العربية السعودية" else "Riyadh, Saudi Arabia",
                    basicSalary = salary,
                    allowances = salary * 0.15, // default allowances
                    birthDate = "1998-01-01",
                    hireDate = "Pending Approval",
                    status = "PendingApproval",
                    qualification = qualification,
                    skills = skills
                )
                showApplyDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (isArabic) "تم إرسال طلب انضمامك بنجاح! سيتم مراجعته من قبل الإدارة فوراً." 
                        else "Your join request has been submitted successfully! It will be reviewed by management immediately."
                    )
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApplyToJoinDialog(
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        nameAr: String, nameEn: String, nationalId: String, email: String, phone: String,
        specialtyAr: String, specialtyEn: String, departmentAr: String, departmentEn: String,
        salary: Double, qualification: String, skills: String
    ) -> Unit
) {
    var nameAr by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var nationalId by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var specialtyAr by remember { mutableStateOf("") }
    var specialtyEn by remember { mutableStateOf("") }
    var departmentAr by remember { mutableStateOf("تقنية المعلومات") }
    var departmentEn by remember { mutableStateOf("Information Technology") }
    var salaryInput by remember { mutableStateOf("8000") }
    var qualification by remember { mutableStateOf("بكالوريوس هندسة حاسب") }
    var skills by remember { mutableStateOf("Kotlin, Compose, Android") }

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
                    text = if (isArabic) "طلب انضمام جديد للمؤسسة" else "New Join/Employment Application",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text(if (isArabic) "الاسم الكامل (عربي)" else "Full Name (Arabic)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(if (isArabic) "الاسم الكامل (إنجليزي)" else "Full Name (English)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nationalId, onValueChange = { nationalId = it }, label = { Text(if (isArabic) "رقم الهوية الوطنية / الإقامة" else "National ID / Iqama") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(if (isArabic) "البريد الإلكتروني" else "Email Address") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(if (isArabic) "رقم الهاتف" else "Phone Number") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = specialtyAr, onValueChange = { specialtyAr = it }, label = { Text(if (isArabic) "التخصص/المسمى الوظيفي المرغوب (عربي)" else "Desired Job Title (Arabic)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = specialtyEn, onValueChange = { specialtyEn = it }, label = { Text(if (isArabic) "التخصص/المسمى الوظيفي المرغوب (إنجليزي)" else "Desired Job Title (English)") }, modifier = Modifier.fillMaxWidth())
                
                OutlinedTextField(value = departmentAr, onValueChange = { departmentAr = it }, label = { Text(if (isArabic) "القسم المرغوب (عربي)" else "Desired Dept (Arabic)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = departmentEn, onValueChange = { departmentEn = it }, label = { Text(if (isArabic) "القسم المرغوب (إنجليزي)" else "Desired Dept (English)") }, modifier = Modifier.fillMaxWidth())

                OutlinedTextField(value = salaryInput, onValueChange = { salaryInput = it }, label = { Text(if (isArabic) "الراتب المتوقع (ريال سعودي)" else "Expected Basic Salary (SAR)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = qualification, onValueChange = { qualification = it }, label = { Text(if (isArabic) "المؤهل الدراسي" else "Qualification") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = skills, onValueChange = { skills = it }, label = { Text(if (isArabic) "المهارات والخبرات (مفصولة بفاصلة)" else "Skills/Core Competencies (comma separated)") }, modifier = Modifier.fillMaxWidth())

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
                        Text(if (isArabic) "إلغاء" else "Cancel")
                    }

                    Button(
                        onClick = {
                            if (nameAr.isNotBlank() && nameEn.isNotBlank() && email.isNotBlank() && phone.isNotBlank()) {
                                val salary = salaryInput.toDoubleOrNull() ?: 8000.0
                                onSubmit(
                                    nameAr, nameEn, nationalId, email, phone,
                                    specialtyAr, specialtyEn, departmentAr, departmentEn,
                                    salary, qualification, skills
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        enabled = nameAr.isNotBlank() && nameEn.isNotBlank() && email.isNotBlank() && phone.isNotBlank()
                    ) {
                        Text(if (isArabic) "إرسال الطلب" else "Submit")
                    }
                }
            }
        }
    }
}
