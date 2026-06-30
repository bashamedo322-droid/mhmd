package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface EmployeeDao {

    // Employees
    @Query("SELECT * FROM employees ORDER BY employeeCode ASC")
    fun getAllEmployees(): Flow<List<Employee>>

    @Query("SELECT * FROM employees WHERE id = :id LIMIT 1")
    suspend fun getEmployeeById(id: String): Employee?

    @Query("SELECT * FROM employees WHERE employeeCode = :code LIMIT 1")
    suspend fun getEmployeeByCode(code: String): Employee?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmployee(employee: Employee)

    @Update
    suspend fun updateEmployee(employee: Employee)

    @Query("DELETE FROM employees WHERE id = :id")
    suspend fun deleteEmployeeById(id: String)

    // Attendance
    @Query("SELECT * FROM attendance ORDER BY date DESC, checkInTime DESC")
    fun getAllAttendance(): Flow<List<Attendance>>

    @Query("SELECT * FROM attendance WHERE employeeId = :employeeId ORDER BY date DESC, checkInTime DESC")
    fun getAttendanceForEmployee(employeeId: String): Flow<List<Attendance>>

    @Query("SELECT * FROM attendance WHERE date = :date")
    fun getAttendanceForDate(date: String): Flow<List<Attendance>>

    @Query("SELECT * FROM attendance WHERE employeeId = :employeeId AND date = :date LIMIT 1")
    suspend fun getAttendanceForEmployeeOnDate(employeeId: String, date: String): Attendance?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(attendance: Attendance)

    @Update
    suspend fun updateAttendance(attendance: Attendance)

    // Leave Requests
    @Query("SELECT * FROM leave_requests ORDER BY requestedDate DESC")
    fun getAllLeaveRequests(): Flow<List<LeaveRequest>>

    @Query("SELECT * FROM leave_requests WHERE employeeId = :employeeId ORDER BY requestedDate DESC")
    fun getLeaveRequestsForEmployee(employeeId: String): Flow<List<LeaveRequest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaveRequest(request: LeaveRequest)

    @Update
    suspend fun updateLeaveRequest(request: LeaveRequest)

    @Query("DELETE FROM leave_requests WHERE id = :id")
    suspend fun deleteLeaveRequestById(id: Long)

    // Payrolls
    @Query("SELECT * FROM payrolls ORDER BY monthYear DESC")
    fun getAllPayrolls(): Flow<List<Payroll>>

    @Query("SELECT * FROM payrolls WHERE employeeId = :employeeId ORDER BY monthYear DESC")
    fun getPayrollsForEmployee(employeeId: String): Flow<List<Payroll>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayroll(payroll: Payroll)

    @Update
    suspend fun updatePayroll(payroll: Payroll)

    // Audit Logs
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    fun getAllAuditLogs(): Flow<List<AuditLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLog)

    // Company Config
    @Query("SELECT * FROM company_config WHERE id = 1 LIMIT 1")
    fun getCompanyConfig(): Flow<CompanyConfig?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompanyConfig(config: CompanyConfig)

    // Department Schedules
    @Query("SELECT * FROM department_schedules ORDER BY departmentId ASC")
    fun getAllDepartmentSchedules(): Flow<List<DepartmentSchedule>>

    @Query("SELECT * FROM department_schedules WHERE departmentId = :deptId LIMIT 1")
    suspend fun getDepartmentSchedule(deptId: String): DepartmentSchedule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDepartmentSchedule(schedule: DepartmentSchedule)

    @Query("DELETE FROM department_schedules WHERE departmentId = :deptId")
    suspend fun deleteDepartmentSchedule(deptId: String)

    // Performance Evaluations
    @Query("SELECT * FROM performance_evaluations ORDER BY evaluationDate DESC")
    fun getAllPerformanceEvaluations(): Flow<List<PerformanceEvaluation>>

    @Query("SELECT * FROM performance_evaluations WHERE employeeId = :employeeId ORDER BY evaluationDate DESC")
    fun getPerformanceEvaluationsForEmployee(employeeId: String): Flow<List<PerformanceEvaluation>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPerformanceEvaluation(evaluation: PerformanceEvaluation)

    @Update
    suspend fun updatePerformanceEvaluation(evaluation: PerformanceEvaluation)

    @Query("DELETE FROM performance_evaluations WHERE id = :id")
    suspend fun deletePerformanceEvaluationById(id: Long)

    // Announcements
    @Query("SELECT * FROM announcements ORDER BY postedDate DESC")
    fun getAllAnnouncements(): Flow<List<Announcement>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(announcement: Announcement)

    @Update
    suspend fun updateAnnouncement(announcement: Announcement)

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteAnnouncementById(id: Long)
}
