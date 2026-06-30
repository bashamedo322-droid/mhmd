package com.example.data.repository

import com.example.data.local.EmployeeDao
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

class HRRepository(private val employeeDao: EmployeeDao) {

    // Employees
    val allEmployees: Flow<List<Employee>> = employeeDao.getAllEmployees()

    suspend fun getEmployeeById(id: String): Employee? = employeeDao.getEmployeeById(id)
    suspend fun getEmployeeByCode(code: String): Employee? = employeeDao.getEmployeeByCode(code)
    suspend fun insertEmployee(employee: Employee) = employeeDao.insertEmployee(employee)
    suspend fun updateEmployee(employee: Employee) = employeeDao.updateEmployee(employee)
    suspend fun deleteEmployeeById(id: String) = employeeDao.deleteEmployeeById(id)

    // Attendance
    val allAttendance: Flow<List<Attendance>> = employeeDao.getAllAttendance()

    fun getAttendanceForEmployee(employeeId: String): Flow<List<Attendance>> = 
        employeeDao.getAttendanceForEmployee(employeeId)

    fun getAttendanceForDate(date: String): Flow<List<Attendance>> = 
        employeeDao.getAttendanceForDate(date)

    suspend fun getAttendanceForEmployeeOnDate(employeeId: String, date: String): Attendance? = 
        employeeDao.getAttendanceForEmployeeOnDate(employeeId, date)

    suspend fun insertAttendance(attendance: Attendance) = employeeDao.insertAttendance(attendance)
    suspend fun updateAttendance(attendance: Attendance) = employeeDao.updateAttendance(attendance)

    // Leaves
    val allLeaveRequests: Flow<List<LeaveRequest>> = employeeDao.getAllLeaveRequests()

    fun getLeaveRequestsForEmployee(employeeId: String): Flow<List<LeaveRequest>> = 
        employeeDao.getLeaveRequestsForEmployee(employeeId)

    suspend fun insertLeaveRequest(request: LeaveRequest) = employeeDao.insertLeaveRequest(request)
    suspend fun updateLeaveRequest(request: LeaveRequest) = employeeDao.updateLeaveRequest(request)
    suspend fun deleteLeaveRequestById(id: Long) = employeeDao.deleteLeaveRequestById(id)

    // Payrolls
    val allPayrolls: Flow<List<Payroll>> = employeeDao.getAllPayrolls()

    fun getPayrollsForEmployee(employeeId: String): Flow<List<Payroll>> = 
        employeeDao.getPayrollsForEmployee(employeeId)

    suspend fun insertPayroll(payroll: Payroll) = employeeDao.insertPayroll(payroll)
    suspend fun updatePayroll(payroll: Payroll) = employeeDao.updatePayroll(payroll)

    // Audit Logs
    val allAuditLogs: Flow<List<AuditLog>> = employeeDao.getAllAuditLogs()
    suspend fun insertAuditLog(log: AuditLog) = employeeDao.insertAuditLog(log)

    // Company Config
    val companyConfig: Flow<CompanyConfig?> = employeeDao.getCompanyConfig()
    suspend fun insertCompanyConfig(config: CompanyConfig) = employeeDao.insertCompanyConfig(config)

    // Department Schedules
    val allDepartmentSchedules: Flow<List<DepartmentSchedule>> = employeeDao.getAllDepartmentSchedules()
    suspend fun getDepartmentSchedule(deptId: String): DepartmentSchedule? = employeeDao.getDepartmentSchedule(deptId)
    suspend fun insertDepartmentSchedule(schedule: DepartmentSchedule) = employeeDao.insertDepartmentSchedule(schedule)
    suspend fun deleteDepartmentSchedule(deptId: String) = employeeDao.deleteDepartmentSchedule(deptId)

    // Performance Evaluations
    val allPerformanceEvaluations: Flow<List<PerformanceEvaluation>> = employeeDao.getAllPerformanceEvaluations()
    fun getPerformanceEvaluationsForEmployee(employeeId: String): Flow<List<PerformanceEvaluation>> = 
        employeeDao.getPerformanceEvaluationsForEmployee(employeeId)
    suspend fun insertPerformanceEvaluation(evaluation: PerformanceEvaluation) = 
        employeeDao.insertPerformanceEvaluation(evaluation)
    suspend fun updatePerformanceEvaluation(evaluation: PerformanceEvaluation) = 
        employeeDao.updatePerformanceEvaluation(evaluation)
    suspend fun deletePerformanceEvaluationById(id: Long) = 
        employeeDao.deletePerformanceEvaluationById(id)

    // Announcements
    val allAnnouncements: Flow<List<Announcement>> = employeeDao.getAllAnnouncements()
    suspend fun insertAnnouncement(announcement: Announcement) = employeeDao.insertAnnouncement(announcement)
    suspend fun updateAnnouncement(announcement: Announcement) = employeeDao.updateAnnouncement(announcement)
    suspend fun deleteAnnouncementById(id: Long) = employeeDao.deleteAnnouncementById(id)
}
