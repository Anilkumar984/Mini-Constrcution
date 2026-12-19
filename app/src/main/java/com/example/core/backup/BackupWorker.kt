package com.example.core.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MiniConstructionApp
import com.example.core.common.TimezoneUtils
import com.example.core.domain.BackupSchedule
import com.example.core.domain.ReportAggregator
import com.example.core.export.ExportManager
import com.example.core.export.ExportPayload
import java.util.concurrent.TimeUnit

class BackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as? MiniConstructionApp)?.container ?: return Result.failure()
        val repo = container.repository
        val groupId = repo.currentGroupIdOnce() ?: return Result.success()
        val schedule = inputData.getString("schedule") ?: "AUTO_DAILY"
        val fileName = "mcz_backup_${TimezoneUtils.formatDate(TimezoneUtils.todayKolkata())}.xlsx"

        return runCatching {
            val snapshot = repo.loadSnapshotForExport(groupId)
            val summary = ReportAggregator.buildDashboard(
                toys = snapshot.toys,
                sessions = snapshot.sessions,
                payments = snapshot.payments,
                refunds = snapshot.refunds,
                expenses = snapshot.expenses
            )
            val bytes = ExportManager.buildXlsxBytes(
                ExportPayload(
                    businessName = snapshot.businessName,
                    reportLabel = "Scheduled Backup ($schedule)",
                    summary = summary,
                    toys = snapshot.toys,
                    sessions = snapshot.sessions,
                    payments = snapshot.payments,
                    expenses = snapshot.expenses,
                    members = snapshot.members,
                    auditLogs = snapshot.auditLogs
                )
            )
            ExportManager.writeExportFile(applicationContext, fileName, bytes, isBackup = true)
            repo.logBackupSafe(schedule, "SUCCESS", fileName, "DEVICE_BACKUP", null)
            Result.success()
        }.getOrElse { err ->
            repo.logBackupSafe(schedule, "FAILED", fileName, "DEVICE_BACKUP", err.message)
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK = "mcz_scheduled_backup"

        fun schedule(context: Context, schedule: BackupSchedule) {
            val wm = WorkManager.getInstance(context)
            if (schedule == BackupSchedule.MANUAL) {
                wm.cancelUniqueWork(UNIQUE_WORK)
                return
            }
            val intervalDays = when (schedule) {
                BackupSchedule.DAILY -> 1L
                BackupSchedule.WEEKLY -> 7L
                BackupSchedule.MONTHLY -> 30L
                BackupSchedule.MANUAL -> return
            }
            val req = PeriodicWorkRequestBuilder<BackupWorker>(intervalDays, TimeUnit.DAYS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setInputData(androidx.work.workDataOf("schedule" to "AUTO_${schedule.name}"))
                .build()
            wm.enqueueUniquePeriodicWork(UNIQUE_WORK, ExistingPeriodicWorkPolicy.UPDATE, req)
        }
    }
}
