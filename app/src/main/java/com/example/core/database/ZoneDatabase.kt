package com.example.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ZoneDao {
    @Query("SELECT * FROM cached_toys WHERE groupId = :groupId AND isArchived = 0 ORDER BY toyCode ASC, name ASC")
    fun observeToys(groupId: String): Flow<List<CachedToy>>

    @Query("SELECT * FROM cached_sessions WHERE groupId = :groupId ORDER BY startedAt DESC")
    fun observeSessions(groupId: String): Flow<List<CachedSession>>

    @Query("SELECT * FROM cached_payments WHERE groupId = :groupId ORDER BY paidAt DESC")
    fun observePayments(groupId: String): Flow<List<CachedPayment>>

    @Query("SELECT * FROM cached_refunds WHERE groupId = :groupId ORDER BY refundedAt DESC")
    fun observeRefunds(groupId: String): Flow<List<CachedRefund>>

    @Query("SELECT * FROM cached_expenses WHERE groupId = :groupId ORDER BY expenseDate DESC, createdAt DESC")
    fun observeExpenses(groupId: String): Flow<List<CachedExpense>>

    @Query("SELECT * FROM cached_members WHERE groupId = :groupId ORDER BY role ASC, displayName ASC")
    fun observeMembers(groupId: String): Flow<List<CachedGroupMember>>

    @Query("SELECT * FROM cached_audit_logs WHERE groupId = :groupId ORDER BY createdAt DESC LIMIT 200")
    fun observeAuditLogs(groupId: String): Flow<List<CachedAuditLog>>

    @Query("SELECT * FROM cached_backup_logs WHERE groupId = :groupId ORDER BY createdAt DESC LIMIT 100")
    fun observeBackupLogs(groupId: String): Flow<List<CachedBackupLog>>

    @Query("SELECT * FROM pending_drafts WHERE groupId = :groupId ORDER BY createdAtEpochMs DESC")
    fun observeDrafts(groupId: String): Flow<List<PendingDraft>>

    @Query("DELETE FROM cached_toys WHERE groupId = :groupId")
    suspend fun clearToys(groupId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertToys(items: List<CachedToy>)

    @Transaction
    suspend fun replaceToys(groupId: String, items: List<CachedToy>) {
        clearToys(groupId)
        insertToys(items)
    }

    @Query("DELETE FROM cached_sessions WHERE groupId = :groupId")
    suspend fun clearSessions(groupId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(items: List<CachedSession>)

    @Transaction
    suspend fun replaceSessions(groupId: String, items: List<CachedSession>) {
        clearSessions(groupId)
        insertSessions(items)
    }

    @Query("DELETE FROM cached_payments WHERE groupId = :groupId")
    suspend fun clearPayments(groupId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(items: List<CachedPayment>)

    @Transaction
    suspend fun replacePayments(groupId: String, items: List<CachedPayment>) {
        clearPayments(groupId)
        insertPayments(items)
    }

    @Query("DELETE FROM cached_refunds WHERE groupId = :groupId")
    suspend fun clearRefunds(groupId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRefunds(items: List<CachedRefund>)

    @Transaction
    suspend fun replaceRefunds(groupId: String, items: List<CachedRefund>) {
        clearRefunds(groupId)
        insertRefunds(items)
    }

    @Query("DELETE FROM cached_expenses WHERE groupId = :groupId")
    suspend fun clearExpenses(groupId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(items: List<CachedExpense>)

    @Transaction
    suspend fun replaceExpenses(groupId: String, items: List<CachedExpense>) {
        clearExpenses(groupId)
        insertExpenses(items)
    }

    @Query("DELETE FROM cached_members WHERE groupId = :groupId")
    suspend fun clearMembers(groupId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(items: List<CachedGroupMember>)

    @Transaction
    suspend fun replaceMembers(groupId: String, items: List<CachedGroupMember>) {
        clearMembers(groupId)
        insertMembers(items)
    }

    @Query("DELETE FROM cached_audit_logs WHERE groupId = :groupId")
    suspend fun clearAuditLogs(groupId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(items: List<CachedAuditLog>)

    @Transaction
    suspend fun replaceAuditLogs(groupId: String, items: List<CachedAuditLog>) {
        clearAuditLogs(groupId)
        insertAuditLogs(items)
    }

    @Query("DELETE FROM cached_backup_logs WHERE groupId = :groupId")
    suspend fun clearBackupLogs(groupId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackupLogs(items: List<CachedBackupLog>)

    @Transaction
    suspend fun replaceBackupLogs(groupId: String, items: List<CachedBackupLog>) {
        clearBackupLogs(groupId)
        insertBackupLogs(items)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDraft(draft: PendingDraft)

    @Query("DELETE FROM pending_drafts WHERE id = :id")
    suspend fun deleteDraft(id: String)

    @Query("SELECT * FROM cached_toys WHERE groupId = :groupId AND isArchived = 0")
    suspend fun getToysOnce(groupId: String): List<CachedToy>

    @Query("SELECT * FROM cached_sessions WHERE groupId = :groupId ORDER BY startedAt DESC")
    suspend fun getSessionsOnce(groupId: String): List<CachedSession>

    @Query("SELECT * FROM cached_payments WHERE groupId = :groupId ORDER BY paidAt DESC")
    suspend fun getPaymentsOnce(groupId: String): List<CachedPayment>

    @Query("SELECT * FROM cached_refunds WHERE groupId = :groupId ORDER BY refundedAt DESC")
    suspend fun getRefundsOnce(groupId: String): List<CachedRefund>

    @Query("SELECT * FROM cached_expenses WHERE groupId = :groupId ORDER BY expenseDate DESC")
    suspend fun getExpensesOnce(groupId: String): List<CachedExpense>

    @Query("SELECT * FROM cached_members WHERE groupId = :groupId")
    suspend fun getMembersOnce(groupId: String): List<CachedGroupMember>

    @Query("SELECT * FROM cached_audit_logs WHERE groupId = :groupId ORDER BY createdAt DESC LIMIT 500")
    suspend fun getAuditLogsOnce(groupId: String): List<CachedAuditLog>

    @Query("DELETE FROM cached_toys")
    suspend fun wipeToys()

    @Query("DELETE FROM cached_sessions")
    suspend fun wipeSessions()

    @Query("DELETE FROM cached_payments")
    suspend fun wipePayments()

    @Query("DELETE FROM cached_refunds")
    suspend fun wipeRefunds()

    @Query("DELETE FROM cached_expenses")
    suspend fun wipeExpenses()

    @Query("DELETE FROM cached_members")
    suspend fun wipeMembers()

    @Query("DELETE FROM cached_audit_logs")
    suspend fun wipeAuditLogs()

    @Query("DELETE FROM cached_backup_logs")
    suspend fun wipeBackupLogs()

    @Transaction
    suspend fun wipeAllCaches() {
        wipeToys()
        wipeSessions()
        wipePayments()
        wipeRefunds()
        wipeExpenses()
        wipeMembers()
        wipeAuditLogs()
        wipeBackupLogs()
    }
}

@Database(
    entities = [
        CachedToy::class,
        CachedSession::class,
        CachedPayment::class,
        CachedRefund::class,
        CachedExpense::class,
        CachedGroupMember::class,
        CachedAuditLog::class,
        CachedBackupLog::class,
        PendingDraft::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ZoneDatabase : RoomDatabase() {
    abstract fun zoneDao(): ZoneDao
}
