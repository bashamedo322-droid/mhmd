package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.*
import com.example.data.repository.HRRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class HRViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: HRRepository

    // Settings States (Bilingual Arabic/English, Theme, Auth)
    private val _currentLanguage = MutableStateFlow(true) // true for Arabic, false for English
    val currentLanguage: StateFlow<Boolean> = _currentLanguage.asStateFlow()

    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _currentUserRole = MutableStateFlow("Admin") // "Admin", "HR", "Supervisor", "Employee"
    val currentUserRole: StateFlow<String> = _currentUserRole.asStateFlow()

    private val _currentEmployeeUser = MutableStateFlow<Employee?>(null)
    val currentEmployeeUser: StateFlow<Employee?> = _currentEmployeeUser.asStateFlow()

    // Biometrics persistent state
    private val sharedPrefs = application.getSharedPreferences("nexora_settings", android.content.Context.MODE_PRIVATE)
    private val _isBiometricsEnabled = MutableStateFlow(sharedPrefs.getBoolean("biometrics_enabled", false))
    val isBiometricsEnabled: StateFlow<Boolean> = _isBiometricsEnabled.asStateFlow()

    // Secure JWT token state using EncryptedSharedPreferences (equivalent to flutter_secure_storage)
    private val _jwtToken = MutableStateFlow(com.example.ui.SecureStorageHelper.getToken(application) ?: "")
    val jwtToken: StateFlow<String> = _jwtToken.asStateFlow()

    fun setBiometricsEnabled(enabled: Boolean) {
        sharedPrefs.edit().putBoolean("biometrics_enabled", enabled).apply()
        _isBiometricsEnabled.value = enabled
    }

    // Push Notifications state and helper
    private val _isPushNotificationsEnabled = MutableStateFlow(sharedPrefs.getBoolean("push_notifications_enabled", true))
    val isPushNotificationsEnabled: StateFlow<Boolean> = _isPushNotificationsEnabled.asStateFlow()

    fun setPushNotificationsEnabled(enabled: Boolean) {
        sharedPrefs.edit().putBoolean("push_notifications_enabled", enabled).apply()
        _isPushNotificationsEnabled.value = enabled
        try {
            if (enabled) {
                com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic("all")
            } else {
                com.google.firebase.messaging.FirebaseMessaging.getInstance().unsubscribeFromTopic("all")
            }
        } catch (e: Exception) {
            android.util.Log.e("FCM", "Firebase messaging init fallback: ${e.message}")
        }
    }

    // Navigation states for push notification clicks
    private val _navigateToTab = MutableStateFlow<String?>(null)
    val navigateToTab: StateFlow<String?> = _navigateToTab.asStateFlow()

    fun handleNavigationToTab(tab: String?) {
        _navigateToTab.value = tab
    }

    // Simulated Email System
    private val _sentEmails = MutableStateFlow<List<SentEmail>>(emptyList())
    val sentEmails: StateFlow<List<SentEmail>> = _sentEmails.asStateFlow()

    fun sendEmail(recipient: String, subject: String, body: String) {
        val newEmail = SentEmail(
            id = java.util.UUID.randomUUID().toString(),
            recipient = recipient,
            subject = subject,
            body = body,
            timestamp = System.currentTimeMillis()
        )
        _sentEmails.value = listOf(newEmail) + _sentEmails.value
        
        logActivity(
            "إرسال تنبيه بريدي",
            "Email Alert Sent",
            "تم إرسال تنبيه بريدي تلقائي بنجاح إلى $recipient حول موضوع: $subject",
            "An automated email alert was sent successfully to $recipient regarding: $subject"
        )
    }

    // Search and Filters
    val searchQuery = MutableStateFlow("")
    val departmentFilter = MutableStateFlow("All")
    val branchFilter = MutableStateFlow("All")

    // Database Flows
    val employees: StateFlow<List<Employee>>
    val attendance: StateFlow<List<Attendance>>
    val leaveRequests: StateFlow<List<LeaveRequest>>
    val payrolls: StateFlow<List<Payroll>>
    val auditLogs: StateFlow<List<AuditLog>>
    val companyConfig: StateFlow<CompanyConfig?>
    val departmentSchedules: StateFlow<List<DepartmentSchedule>>
    val performanceEvaluations: StateFlow<List<PerformanceEvaluation>>
    val announcements: StateFlow<List<Announcement>>

    // Notification State for live alerts
    private val _notifications = MutableStateFlow<List<NotificationAlert>>(emptyList())
    val notifications: StateFlow<List<NotificationAlert>> = _notifications.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = HRRepository(database.employeeDao())

        // Setup state flows from database
        employees = repository.allEmployees.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        attendance = repository.allAttendance.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        leaveRequests = repository.allLeaveRequests.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        payrolls = repository.allPayrolls.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        auditLogs = repository.allAuditLogs.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        companyConfig = repository.companyConfig.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

        departmentSchedules = repository.allDepartmentSchedules.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        performanceEvaluations = repository.allPerformanceEvaluations.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        announcements = repository.allAnnouncements.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Seed data if database is empty
        seedDataIfEmpty()

        // Load persistent notifications from store
        _notifications.value = com.example.ui.NotificationStore.getNotifications(application)
    }

    // Languages and Theme switcher
    fun toggleLanguage() {
        _currentLanguage.value = !_currentLanguage.value
    }

    fun toggleTheme() {
        _isDarkMode.value = !_isDarkMode.value
    }

    fun loginAs(role: String, employeeId: String? = null) {
        viewModelScope.launch {
            _currentUserRole.value = role
            
            // Generate and securely store a simulated JWT token using EncryptedSharedPreferences (equivalent to flutter_secure_storage)
            val mockJwtToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIkcm9sZV8ke2VtcGxveWVlSWQgPzogImFkbWluIn0iLCJyb2xlIjoiJHJvbGUiLCJpYXQiOjE3ODI4MjI0MDB9.mockSignature"
            com.example.ui.SecureStorageHelper.saveToken(getApplication(), mockJwtToken)
            _jwtToken.value = mockJwtToken

            if (role == "Employee" && employeeId != null) {
                val emp = repository.getEmployeeById(employeeId)
                _currentEmployeeUser.value = emp
                logActivity(
                    "تسجيل دخول موظف",
                    "Employee Login",
                    "قام الموظف ${emp?.nameAr} بتسجيل الدخول للنظام",
                    "Employee ${emp?.nameEn} logged into the system"
                )
            } else {
                _currentEmployeeUser.value = null
                logActivity(
                    "تسجيل دخول كـ $role",
                    "Login as $role",
                    "تم تسجيل الدخول للنظام بصلاحية $role",
                    "Logged into the system with role $role"
                )
            }
            sendNotification(
                "مرحباً بك",
                "Welcome",
                "تم تسجيل دخولك بنجاح كـ $role",
                "You have logged in successfully as $role",
                "success"
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            com.example.ui.SecureStorageHelper.clearToken(getApplication())
            _jwtToken.value = ""
            _currentUserRole.value = "Admin"
            _currentEmployeeUser.value = null
            logActivity(
                "تسجيل الخروج",
                "Logout",
                "تم تسجيل الخروج بنجاح وتطهير رمز JWT الآمن",
                "Successfully logged out and cleared secure JWT token"
            )
        }
    }

    // Activity logging
    fun logActivity(actionAr: String, actionEn: String, detailsAr: String, detailsEn: String) {
        viewModelScope.launch {
            val user = if (_currentUserRole.value == "Employee") {
                _currentEmployeeUser.value?.nameAr ?: "موظف"
            } else {
                _currentUserRole.value
            }
            repository.insertAuditLog(
                AuditLog(
                    actionAr = actionAr,
                    actionEn = actionEn,
                    detailsAr = detailsAr,
                    detailsEn = detailsEn,
                    userName = user,
                    userRole = _currentUserRole.value
                )
            )
        }
    }

    // Notification helper
    fun sendNotification(titleAr: String, titleEn: String, messageAr: String, messageEn: String, type: String = "info") {
        val newAlert = NotificationAlert(
            id = UUID.randomUUID().toString(),
            titleAr = titleAr,
            titleEn = titleEn,
            messageAr = messageAr,
            messageEn = messageEn,
            timestamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
            type = type,
            actionableTab = "notifications"
        )
        _notifications.value = listOf(newAlert) + _notifications.value
        com.example.ui.NotificationStore.saveNotifications(getApplication(), _notifications.value)
    }

    fun clearNotification(id: String) {
        _notifications.value = _notifications.value.filter { it.id != id }
        com.example.ui.NotificationStore.saveNotifications(getApplication(), _notifications.value)
    }

    fun dismissNotification(id: String) {
        clearNotification(id)
    }

    fun clearAllNotifications() {
        _notifications.value = emptyList()
        com.example.ui.NotificationStore.clearAll(getApplication())
    }

    fun reloadNotifications() {
        _notifications.value = com.example.ui.NotificationStore.getNotifications(getApplication())
    }

    // Employees Administration Actions
    fun createEmployee(
        employeeCode: String,
        nameAr: String,
        nameEn: String,
        nationalId: String,
        departmentAr: String,
        departmentEn: String,
        jobTitleAr: String,
        jobTitleEn: String,
        branchAr: String,
        branchEn: String,
        managerName: String,
        email: String,
        phone: String,
        address: String,
        basicSalary: Double,
        allowances: Double,
        birthDate: String,
        hireDate: String,
        status: String,
        qualification: String,
        skills: String
    ) {
        viewModelScope.launch {
            val id = UUID.randomUUID().toString()
            val qrContent = "NXHR-$employeeCode-$id"
            val newEmployee = Employee(
                id = id,
                employeeCode = employeeCode,
                nameAr = nameAr,
                nameEn = nameEn,
                nationalId = nationalId,
                departmentAr = departmentAr,
                departmentEn = departmentEn,
                jobTitleAr = jobTitleAr,
                jobTitleEn = jobTitleEn,
                branchAr = branchAr,
                branchEn = branchEn,
                managerName = managerName,
                email = email,
                phone = phone,
                address = address,
                basicSalary = basicSalary,
                allowances = allowances,
                birthDate = birthDate,
                hireDate = hireDate,
                status = status,
                qualification = qualification,
                skills = skills,
                qrCodeContent = qrContent
            )
            repository.insertEmployee(newEmployee)
            logActivity(
                "إضافة موظف جديد",
                "Add New Employee",
                "تم إضافة الموظف الجديد $nameAr بالرقم الوظيفي $employeeCode",
                "Added new employee $nameEn with employee code $employeeCode"
            )
            sendNotification(
                "موظف جديد",
                "New Employee Added",
                "تم تسجيل الموظف $nameAr بنجاح في قسم $departmentAr",
                "Employee $nameEn has been successfully registered under $departmentEn department",
                "success"
            )
        }
    }

    fun updateEmployeeDetails(employee: Employee) {
        viewModelScope.launch {
            repository.updateEmployee(employee)
            logActivity(
                "تعديل بيانات موظف",
                "Update Employee Details",
                "تم تحديث بيانات الموظف ${employee.nameAr} (${employee.employeeCode})",
                "Updated details of employee ${employee.nameEn} (${employee.employeeCode})"
            )
            sendNotification(
                "تحديث بيانات",
                "Details Updated",
                "تم تحديث ملف الموظف ${employee.nameAr} بنجاح",
                "Employee ${employee.nameEn} profile updated successfully",
                "info"
            )
        }
    }

    fun deleteEmployee(employee: Employee) {
        viewModelScope.launch {
            repository.deleteEmployeeById(employee.id)
            logActivity(
                "حذف موظف",
                "Delete Employee",
                "تم حذف الموظف ${employee.nameAr} من النظام",
                "Deleted employee ${employee.nameEn} from system"
            )
            sendNotification(
                "حذف موظف",
                "Employee Deleted",
                "تم إزالة الموظف ${employee.nameAr} من سجلات الشركة",
                "Employee ${employee.nameEn} has been removed from company databases",
                "warning"
            )
        }
    }

    // Attendance Actions (Check In/Out Simulation)
    fun checkIn(employee: Employee, lat: Double, lng: Double, isQr: Boolean = false, forceOutOfBounds: Boolean = false) {
        viewModelScope.launch {
            val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val checkInTimeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

            // Check if already checked in today
            val existing = repository.getAttendanceForEmployeeOnDate(employee.id, todayDate)
            if (existing != null) {
                sendNotification(
                    "تسجيل الحضور مسبقاً",
                    "Already Checked In",
                    "لقد قمت بتسجيل الحضور اليوم بالفعل عند الساعة ${existing.checkInTime}",
                    "You have already recorded check-in today at ${existing.checkInTime}",
                    "warning"
                )
                return@launch
            }

            // Determine if Late
            val config = companyConfig.value ?: CompanyConfig(
                companyNameAr = "نيكسورا للحلول الذكية",
                companyNameEn = "Nexora Smart Solutions",
                workingHoursStart = "08:00",
                workingHoursEnd = "16:00",
                weekendDays = "Friday,Saturday",
                gpsLatitude = 24.7136,
                gpsLongitude = 46.6753,
                gpsRadiusMeters = 200.0
            )

            // Determine if out of bounds
            val results = FloatArray(1)
            android.location.Location.distanceBetween(
                config.gpsLatitude,
                config.gpsLongitude,
                lat,
                lng,
                results
            )
            val distance = results[0].toDouble()
            val isInside = distance <= config.gpsRadiusMeters

            // Find department schedule for this employee
            val allSchedules = repository.allDepartmentSchedules.first()
            val deptSchedule = allSchedules.find {
                it.departmentId.equals(employee.departmentEn, ignoreCase = true) ||
                it.departmentId.equals(employee.departmentAr, ignoreCase = true) ||
                it.departmentNameEn.equals(employee.departmentEn, ignoreCase = true) ||
                it.departmentNameAr.equals(employee.departmentAr, ignoreCase = true)
            }
            val startHoursStr = deptSchedule?.workingHoursStart ?: config.workingHoursStart

            val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
            val checkInTimeDate = formatter.parse(checkInTimeStr.substring(0, 5))
            val workingHoursStart = formatter.parse(startHoursStr)

            var isLate = false
            var lateMinutes = 0
            if (checkInTimeDate != null && workingHoursStart != null) {
                val diffMs = checkInTimeDate.time - workingHoursStart.time
                if (diffMs > 0) {
                    isLate = true
                    lateMinutes = (diffMs / (60 * 1000)).toInt()
                }
            }

            val status = if (!isInside) {
                "Out of Bounds"
            } else if (isLate) {
                "Late"
            } else {
                "Present"
            }

            val newRecord = Attendance(
                employeeId = employee.id,
                employeeCode = employee.employeeCode,
                employeeNameAr = employee.nameAr,
                employeeNameEn = employee.nameEn,
                date = todayDate,
                checkInTime = checkInTimeStr,
                checkOutTime = null,
                checkInLat = lat,
                checkInLng = lng,
                checkOutLat = null,
                checkOutLng = null,
                workingHours = 0.0,
                isLate = isLate,
                lateMinutes = lateMinutes,
                isEarlyOut = false,
                isOvertime = false,
                overtimeMinutes = 0,
                status = status
            )

            repository.insertAttendance(newRecord)

            if (!isInside) {
                logActivity(
                    "تسجيل حضور خارج النطاق",
                    "Out of Bounds Check In",
                    "قام ${employee.nameAr} بتسجيل حضور خارج النطاق الجغرافي المعتمد بمقدار ${"%.1f".format(distance)} متر",
                    "${employee.nameEn} checked in outside company geofence by ${"%.1f".format(distance)} meters"
                )

                sendNotification(
                    "تسجيل حضور خارج النطاق الجغرافي",
                    "Out of Bounds Check-In",
                    "تم تسجيل حضورك استثنائياً خارج النطاق الجغرافي. تم إرسال تنبيه للمدير للمراجعة.",
                    "Your check-in was registered as an out-of-bounds exception. An alert has been sent to the manager.",
                    "warning"
                )

                // Send manager internal notification
                sendNotification(
                    "تسجيل حضور خارج النطاق",
                    "Out of Bounds Check-In Alert",
                    "تنبيه: سجل ${employee.nameAr} حضوراً خارج النطاق الجغرافي المعتمد بمقدار ${"%.1f".format(distance)} متر.",
                    "Alert: Employee ${employee.nameEn} registered check-in outside the company geofence by ${"%.1f".format(distance)} meters.",
                    "danger"
                )

                // Send manager email alert
                val emailSubject = "تنبيه هام: تسجيل حضور خارج النطاق - الموظف: ${employee.nameEn}"
                val emailBody = """
                    مرحباً بك في نظام Nexora للمراقبة الجغرافية،
                    
                    لقد تم رصد عملية تسجيل حضور خارج النطاق الجغرافي المسموح به للشركة:
                    
                    - الموظف: ${employee.nameAr} (${employee.nameEn})
                    - الرقم الوظيفي: ${employee.employeeCode}
                    - خط العرض: $lat
                    - خط الطول: $lng
                    - المسافة الفعلية عن المقر المعتمد: ${"%.1f".format(distance)} متر (الحد الأقصى المسموح به: ${config.gpsRadiusMeters} متر)
                    - الوقت والتاريخ: $todayDate في تمام الساعة $checkInTimeStr
                    
                    تم تسجيل هذه الحالة كتنبيه أمني أوتوماتيكي في النظام وإرساله للمراجعة والاعتماد.
                    
                    ---
                    Nexora Intelligent Geofencing Monitor
                """.trimIndent()
                sendEmail("admin@nexora.com", emailSubject, emailBody)
            } else {
                logActivity(
                    "تسجيل حضور",
                    "Check In Recorded",
                    "قام ${employee.nameAr} بتسجيل حضور اليوم في $checkInTimeStr (الموقع: GPS، متأخر: $isLate)",
                    "${employee.nameEn} checked in today at $checkInTimeStr via ${if (isQr) "QR Code" else "GPS"} (Late: $isLate)"
                )

                sendNotification(
                    "تسجيل حضور ناجح",
                    "Check-In Successful",
                    "تم تسجيل حضورك عند الساعة $checkInTimeStr. ${if (isLate) "أنت متأخر بـ $lateMinutes دقيقة" else "يوم عمل موفق!"}",
                    "Recorded check-in at $checkInTimeStr. ${if (isLate) "You are late by $lateMinutes mins" else "Have a productive day!"}",
                    if (isLate) "warning" else "success"
                )
            }
        }
    }

    fun checkOut(employee: Employee, lat: Double, lng: Double, isQr: Boolean = false, forceOutOfBounds: Boolean = false) {
        viewModelScope.launch {
            val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val checkOutTimeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

            val record = repository.getAttendanceForEmployeeOnDate(employee.id, todayDate)
            if (record == null) {
                sendNotification(
                    "لم يتم تسجيل حضور",
                    "No Check-In Found",
                    "يجب تسجيل حضورك أولاً قبل تسجيل الانصراف",
                    "You must check-in first before checking out",
                    "danger"
                )
                return@launch
            }

            if (record.checkOutTime != null) {
                sendNotification(
                    "تم تسجيل الانصراف مسبقاً",
                    "Already Checked Out",
                    "لقد قمت بتسجيل الانصراف اليوم بالفعل عند الساعة ${record.checkOutTime}",
                    "You have already recorded check-out today at ${record.checkOutTime}",
                    "warning"
                )
                return@launch
            }

            // Calculate hours worked
            val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            val inTime = timeFormatter.parse(record.checkInTime)
            val outTime = timeFormatter.parse(checkOutTimeStr)

            var hours = 8.0 // default
            if (inTime != null && outTime != null) {
                val diffMs = outTime.time - inTime.time
                hours = diffMs.toDouble() / (1000 * 60 * 60)
            }

            // Check if early out or overtime
            val config = companyConfig.value ?: CompanyConfig(
                companyNameAr = "نيكسورا للحلول الذكية",
                companyNameEn = "Nexora Smart Solutions",
                workingHoursStart = "08:00",
                workingHoursEnd = "16:00",
                weekendDays = "Friday,Saturday",
                gpsLatitude = 24.7136,
                gpsLongitude = 46.6753,
                gpsRadiusMeters = 200.0
            )

            // Determine if out of bounds
            val results = FloatArray(1)
            android.location.Location.distanceBetween(
                config.gpsLatitude,
                config.gpsLongitude,
                lat,
                lng,
                results
            )
            val distance = results[0].toDouble()
            val isInside = distance <= config.gpsRadiusMeters

            // Find department schedule for this employee
            val allSchedules = repository.allDepartmentSchedules.first()
            val deptSchedule = allSchedules.find {
                it.departmentId.equals(employee.departmentEn, ignoreCase = true) ||
                it.departmentId.equals(employee.departmentAr, ignoreCase = true) ||
                it.departmentNameEn.equals(employee.departmentEn, ignoreCase = true) ||
                it.departmentNameAr.equals(employee.departmentAr, ignoreCase = true)
            }
            val endHoursStr = deptSchedule?.workingHoursEnd ?: config.workingHoursEnd

            val hmFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())
            val outTimeHM = hmFormatter.parse(checkOutTimeStr.substring(0, 5))
            val workingHoursEnd = hmFormatter.parse(endHoursStr)

            var isEarlyOut = false
            var isOvertime = false
            var overtimeMinutes = 0

            if (outTimeHM != null && workingHoursEnd != null) {
                val diffMs = outTimeHM.time - workingHoursEnd.time
                if (diffMs < 0) {
                    isEarlyOut = true
                } else if (diffMs > 0) {
                    isOvertime = true
                    overtimeMinutes = (diffMs / (60 * 1000)).toInt()
                }
            }

            val updatedRecord = record.copy(
                checkOutTime = checkOutTimeStr,
                checkOutLat = lat,
                checkOutLng = lng,
                workingHours = Math.round(hours * 100) / 100.0,
                isEarlyOut = isEarlyOut,
                isOvertime = isOvertime,
                overtimeMinutes = overtimeMinutes
            )

            repository.insertAttendance(updatedRecord)

            if (!isInside) {
                logActivity(
                    "تسجيل انصراف خارج النطاق",
                    "Out of Bounds Check Out",
                    "قام ${employee.nameAr} بتسجيل انصراف خارج النطاق الجغرافي المعتمد بمقدار ${"%.1f".format(distance)} متر",
                    "${employee.nameEn} checked out outside company geofence by ${"%.1f".format(distance)} meters"
                )

                sendNotification(
                    "تسجيل انصراف خارج النطاق الجغرافي",
                    "Out of Bounds Check-Out",
                    "تم تسجيل انصرافك استثنائياً خارج النطاق الجغرافي المعتمد. تم إرسال تنبيه للمدير.",
                    "Your check-out was registered as an out-of-bounds exception. An alert has been sent to the manager.",
                    "warning"
                )

                // Send manager internal notification
                sendNotification(
                    "تسجيل انصراف خارج النطاق",
                    "Out of Bounds Check-Out Alert",
                    "تنبيه: سجل ${employee.nameAr} انصرافه خارج النطاق الجغرافي المعتمد بمقدار ${"%.1f".format(distance)} متر.",
                    "Alert: Employee ${employee.nameEn} registered check-out outside the company geofence by ${"%.1f".format(distance)} meters.",
                    "danger"
                )

                // Send manager email alert
                val emailSubject = "تنبيه هام: تسجيل انصراف خارج النطاق - الموظف: ${employee.nameEn}"
                val emailBody = """
                    مرحباً بك في نظام Nexora للمراقبة الجغرافية،
                    
                    لقد تم رصد عملية تسجيل انصراف خارج النطاق الجغرافي المسموح به للشركة:
                    
                    - الموظف: ${employee.nameAr} (${employee.nameEn})
                    - الرقم الوظيفي: ${employee.employeeCode}
                    - خط العرض: $lat
                    - خط الطول: $lng
                    - المسافة الفعلية عن المقر المعتمد: ${"%.1f".format(distance)} متر (الحد الأقصى المسموح به: ${config.gpsRadiusMeters} متر)
                    - الوقت والتاريخ: $todayDate في تمام الساعة $checkOutTimeStr
                    
                    تم تسجيل هذه الحالة كتنبيه أمني أوتوماتيكي في النظام وإرساله للمراجعة والاعتماد.
                    
                    ---
                    Nexora Intelligent Geofencing Monitor
                """.trimIndent()
                sendEmail("admin@nexora.com", emailSubject, emailBody)
            } else {
                logActivity(
                    "تسجيل انصراف",
                    "Check Out Recorded",
                    "قام ${employee.nameAr} بتسجيل انصرافه عند الساعة $checkOutTimeStr (ساعات العمل: ${updatedRecord.workingHours}، عبر ${if (isQr) "رمز QR" else "الموقع الجغرافي"})",
                    "${employee.nameEn} checked out at $checkOutTimeStr via ${if (isQr) "QR Code" else "GPS"} (Worked: ${updatedRecord.workingHours} hrs)"
                )

                sendNotification(
                    "تسجيل انصراف ناجح",
                    "Check-Out Successful",
                    "تم تسجيل الانصراف بنجاح عند الساعة $checkOutTimeStr. ساعات العمل الإجمالية اليوم: ${updatedRecord.workingHours} ساعة",
                    "Check-out registered successfully at $checkOutTimeStr. Total working hours today: ${updatedRecord.workingHours} hrs",
                    "success"
                )
            }
        }
    }

    // Leave Request Actions
    fun submitLeave(
        employee: Employee,
        leaveTypeAr: String,
        leaveTypeEn: String,
        startDate: String,
        endDate: String,
        days: Int,
        reason: String
    ) {
        viewModelScope.launch {
            val requestedDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val request = LeaveRequest(
                employeeId = employee.id,
                employeeCode = employee.employeeCode,
                employeeNameAr = employee.nameAr,
                employeeNameEn = employee.nameEn,
                leaveTypeAr = leaveTypeAr,
                leaveTypeEn = leaveTypeEn,
                startDate = startDate,
                endDate = endDate,
                daysCount = days,
                reason = reason,
                status = "Pending",
                requestedDate = requestedDate
            )
            repository.insertLeaveRequest(request)

            logActivity(
                "طلب إجازة جديد",
                "Leave Requested",
                "قدم ${employee.nameAr} طلب إجازة $leaveTypeAr لمدة $days يوم تبدأ من $startDate",
                "${employee.nameEn} submitted $leaveTypeEn request for $days days starting $startDate"
            )

            sendNotification(
                "تم تقديم طلب الإجازة",
                "Leave Request Submitted",
                "تم إرسال طلب إجازتك ($leaveTypeAr) بنجاح للإدارة للمراجعة",
                "Your leave request ($leaveTypeEn) has been sent to HR management for review",
                "info"
            )

            // Send notification specifically for Manager / Admin
            sendNotification(
                "طلب إجازة جديد معلق للمراجعة",
                "New Pending Leave Request",
                "قدم ${employee.nameAr} طلب إجازة $leaveTypeAr لمدة $days يوم، يرجى المراجعة والاعتماد",
                "Employee ${employee.nameEn} submitted a leave request ($leaveTypeEn) for $days days. Please review.",
                "warning"
            )

            // Send email notification specifically for Manager
            val emailSubject = "طلب إجازة جديد معلق للمراجعة - ${employee.nameEn}"
            val emailBody = """
                مرحباً بك في نظام Nexora للموارد البشرية،
                
                لقد تم تقديم طلب إجازة جديد يتطلب مراجعتك واعتمادك الفوري:
                
                - الموظف: ${employee.nameAr} (${employee.nameEn})
                - الرقم الوظيفي: ${employee.employeeCode}
                - نوع الإجازة: $leaveTypeAr ($leaveTypeEn)
                - الفترة الزمنية: من $startDate إلى $endDate ($days يوم)
                - سبب الإجازة: ${if (reason.isBlank()) "لم يتم تحديد سبب" else reason}
                
                يرجى الانتقال إلى شاشة "الإجازات" في لوحة إدارة الموظفين لمراجعة الطلب واتخاذ قرار القبول أو الرفض.
                
                ---
                Nexora Smart Solutions HR System
            """.trimIndent()
            sendEmail("admin@nexora.com", emailSubject, emailBody)
        }
    }

    fun insertPerformanceEvaluation(evaluation: PerformanceEvaluation) {
        viewModelScope.launch {
            repository.insertPerformanceEvaluation(evaluation)
            logActivity(
                "تقييم أداء جديد",
                "Performance Evaluated",
                "تم تسجيل تقييم أداء لموظف بمعدل ${evaluation.averageRating}",
                "A performance evaluation was registered for an employee with rating ${evaluation.averageRating}"
            )
            sendNotification(
                "تقييم أداء جديد",
                "New Performance Evaluation",
                "تم إصدار تقييم أداء جديد لـ NX-${evaluation.employeeId.takeLast(3)}",
                "A new performance evaluation has been issued for NX-${evaluation.employeeId.takeLast(3)}",
                "info"
            )
        }
    }

    fun updatePerformanceEvaluation(evaluation: PerformanceEvaluation) {
        viewModelScope.launch {
            repository.updatePerformanceEvaluation(evaluation)
            logActivity(
                "تحديث تقييم الأداء",
                "Performance Evaluation Updated",
                "تم تحديث تقييم أداء لموظف بمعدل ${evaluation.averageRating}",
                "Updated performance evaluation for an employee with rating ${evaluation.averageRating}"
            )
        }
    }

    fun deletePerformanceEvaluation(id: Long) {
        viewModelScope.launch {
            repository.deletePerformanceEvaluationById(id)
            logActivity(
                "حذف تقييم أداء",
                "Performance Evaluation Deleted",
                "تم حذف تقييم أداء بنجاح",
                "A performance evaluation was deleted successfully"
            )
        }
    }

    fun insertAnnouncement(announcement: Announcement) {
        viewModelScope.launch {
            repository.insertAnnouncement(announcement)
            logActivity(
                "إعلان جديد",
                "New Announcement",
                "تم نشر إعلان جديد بعنوان: ${announcement.titleAr}",
                "A new announcement was posted with title: ${announcement.titleEn}"
            )
            sendNotification(
                "إعلان شركة جديد",
                "New Company Announcement",
                "إعلان جديد: ${announcement.titleAr}",
                "New announcement: ${announcement.titleEn}",
                "info"
            )
        }
    }

    fun updateAnnouncement(announcement: Announcement) {
        viewModelScope.launch {
            repository.updateAnnouncement(announcement)
            logActivity(
                "تحديث إعلان",
                "Announcement Updated",
                "تم تحديث إعلان: ${announcement.titleAr}",
                "An announcement was updated: ${announcement.titleEn}"
            )
        }
    }

    fun deleteAnnouncement(id: Long) {
        viewModelScope.launch {
            repository.deleteAnnouncementById(id)
            logActivity(
                "حذف إعلان",
                "Announcement Deleted",
                "تم حذف إعلان بنجاح",
                "An announcement was deleted successfully"
            )
        }
    }

    fun approveRejectLeave(request: LeaveRequest, approved: Boolean, comment: String?) {
        viewModelScope.launch {
            val newStatus = if (approved) "Approved" else "Rejected"
            val updated = request.copy(status = newStatus, managerComment = comment)
            repository.updateLeaveRequest(updated)

            val actionAr = if (approved) "موافقة على إجازة" else "رفض إجازة"
            val actionEn = if (approved) "Leave Approved" else "Leave Rejected"
            val detailsAr = "تمت الموافقة على طلب إجازة ${request.employeeNameAr} ($newStatus) - التعليق: $comment"
            val detailsEn = "Leave request of ${request.employeeNameEn} was $newStatus - Comment: $comment"

            logActivity(actionAr, actionEn, detailsAr, detailsEn)

            sendNotification(
                if (approved) "تمت الموافقة على إجازتك!" else "تم رفض طلب إجازتك",
                if (approved) "Leave Approved!" else "Leave Request Rejected",
                "طلب إجازتك للـ ${request.leaveTypeAr} من تاريخ ${request.startDate} تم $newStatus. ${if (comment != null) "تعليق المدير: $comment" else ""}",
                "Your request for ${request.leaveTypeEn} starting ${request.startDate} was $newStatus. ${if (comment != null) "Manager: $comment" else ""}",
                if (approved) "success" else "danger"
            )
        }
    }

    fun deleteLeaveRequest(request: LeaveRequest) {
        viewModelScope.launch {
            repository.deleteLeaveRequestById(request.id)
            logActivity(
                "حذف طلب إجازة",
                "Delete Leave Request",
                "تم حذف طلب إجازة الموظف ${request.employeeNameAr} (${request.startDate})",
                "Deleted leave request of ${request.employeeNameEn} (${request.startDate})"
            )
        }
    }

    // Payroll Administration Actions
    fun generatePayrolls(monthYear: String) {
        viewModelScope.launch {
            val list = employees.value
            if (list.isEmpty()) {
                sendNotification(
                    "فشل توليد الرواتب",
                    "Payroll Generation Failed",
                    "لا يوجد موظفون في النظام لتوليد رواتبهم",
                    "There are no employees in the system to calculate payroll for",
                    "danger"
                )
                return@launch
            }

            var count = 0
            list.forEach { emp ->
                if (emp.status == "Active") {
                    val basic = emp.basicSalary
                    val allowance = emp.allowances
                    val bonuses = 0.0 // can be customized
                    val taxes = basic * 0.10 // simulated 10%
                    val deductions = 0.0
                    val net = basic + allowance + bonuses - deductions - taxes

                    val payroll = Payroll(
                        employeeId = emp.id,
                        employeeCode = emp.employeeCode,
                        employeeNameAr = emp.nameAr,
                        employeeNameEn = emp.nameEn,
                        departmentAr = emp.departmentAr,
                        departmentEn = emp.departmentEn,
                        monthYear = monthYear,
                        basicSalary = basic,
                        allowances = allowance,
                        bonuses = bonuses,
                        deductions = deductions,
                        taxes = taxes,
                        netSalary = net,
                        status = "Pending"
                    )
                    repository.insertPayroll(payroll)
                    count++
                }
            }

            logActivity(
                "مسيرات الرواتب",
                "Payroll Generated",
                "تم توليد مسير الرواتب لـ $count موظف لشهر $monthYear",
                "Generated payrolls for $count employees for month $monthYear"
            )

            sendNotification(
                "توليد رواتب ناجح",
                "Payroll Generated",
                "تم احتساب مسيرات الرواتب لشهر $monthYear لـ $count موظف بنجاح",
                "Successfully calculated payroll for $count active employees for $monthYear",
                "success"
            )
        }
    }

    fun payEmployeePayroll(payroll: Payroll) {
        viewModelScope.launch {
            val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val updated = payroll.copy(status = "Paid", payDate = todayDate)
            repository.updatePayroll(updated)

            logActivity(
                "صرف راتب",
                "Salary Disbursed",
                "تم صرف راتب شهر ${payroll.monthYear} للموظف ${payroll.employeeNameAr} بقيمة صافية ${payroll.netSalary} ريال",
                "Paid net salary of ${payroll.netSalary} SAR to ${payroll.employeeNameEn} for month ${payroll.monthYear}"
            )

            sendNotification(
                "صرف راتب",
                "Salary Paid",
                "تم إيداع صافي راتبك لشهر ${payroll.monthYear} بقيمة ${payroll.netSalary} ريال في حسابك بنجاح",
                "Your net salary for month ${payroll.monthYear} of ${payroll.netSalary} SAR has been successfully paid",
                "success"
            )
        }
    }

    // Company Configurations
    fun updateOfficeConfig(config: CompanyConfig) {
        viewModelScope.launch {
            repository.insertCompanyConfig(config)
            logActivity(
                "تحديث إعدادات الشركة",
                "Update Office Settings",
                "تم تعديل ساعات العمل الرسمية (${config.workingHoursStart} - ${config.workingHoursEnd}) والموقع الجغرافي",
                "Updated official working hours (${config.workingHoursStart} - ${config.workingHoursEnd}) and office coordinates"
            )
            sendNotification(
                "تم تحديث الإعدادات",
                "Settings Updated",
                "تم حفظ وتحديث إعدادات أوقات الدوام والمقر بنجاح",
                "Office working hours and location GPS coordinates have been updated",
                "success"
            )
        }
    }

    fun updateDepartmentSchedule(schedule: DepartmentSchedule) {
        viewModelScope.launch {
            repository.insertDepartmentSchedule(schedule)
            logActivity(
                "تحديث جدول القسم",
                "Update Department Schedule",
                "تم تحديث أوقات العمل لقسم ${schedule.departmentNameAr} (${schedule.workingHoursStart} - ${schedule.workingHoursEnd}) والراحة الأسبوعية: ${schedule.weekendDays}",
                "Updated working hours for ${schedule.departmentNameEn} department (${schedule.workingHoursStart} - ${schedule.workingHoursEnd}) and weekend days: ${schedule.weekendDays}"
            )
            sendNotification(
                "تحديث جدول القسم",
                "Department Schedule Updated",
                "تم تحديث جدول أوقات العمل وعطلات قسم ${schedule.departmentNameAr} بنجاح",
                "Schedules and weekly holidays for ${schedule.departmentNameEn} department have been updated successfully",
                "success"
            )
        }
    }

    fun deleteDepartmentSchedule(deptId: String, nameAr: String, nameEn: String) {
        viewModelScope.launch {
            repository.deleteDepartmentSchedule(deptId)
            logActivity(
                "حذف جدول القسم",
                "Delete Department Schedule",
                "تم حذف ساعات العمل المخصصة لقسم $nameAr والرجوع إلى أوقات عمل الشركة الافتراضية",
                "Deleted custom work schedule for department $nameEn. Reverting to default company working hours"
            )
            sendNotification(
                "حذف جدول القسم",
                "Department Schedule Deleted",
                "تم حذف أوقات العمل المخصصة لقسم $nameAr بنجاح",
                "Custom schedule for $nameEn has been deleted successfully",
                "info"
            )
        }
    }

    // DB Backup and Restore Simulation
    fun backupDatabase() {
        viewModelScope.launch {
            logActivity(
                "نسخ احتياطي للنظام",
                "Database Backup",
                "تم إنشاء نسخة احتياطية آمنة لقاعدة بيانات نيكسورا في السحابة المحلية بنجاح",
                "Created secure database backup for Nexora HR to localized cloud storage successfully"
            )
            sendNotification(
                "نسخة احتياطية ناجحة",
                "Backup Successful",
                "تم إنشاء النسخة الاحتياطية بنجاح وحفظها كملف مشفر",
                "Database backup created successfully and saved as encrypted file",
                "success"
            )
        }
    }

    fun restoreDatabase() {
        viewModelScope.launch {
            logActivity(
                "استعادة النظام",
                "Database Restore",
                "تم استعادة قاعدة بيانات النظام من آخر نسخة احتياطية ناجحة",
                "Restored system database from the latest successful backup point"
            )
            sendNotification(
                "تم استعادة النظام بنجاح",
                "System Restored Successfully",
                "تم استرداد كافة السجلات والموظفين وحالة الحضور بنجاح",
                "All employee database records and attendance logs restored successfully",
                "success"
            )
        }
    }

    // Preseed mock data if empty
    private fun seedDataIfEmpty() {
        viewModelScope.launch {
            // Seed Company Config if missing
            val currentConfig = repository.companyConfig.first()
            if (currentConfig == null) {
                val defaultConfig = CompanyConfig(
                    id = 1,
                    companyNameAr = "مجموعة نيكسورا القابضة",
                    companyNameEn = "Nexora Holding Group",
                    workingHoursStart = "08:00",
                    workingHoursEnd = "16:00",
                    weekendDays = "Friday,Saturday",
                    gpsLatitude = 24.7136, // Riyadh
                    gpsLongitude = 46.6753,
                    gpsRadiusMeters = 200.0
                )
                repository.insertCompanyConfig(defaultConfig)
            }

            // Seed Department Schedules if missing
            val currentSchedules = repository.allDepartmentSchedules.first()
            if (currentSchedules.isEmpty()) {
                val defaultSchedules = listOf(
                    DepartmentSchedule("HR", "الموارد البشرية", "Human Resources", "08:00", "16:00", "Friday,Saturday"),
                    DepartmentSchedule("IT", "تقنية المعلومات", "Information Technology", "09:00", "17:00", "Friday,Saturday"),
                    DepartmentSchedule("Finance", "المالية", "Finance", "08:00", "16:30", "Friday,Saturday"),
                    DepartmentSchedule("Operations", "التشغيل والعمليات", "Operations", "07:30", "15:30", "Friday,Saturday")
                )
                defaultSchedules.forEach { repository.insertDepartmentSchedule(it) }
            }

            // Check if employees exist to seed the rest
            val currentEmps = repository.allEmployees.first()
            if (currentEmps.isNotEmpty()) return@launch

            // 2. Insert Seed Employees
            val seedEmployees = listOf(
                Employee(
                    id = "emp-001",
                    employeeCode = "NX-001",
                    nameAr = "أحمد محمد العتيبي",
                    nameEn = "Ahmed Mohammed Al-Otaibi",
                    nationalId = "1098234512",
                    departmentAr = "الموارد البشرية",
                    departmentEn = "Human Resources",
                    jobTitleAr = "مدير الموارد البشرية",
                    jobTitleEn = "HR Manager",
                    branchAr = "الفرع الرئيسي - الرياض",
                    branchEn = "Main Branch - Riyadh",
                    managerName = "المدير العام",
                    email = "ahmed.o@nexora.com",
                    phone = "0501234567",
                    address = "الرياض، حي الصحافة",
                    basicSalary = 12500.0,
                    allowances = 2500.0,
                    birthDate = "1988-05-12",
                    hireDate = "2022-01-15",
                    status = "Active",
                    qualification = "ماجستير إدارة موارد بشرية",
                    skills = "الإدارة، حل المشكلات، التوظيف، تخطيط الرواتب",
                    qrCodeContent = "NXHR-NX-001-emp-001"
                ),
                Employee(
                    id = "emp-002",
                    employeeCode = "NX-002",
                    nameAr = "سارة فهد الشمري",
                    nameEn = "Sara Fahad Al-Shammari",
                    nationalId = "1056723489",
                    departmentAr = "تقنية المعلومات",
                    departmentEn = "Information Technology",
                    jobTitleAr = "مطور تطبيقات جوال",
                    jobTitleEn = "Mobile Apps Developer",
                    branchAr = "فرع المنطقة الغربية - جدة",
                    branchEn = "Western Branch - Jeddah",
                    managerName = "أحمد محمد العتيبي",
                    email = "sara.s@nexora.com",
                    phone = "0539876543",
                    address = "جدة، حي الروضة",
                    basicSalary = 14000.0,
                    allowances = 3000.0,
                    birthDate = "1994-09-22",
                    hireDate = "2023-03-01",
                    status = "Active",
                    qualification = "بكالوريوس علوم حاسب",
                    skills = "Kotlin, Flutter, Android, Jetpack Compose, Git",
                    qrCodeContent = "NXHR-NX-002-emp-002"
                ),
                Employee(
                    id = "emp-003",
                    employeeCode = "NX-003",
                    nameAr = "فيصل عبد الرحمن الدوسري",
                    nameEn = "Faisal Abdulrahman Al-Dossari",
                    nationalId = "1077884455",
                    departmentAr = "المالية",
                    departmentEn = "Finance",
                    jobTitleAr = "رئيس الحسابات",
                    jobTitleEn = "Chief Accountant",
                    branchAr = "الفرع الرئيسي - الرياض",
                    branchEn = "Main Branch - Riyadh",
                    managerName = "المدير العام",
                    email = "faisal.d@nexora.com",
                    phone = "0544556677",
                    address = "الرياض، حي الملقا",
                    basicSalary = 11000.0,
                    allowances = 1500.0,
                    birthDate = "1990-11-04",
                    hireDate = "2021-08-10",
                    status = "Active",
                    qualification = "بكالوريوس محاسبة وتمويل",
                    skills = "موازنة مالية، إكسل المتقدم، الضرائب، التدقيق",
                    qrCodeContent = "NXHR-NX-003-emp-003"
                ),
                Employee(
                    id = "emp-004",
                    employeeCode = "NX-004",
                    nameAr = "ماجد عبد الله الحربي",
                    nameEn = "Majed Abdullah Al-Harbi",
                    nationalId = "1044332211",
                    departmentAr = "التشغيل والعمليات",
                    departmentEn = "Operations",
                    jobTitleAr = "مشرف لوجستي",
                    jobTitleEn = "Logistics Supervisor",
                    branchAr = "فرع المنطقة الشرقية - الدمام",
                    branchEn = "Eastern Branch - Dammam",
                    managerName = "أحمد محمد العتيبي",
                    email = "majed.h@nexora.com",
                    phone = "0555669911",
                    address = "الدمام، حي الشاطئ",
                    basicSalary = 8500.0,
                    allowances = 1200.0,
                    birthDate = "1993-02-15",
                    hireDate = "2024-02-01",
                    status = "Active",
                    qualification = "دبلوم إدارة إمداد",
                    skills = "إدارة المخازن، التوصيل، تنسيق الموردين",
                    qrCodeContent = "NXHR-NX-004-emp-004"
                )
            )

            seedEmployees.forEach { repository.insertEmployee(it) }

            // 3. Insert Seed Attendance (Logs for the last 2 days)
            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val calendar = Calendar.getInstance()

            // Yesterday record
            calendar.add(Calendar.DAY_OF_YEAR, -1)
            val yesterdayStr = formatter.format(calendar.time)

            val attendanceYesterday = listOf(
                Attendance(
                    employeeId = "emp-001",
                    employeeCode = "NX-001",
                    employeeNameAr = "أحمد محمد العتيبي",
                    employeeNameEn = "Ahmed Mohammed Al-Otaibi",
                    date = yesterdayStr,
                    checkInTime = "07:55:12",
                    checkOutTime = "16:05:30",
                    checkInLat = 24.7138,
                    checkInLng = 46.6755,
                    checkOutLat = 24.7139,
                    checkOutLng = 46.6756,
                    workingHours = 8.15,
                    isLate = false,
                    lateMinutes = 0,
                    isEarlyOut = false,
                    isOvertime = true,
                    overtimeMinutes = 5,
                    status = "Present"
                ),
                Attendance(
                    employeeId = "emp-002",
                    employeeCode = "NX-002",
                    employeeNameAr = "سارة فهد الشمري",
                    employeeNameEn = "Sara Fahad Al-Shammari",
                    date = yesterdayStr,
                    checkInTime = "08:15:40",
                    checkOutTime = "16:30:10",
                    checkInLat = 24.7135,
                    checkInLng = 46.6752,
                    checkOutLat = 24.7136,
                    checkOutLng = 46.6753,
                    workingHours = 8.24,
                    isLate = true,
                    lateMinutes = 15,
                    isEarlyOut = false,
                    isOvertime = true,
                    overtimeMinutes = 30,
                    status = "Late"
                ),
                Attendance(
                    employeeId = "emp-003",
                    employeeCode = "NX-003",
                    employeeNameAr = "فيصل عبد الرحمن الدوسري",
                    employeeNameEn = "Faisal Abdulrahman Al-Dossari",
                    date = yesterdayStr,
                    checkInTime = "08:00:15",
                    checkOutTime = "16:00:00",
                    checkInLat = 24.7136,
                    checkInLng = 46.6753,
                    checkOutLat = 24.7136,
                    checkOutLng = 46.6753,
                    workingHours = 8.0,
                    isLate = false,
                    lateMinutes = 0,
                    isEarlyOut = false,
                    isOvertime = false,
                    overtimeMinutes = 0,
                    status = "Present"
                )
            )
            attendanceYesterday.forEach { repository.insertAttendance(it) }

            // 4. Seed Leave Requests
            val leaves = listOf(
                LeaveRequest(
                    employeeId = "emp-002",
                    employeeCode = "NX-002",
                    employeeNameAr = "سارة فهد الشمري",
                    employeeNameEn = "Sara Fahad Al-Shammari",
                    leaveTypeAr = "إجازة سنوية",
                    leaveTypeEn = "Annual Leave",
                    startDate = "2026-07-10",
                    endDate = "2026-07-15",
                    daysCount = 5,
                    reason = "إجازة عائلية للسفر",
                    status = "Pending",
                    requestedDate = yesterdayStr
                ),
                LeaveRequest(
                    employeeId = "emp-004",
                    employeeCode = "NX-004",
                    employeeNameAr = "ماجد عبد الله الحربي",
                    employeeNameEn = "Majed Abdullah Al-Harbi",
                    leaveTypeAr = "إجازة مرضية",
                    leaveTypeEn = "Sick Leave",
                    startDate = "2026-06-20",
                    endDate = "2026-06-22",
                    daysCount = 2,
                    reason = "مراجعة طبيب الأسنان ووعكة صحية",
                    status = "Approved",
                    requestedDate = "2026-06-19",
                    managerComment = "مع التمنيات بالشفاء العاجل"
                )
            )
            leaves.forEach { repository.insertLeaveRequest(it) }

            // 5. Seed Payrolls
            val payrollsSeed = listOf(
                Payroll(
                    employeeId = "emp-001",
                    employeeCode = "NX-001",
                    employeeNameAr = "أحمد محمد العتيبي",
                    employeeNameEn = "Ahmed Mohammed Al-Otaibi",
                    departmentAr = "الموارد البشرية",
                    departmentEn = "Human Resources",
                    monthYear = "2026-05",
                    basicSalary = 12500.0,
                    allowances = 2500.0,
                    bonuses = 500.0,
                    deductions = 0.0,
                    taxes = 1250.0,
                    netSalary = 14250.0,
                    status = "Paid",
                    payDate = "2026-05-28"
                ),
                Payroll(
                    employeeId = "emp-002",
                    employeeCode = "NX-002",
                    employeeNameAr = "سارة فهد الشمري",
                    employeeNameEn = "Sara Fahad Al-Shammari",
                    departmentAr = "تقنية المعلومات",
                    departmentEn = "Information Technology",
                    monthYear = "2026-05",
                    basicSalary = 14000.0,
                    allowances = 3000.0,
                    bonuses = 0.0,
                    deductions = 200.0,
                    taxes = 1400.0,
                    netSalary = 15400.0,
                    status = "Paid",
                    payDate = "2026-05-28"
                )
            )
            payrollsSeed.forEach { repository.insertPayroll(it) }

            // 6. Seed Audit Logs
            val initialLogs = listOf(
                AuditLog(
                    actionAr = "تهيئة النظام وقاعدة البيانات",
                    actionEn = "System Database Initialized",
                    detailsAr = "تم إنشاء قاعدة البيانات المحلية وإدراج سجلات الموظفين الافتراضية بنجاح",
                    detailsEn = "Local database successfully initialized with demo employees and default parameters",
                    userName = "النظام",
                    userRole = "System"
                )
            )
            initialLogs.forEach { repository.insertAuditLog(it) }

            // 7. Seed Performance Evaluations
            val evaluationsSeed = listOf(
                PerformanceEvaluation(
                    employeeId = "emp-002",
                    evaluatorId = "emp-001",
                    evaluatorName = "أحمد محمد العتيبي",
                    evaluationPeriod = "June 2026",
                    evaluationDate = "2026-06-25",
                    productivityRating = 5,
                    qualityRating = 5,
                    attendanceRating = 4,
                    collaborationRating = 5,
                    initiativeRating = 4,
                    averageRating = 4.6f,
                    comments = "مطور متميز في تطبيقات الجوال وله مبادرات رائعة في تحسين واجهات المستخدم وأداء التطبيق.",
                    managementNotes = "تعتبر ركيزة أساسية في القسم الفني ويقترح ترقيتها في الربع القادم.",
                    employeeFeedback = "شكراً جزيلاً لثقة الإدارة الكريمة، وسأواصل تقديم أفضل ما لدي للارتقاء بالنظام."
                ),
                PerformanceEvaluation(
                    employeeId = "emp-003",
                    evaluatorId = "emp-001",
                    evaluatorName = "أحمد محمد العتيبي",
                    evaluationPeriod = "June 2026",
                    evaluationDate = "2026-06-24",
                    productivityRating = 4,
                    qualityRating = 4,
                    attendanceRating = 5,
                    collaborationRating = 4,
                    initiativeRating = 4,
                    averageRating = 4.2f,
                    comments = "أداء مستقر وملتزم جداً بمواعيد العمل والحضور ومستويات دقة متميزة في العمليات.",
                    managementNotes = "عنصر ملتزم جداً ومتعاون.",
                    employeeFeedback = ""
                )
            )
            evaluationsSeed.forEach { repository.insertPerformanceEvaluation(it) }

            // 8. Seed Announcements
            val announcementsSeed = listOf(
                Announcement(
                    titleAr = "إجازة عيد الأضحى المبارك ١٤٤٧هـ",
                    titleEn = "Eid Al-Adha Holiday 1447H",
                    contentAr = "تهنئكم إدارة الشركة بقرب حلول عيد الأضحى المبارك. ونود الإحاطة بأن إجازة العيد الرسمية ستبدأ من نهاية عمل يوم الخميس 9 ذو الحجة وتستمر حتى نهاية يوم الأربعاء 15 ذو الحجة. على أن يستأنف العمل يوم الخميس بمشيئة الله.",
                    contentEn = "The company management congratulates you on the upcoming Eid Al-Adha. We would like to inform you that the official Eid holiday will start from the end of business on Thursday, Dhu al-Hijjah 9, and continue until Wednesday, Dhu al-Hijjah 15. Work will resume on Thursday.",
                    postedDate = "2026-06-28 09:00",
                    authorNameAr = "أحمد محمد العتيبي (المدير الإداري)",
                    authorNameEn = "Ahmed Mohammed Al-Otaibi (HR Director)",
                    priority = "Urgent"
                ),
                Announcement(
                    titleAr = "صيانة وتحديث النظام السحابي للشركة",
                    titleEn = "Company Cloud System Maintenance",
                    contentAr = "يرجى العلم بأنه سيتم إجراء صيانة دورية مجدولة لخوادم الشركة وأنظمة شؤون الموظفين يوم السبت القادم من الساعة 11 مساءً وحتى 2 صباحاً. قد يتأثر تسجيل الدخول للنظام مؤقتاً خلال هذه الفترة.",
                    contentEn = "Please be informed that a scheduled system maintenance will be performed on our cloud servers next Saturday from 11 PM to 2 AM. System login may be temporarily affected during this period.",
                    postedDate = "2026-06-27 15:30",
                    authorNameAr = "قسم تقنية المعلومات",
                    authorNameEn = "IT Department",
                    priority = "Important"
                ),
                Announcement(
                    titleAr = "إطلاق منصة Nexora الذكية الجديدة للموارد البشرية",
                    titleEn = "Launch of Nexora Smart HR Platform",
                    contentAr = "يسعدنا الإعلان عن الإطلاق الرسمي لمنصة Nexora المتكاملة لإدارة الموارد البشرية. تتيح لكم هذه المنصة تتبع الحضور والانصراف، وتقديم طلبات الإجازات، ومراجعة سجلات الرواتب وتقييمات الأداء بمرونة تامة. نتمنى لكم تجربة متميزة!",
                    contentEn = "We are thrilled to announce the official launch of Nexora, our all-in-one HR management platform. This platform allows you to track attendance, apply for leaves, review payslips, and check performance evaluations seamlessly. Have a great experience!",
                    postedDate = "2026-06-25 08:00",
                    authorNameAr = "أحمد محمد العتيبي (المدير الإداري)",
                    authorNameEn = "Ahmed Mohammed Al-Otaibi (HR Director)",
                    priority = "Normal"
                )
            )
            announcementsSeed.forEach { repository.insertAnnouncement(it) }
        }
    }
}

// Simple Notification Model helper
@com.squareup.moshi.JsonClass(generateAdapter = true)
data class NotificationAlert(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val messageAr: String,
    val messageEn: String,
    val timestamp: String,
    val type: String, // info, success, warning, danger
    val actionableTab: String? = null
) {
    val bodyAr: String get() = messageAr
    val bodyEn: String get() = messageEn
}

// Simulated Sent Email model helper
@com.squareup.moshi.JsonClass(generateAdapter = true)
data class SentEmail(
    val id: String,
    val recipient: String,
    val subject: String,
    val body: String,
    val timestamp: Long
)
