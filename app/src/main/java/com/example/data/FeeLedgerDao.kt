package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FeeLedgerDao {
    // Students
    @Query("SELECT * FROM students ORDER BY className ASC, section ASC, CAST(rollNumber AS INTEGER) ASC, name ASC")
    fun observeAllStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY id ASC")
    suspend fun getAllStudentsOnce(): List<StudentEntity>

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

    @Query("DELETE FROM students")
    suspend fun clearStudents()

    @Query("SELECT COUNT(*) FROM students")
    suspend fun countStudents(): Int

    // Fee Records
    @Query("SELECT * FROM fee_records ORDER BY monthKey DESC, id DESC")
    fun observeAllFeeRecords(): Flow<List<FeeRecordEntity>>

    @Query("SELECT * FROM fee_records ORDER BY id ASC")
    suspend fun getAllFeeRecordsOnce(): List<FeeRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeeRecord(record: FeeRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeeRecords(records: List<FeeRecordEntity>)

    @Query("DELETE FROM fee_records")
    suspend fun clearFeeRecords()

    // Payments
    @Query("SELECT * FROM payment_logs ORDER BY paidDate DESC, id DESC")
    fun observeAllPayments(): Flow<List<PaymentLogEntity>>

    @Query("SELECT * FROM payment_logs ORDER BY id ASC")
    suspend fun getAllPaymentsOnce(): List<PaymentLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<PaymentLogEntity>)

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
