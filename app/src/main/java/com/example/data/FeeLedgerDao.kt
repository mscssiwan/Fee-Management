package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FeeLedgerDao {
    // Institutions
    @Query("SELECT * FROM institutions ORDER BY institutionName ASC")
    fun observeAllInstitutions(): Flow<List<InstitutionEntity>>

    @Query("SELECT * FROM institutions WHERE id = :id LIMIT 1")
    suspend fun getInstitutionById(id: Long): InstitutionEntity?

    @Query("SELECT * FROM institutions WHERE UPPER(institutionCode) = UPPER(:code) LIMIT 1")
    suspend fun getInstitutionByCode(code: String): InstitutionEntity?

    @Query("SELECT * FROM institutions WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getInstitutionByEmail(email: String): InstitutionEntity?

    @Query("SELECT * FROM institutions WHERE UPPER(institutionCode) = UPPER(:identifier) OR LOWER(email) = LOWER(:identifier) OR LOWER(adminUserId) = LOWER(:identifier) LIMIT 1")
    suspend fun findInstitutionForRecovery(identifier: String): InstitutionEntity?

    @Query("SELECT * FROM institutions WHERE LOWER(email) = LOWER(:identifier) OR LOWER(adminUserId) = LOWER(:identifier) OR UPPER(institutionCode) = UPPER(:identifier) LIMIT 1")
    suspend fun findInstitutionByAdminLogin(identifier: String): InstitutionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInstitution(institution: InstitutionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInstitution(institution: InstitutionEntity): Long

    @Update
    suspend fun updateInstitution(institution: InstitutionEntity)

    // Staff Accounts (Principal & Cashier)
    @Query("SELECT * FROM staff_accounts WHERE institutionId = :institutionId ORDER BY role ASC, fullName ASC")
    fun observeStaffForInstitution(institutionId: Long): Flow<List<StaffAccountEntity>>

    @Query("SELECT * FROM staff_accounts WHERE institutionId = :institutionId AND LOWER(userId) = LOWER(:userId) LIMIT 1")
    suspend fun getStaffByUserId(institutionId: Long, userId: String): StaffAccountEntity?

    @Query("SELECT * FROM staff_accounts ORDER BY institutionId ASC, role ASC")
    suspend fun getAllStaffOnce(): List<StaffAccountEntity>

    @Query("SELECT * FROM institutions ORDER BY id ASC")
    suspend fun getAllInstitutionsOnce(): List<InstitutionEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStaff(staff: StaffAccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaffBatch(staffList: List<StaffAccountEntity>)

    @Update
    suspend fun updateStaff(staff: StaffAccountEntity)

    @Query("UPDATE staff_accounts SET isActive = :isActive WHERE id = :staffId AND institutionId = :institutionId")
    suspend fun updateStaffActive(staffId: Long, institutionId: Long, isActive: Boolean)

    @Query("UPDATE staff_accounts SET passwordHash = :hash, passwordSalt = :salt WHERE id = :staffId AND institutionId = :institutionId")
    suspend fun updateStaffPassword(staffId: Long, institutionId: Long, hash: String, salt: String)

    @Query("DELETE FROM staff_accounts WHERE id = :staffId AND institutionId = :institutionId")
    suspend fun deleteStaff(staffId: Long, institutionId: Long)

    // Class & Section definitions (scoped by institutionId)
    @Query("SELECT * FROM class_sections WHERE institutionId = :institutionId ORDER BY className ASC, section ASC")
    fun observeClassSectionsByInstitution(institutionId: Long): Flow<List<ClassSectionEntity>>

    @Query("SELECT * FROM class_sections WHERE institutionId = :institutionId ORDER BY className ASC, section ASC")
    suspend fun getClassSectionsByInstitutionOnce(institutionId: Long): List<ClassSectionEntity>

    @Query("SELECT * FROM class_sections ORDER BY id ASC")
    suspend fun getAllClassSectionsOnce(): List<ClassSectionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertClassSection(classSection: ClassSectionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertClassSections(list: List<ClassSectionEntity>)

    @Update
    suspend fun updateClassSection(classSection: ClassSectionEntity)

    @Query("DELETE FROM class_sections WHERE id = :id AND institutionId = :institutionId")
    suspend fun deleteClassSection(id: Long, institutionId: Long)

    @Query("DELETE FROM class_sections WHERE institutionId = :institutionId")
    suspend fun clearClassSectionsForInstitution(institutionId: Long)

    // Students (scoped by institutionId)
    @Query("SELECT * FROM students WHERE institutionId = :institutionId ORDER BY className ASC, section ASC, CAST(rollNumber AS INTEGER) ASC, name ASC")
    fun observeStudentsByInstitution(institutionId: Long): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY id ASC")
    suspend fun getAllStudentsOnce(): List<StudentEntity>

    @Query("SELECT * FROM students WHERE institutionId = :institutionId ORDER BY id ASC")
    suspend fun getStudentsByInstitutionOnce(institutionId: Long): List<StudentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: StudentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudents(students: List<StudentEntity>): List<Long>

    @Update
    suspend fun updateStudent(student: StudentEntity)

    @Query("UPDATE students SET redListSelected = :selected WHERE id = :studentId")
    suspend fun updateRedListSelection(studentId: Long, selected: Boolean)

    @Query("UPDATE students SET redListSelected = :selected WHERE id IN (:studentIds)")
    suspend fun updateRedListSelectionBatch(studentIds: List<Long>, selected: Boolean)

    @Query("DELETE FROM students WHERE id = :studentId")
    suspend fun deleteStudent(studentId: Long)

    @Query("DELETE FROM students WHERE institutionId = :institutionId AND LOWER(className) = LOWER(:className) AND UPPER(section) = UPPER(:section)")
    suspend fun deleteStudentsByClassSection(institutionId: Long, className: String, section: String)

    @Query("UPDATE students SET monthlyFee = :monthlyFee WHERE institutionId = :institutionId AND LOWER(className) = LOWER(:className) AND UPPER(section) = UPPER(:section)")
    suspend fun updateMonthlyFeeForClassSection(institutionId: Long, className: String, section: String, monthlyFee: Double)

    @Query("DELETE FROM students WHERE institutionId = :institutionId")
    suspend fun clearStudentsForInstitution(institutionId: Long)

    @Query("DELETE FROM students")
    suspend fun clearStudents()

    @Query("SELECT COUNT(*) FROM students WHERE institutionId = :institutionId")
    suspend fun countStudentsForInstitution(institutionId: Long): Int

    // Fee Records (scoped by institutionId)
    @Query("SELECT * FROM fee_records WHERE institutionId = :institutionId ORDER BY monthKey DESC, id DESC")
    fun observeFeeRecordsByInstitution(institutionId: Long): Flow<List<FeeRecordEntity>>

    @Query("SELECT * FROM fee_records ORDER BY id ASC")
    suspend fun getAllFeeRecordsOnce(): List<FeeRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeeRecord(record: FeeRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeeRecords(records: List<FeeRecordEntity>)

    @Update
    suspend fun updateFeeRecord(record: FeeRecordEntity)

    @Query("DELETE FROM fee_records WHERE id = :feeId")
    suspend fun deleteFeeRecord(feeId: Long)

    @Query("DELETE FROM fee_records WHERE institutionId = :institutionId")
    suspend fun clearFeeRecordsForInstitution(institutionId: Long)

    @Query("DELETE FROM fee_records")
    suspend fun clearFeeRecords()

    // Payments (scoped by institutionId)
    @Query("SELECT * FROM payment_logs WHERE institutionId = :institutionId ORDER BY paidDate DESC, id DESC")
    fun observePaymentsByInstitution(institutionId: Long): Flow<List<PaymentLogEntity>>

    @Query("SELECT * FROM payment_logs ORDER BY id ASC")
    suspend fun getAllPaymentsOnce(): List<PaymentLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<PaymentLogEntity>)

    @Query("DELETE FROM payment_logs WHERE institutionId = :institutionId")
    suspend fun clearPaymentsForInstitution(institutionId: Long)

    @Query("DELETE FROM payment_logs")
    suspend fun clearPayments()

    @Query("DELETE FROM payment_logs WHERE id = :paymentId")
    suspend fun deletePayment(paymentId: Long)

    // Settings
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettingsOnce(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AppSettingsEntity)

    // Admin Updates
    @Query("SELECT * FROM admin_updates WHERE isActive = 1 ORDER BY publishedAt DESC, id DESC LIMIT 1")
    fun observeLatestAdminUpdate(): Flow<AdminUpdateEntity?>

    @Query("SELECT * FROM admin_updates ORDER BY publishedAt DESC, id DESC")
    fun observeAllAdminUpdates(): Flow<List<AdminUpdateEntity>>

    @Query("SELECT * FROM admin_updates ORDER BY publishedAt DESC, id DESC LIMIT 1")
    suspend fun getLatestAdminUpdateOnce(): AdminUpdateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdminUpdate(update: AdminUpdateEntity): Long

    @Query("UPDATE admin_updates SET isDismissed = 1 WHERE id = :id")
    suspend fun dismissAdminUpdate(id: Long)

    @Query("UPDATE admin_updates SET isActive = 0")
    suspend fun deactivateAllUpdates()

    @Query("DELETE FROM admin_updates")
    suspend fun clearAdminUpdates()
}
