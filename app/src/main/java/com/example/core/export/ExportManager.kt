package com.example.core.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.core.common.MoneyUtils
import com.example.core.common.TimezoneUtils
import com.example.core.domain.AuditLogRecord
import com.example.core.domain.DashboardSummary
import com.example.core.domain.ExpenseRecord
import com.example.core.domain.GroupMember
import com.example.core.domain.PaymentRecord
import com.example.core.domain.RentalSession
import com.example.core.domain.Toy
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExportPayload(
    val businessName: String,
    val reportLabel: String,
    val summary: DashboardSummary,
    val toys: List<Toy>,
    val sessions: List<RentalSession>,
    val payments: List<PaymentRecord>,
    val expenses: List<ExpenseRecord>,
    val members: List<GroupMember>,
    val auditLogs: List<AuditLogRecord>
)

/**
 * Generates RFC-4180 CSV files and genuine multi-sheet Excel (.xlsx) OOXML workbooks
 * with zero bloated third-party spreadsheet dependencies.
 *
 * Excel sheets included (7):
 *  1. Dashboard Summary
 *  2. Toy Inventory
 *  3. Sessions
 *  4. Payments
 *  5. Expenses
 *  6. Operators
 *  7. Audit History
 */
object ExportManager {

    fun buildCsvString(payload: ExportPayload): String {
        val sb = StringBuilder()
        fun row(vararg cols: Any?) {
            sb.append(cols.joinToString(",") { escapeCsv(it?.toString().orEmpty()) })
            sb.append("\r\n")
        }

        row("Mini Construction Zone Export", payload.businessName, payload.reportLabel, "Timezone: Asia/Kolkata")
        row()
        row("DASHBOARD SUMMARY")
        row("Metric", "Value")
        row("Today Collected (INR)", payload.summary.todayCollected.toPlainString())
        row("Today Refunds (INR)", payload.summary.todayRefunds.toPlainString())
        row("Today Expenses (INR)", payload.summary.todayExpenses.toPlainString())
        row("Net Collection (INR)", payload.summary.netCollection.toPlainString())
        row("Pending Payments (INR)", payload.summary.pendingPayments.toPlainString())
        row("Active Sessions", payload.summary.activeSessions)
        row("Completed Today", payload.summary.completedSessionsToday)
        row("Available Toys", payload.summary.availableToys)
        row("Occupied Toys", payload.summary.occupiedToys)
        row("Maintenance Toys", payload.summary.maintenanceToys)
        row()
        row("SESSIONS")
        row("Session ID", "Toy", "Customer", "Phone", "Operator", "Status", "Started (IST)", "Ended (IST)", "Billable Min", "Subtotal", "Discount", "Adjustment", "Total", "Paid", "Refunded", "Balance")
        payload.sessions.forEach { s ->
            row(
                s.id, s.snapToyName, s.customerName, s.customerPhone.orEmpty(), s.operatorName,
                s.status.label, TimezoneUtils.formatDateTime(s.startedAt), TimezoneUtils.formatDateTime(s.endedAt),
                s.billableMinutes, s.subtotalAmount, s.discountAmount, s.adjustmentAmount,
                s.totalAmount, s.paidAmount, s.refundedAmount, s.balanceAmount
            )
        }
        row()
        row("PAYMENTS")
        row("Payment ID", "Session ID", "Amount", "Method", "Type", "Operator", "Paid At (IST)", "Note")
        payload.payments.forEach { p ->
            row(p.id, p.sessionId, p.amount, p.paymentMethod.label, p.paymentType.label, p.operatorName, TimezoneUtils.formatDateTime(p.paidAt), p.referenceNote)
        }
        row()
        row("EXPENSES")
        row("Expense ID", "Date", "Category", "Description", "Amount", "Method", "Recorded By")
        payload.expenses.forEach { e ->
            row(e.id, e.expenseDate, e.category, e.description, e.amount, e.paymentMethod.label, e.recordedByName)
        }
        return sb.toString()
    }

    fun buildXlsxBytes(payload: ExportPayload): ByteArray {
        val sheets = listOf(
            "Dashboard Summary" to listOf(
                listOf("Metric", "Value", "Notes"),
                listOf("Business Name", payload.businessName, payload.reportLabel),
                listOf("Timezone", "Asia/Kolkata", "Generated ${TimezoneUtils.formatDate(TimezoneUtils.todayKolkata())}"),
                listOf("Today Collected", MoneyUtils.formatInr(payload.summary.todayCollected), "From payments ledger"),
                listOf("Today Refunds", MoneyUtils.formatInr(payload.summary.todayRefunds), "From refunds ledger"),
                listOf("Today Expenses", MoneyUtils.formatInr(payload.summary.todayExpenses), "From expenses table"),
                listOf("Net Collection", MoneyUtils.formatInr(payload.summary.netCollection), "Collected - Refunds - Expenses"),
                listOf("Pending Payments", MoneyUtils.formatInr(payload.summary.pendingPayments), "Unpaid completed balances"),
                listOf("Active Sessions", payload.summary.activeSessions.toString(), "Live or paused"),
                listOf("Completed Sessions Today", payload.summary.completedSessionsToday.toString(), ""),
                listOf("Available Toys", payload.summary.availableToys.toString(), ""),
                listOf("Occupied Toys", payload.summary.occupiedToys.toString(), ""),
                listOf("Maintenance Toys", payload.summary.maintenanceToys.toString(), "")
            ),
            "Toy Inventory" to buildList {
                add(listOf("Toy Code", "Toy Name", "Category", "Pricing Method", "Rate (INR)", "Min Charge", "Increment (m)", "Grace (m)", "Rounding", "Status", "Notes"))
                payload.toys.forEach { t ->
                    add(listOf(t.toyCode, t.name, t.category, t.pricingMethod.label, t.rentalRate.toString(), t.minimumCharge.toString(), t.billingIncrementMinutes.toString(), t.gracePeriodMinutes.toString(), t.roundingMode.label, t.status.label, t.maintenanceNotes))
                }
            },
            "Sessions" to buildList {
                add(listOf("Session ID", "Toy", "Customer", "Phone", "Operator", "Status", "Started (IST)", "Ended (IST)", "Billable Min", "Total (INR)", "Paid (INR)", "Refunded (INR)", "Balance (INR)"))
                payload.sessions.forEach { s ->
                    add(listOf(s.id, s.snapToyName, s.customerName, s.customerPhone.orEmpty(), s.operatorName, s.status.label, TimezoneUtils.formatDateTime(s.startedAt), TimezoneUtils.formatDateTime(s.endedAt), s.billableMinutes.toString(), s.totalAmount.toString(), s.paidAmount.toString(), s.refundedAmount.toString(), s.balanceAmount.toString()))
                }
            },
            "Payments" to buildList {
                add(listOf("Payment ID", "Session ID", "Amount (INR)", "Method", "Type", "Operator", "Paid At (IST)", "Note"))
                payload.payments.forEach { p ->
                    add(listOf(p.id, p.sessionId, p.amount.toString(), p.paymentMethod.label, p.paymentType.label, p.operatorName, TimezoneUtils.formatDateTime(p.paidAt), p.referenceNote))
                }
            },
            "Expenses" to buildList {
                add(listOf("Date", "Category", "Description", "Amount (INR)", "Method", "Recorded By"))
                payload.expenses.forEach { e ->
                    add(listOf(e.expenseDate, e.category, e.description, e.amount.toString(), e.paymentMethod.label, e.recordedByName))
                }
            },
            "Operators" to buildList {
                add(listOf("Name", "Email", "Role", "Active", "Joined (IST)"))
                payload.members.forEach { m ->
                    add(listOf(m.displayName, m.email, m.role.name, if (m.isActive) "Yes" else "No", TimezoneUtils.formatDateTime(m.joinedAt)))
                }
            },
            "Audit History" to buildList {
                add(listOf("Time (IST)", "Actor", "Action", "Entity", "Details"))
                payload.auditLogs.forEach { a ->
                    add(listOf(TimezoneUtils.formatDateTime(a.createdAt), a.actorName, a.action, a.entityType, a.detailsJson))
                }
            }
        )

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            fun put(path: String, content: String) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            put("[Content_Types].xml", contentTypesXml(sheets.size))
            put("_rels/.rels", rootRelsXml())
            put("xl/workbook.xml", workbookXml(sheets.map { it.first }))
            put("xl/_rels/workbook.xml.rels", workbookRelsXml(sheets.size))
            put("xl/styles.xml", stylesXml())
            sheets.forEachIndexed { idx, (_, rows) ->
                put("xl/worksheets/sheet${idx + 1}.xml", worksheetXml(rows))
            }
        }
        return baos.toByteArray()
    }

    fun writeExportFile(context: Context, fileName: String, bytes: ByteArray, isBackup: Boolean = false): File {
        val dir = File(if (isBackup) context.filesDir else context.cacheDir, if (isBackup) "backups" else "exports")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    private fun escapeXml(value: String): String =
        value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    private fun colLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.insert(0, ('A' + (n % 26)))
            n = n / 26 - 1
        }
        return sb.toString()
    }

    private fun contentTypesXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("</Types>")
    }

    private fun rootRelsXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
            """</Relationships>"""

    private fun workbookXml(names: List<String>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>""")
        names.forEachIndexed { i, name ->
            append("""<sheet name="${escapeXml(name.take(31))}" sheetId="${i + 1}" r:id="rId${i + 1}"/>""")
        }
        append("</sheets></workbook>")
    }

    private fun workbookRelsXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    private fun stylesXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
            """<fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font></fonts>""" +
            """<fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF1E242B"/></patternFill></fill></fills>""" +
            """<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>""" +
            """<cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/><xf numFmtId="0" fontId="1" fillId="2" borderId="0" applyFont="1" applyFill="1"/></cellXfs>""" +
            """</styleSheet>"""

    private fun worksheetXml(rows: List<List<String>>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rowNum = rIdx + 1
            val style = if (rIdx == 0) """ s="1"""" else ""
            append("""<row r="$rowNum">""")
            row.forEachIndexed { cIdx, cellValue ->
                val ref = "${colLetter(cIdx)}$rowNum"
                append("""<c r="$ref" t="inlineStr"$style><is><t xml:space="preserve">${escapeXml(cellValue)}</t></is></c>""")
            }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }
}
