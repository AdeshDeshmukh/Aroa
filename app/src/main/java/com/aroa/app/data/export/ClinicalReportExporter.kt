package com.aroa.app.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.aroa.app.domain.model.ClinicalReportSummary
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object ClinicalReportExporter {

    private const val REPORTS_PATH = "reports"
    private val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    internal val filesMutex = Mutex()

    private fun reportsDirectory(context: Context): File = File(context.cacheDir, REPORTS_PATH)

    fun generateClinicalPdf(context: Context, summary: ClinicalReportSummary): File {
        val reportDir = reportsDirectory(context).apply { mkdirs() }
        val pdfFile = File(reportDir, "Aroa_Clinical_Summary_${System.currentTimeMillis()}.pdf")

        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // Standard A4 (points)
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(30, 30, 30)
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val headerPaint = Paint().apply {
            color = Color.rgb(180, 50, 80) // Aroa Berry
            textSize = 12f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val bodyPaint = Paint().apply {
            color = Color.rgb(60, 60, 60)
            textSize = 10f
            isAntiAlias = true
        }

        val boldBodyPaint = Paint().apply {
            color = Color.rgb(30, 30, 30)
            textSize = 10f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val subtlePaint = Paint().apply {
            color = Color.rgb(120, 120, 120)
            textSize = 9f
            isAntiAlias = true
        }

        val boxPaint = Paint().apply {
            color = Color.rgb(245, 245, 248)
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val strokePaint = Paint().apply {
            color = Color.rgb(215, 215, 225)
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = true
        }

        val periodBarPaint = Paint().apply {
            color = Color.rgb(220, 70, 90) // Red/Rose for bleeding
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val cycleBarPaint = Paint().apply {
            color = Color.rgb(220, 220, 230) // Gray for rest of cycle
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        var y = 40f

        // Document Title & Metadata Header
        canvas.drawText("AROA CLINICAL WELLNESS SUMMARY", 40f, y, titlePaint)
        y += 18f
        canvas.drawText("Patient ID: ${summary.patientId}   •   Generated: ${summary.generatedDate.format(dateFormatter)}   •   Evaluation: Last ${summary.evaluationMonths} Months", 40f, y, subtlePaint)
        y += 16f

        // Clinical Notice Box
        val disclaimerRect = RectF(40f, y, 555f, y + 36f)
        canvas.drawRoundRect(disclaimerRect, 6f, 6f, boxPaint)
        canvas.drawRoundRect(disclaimerRect, 6f, 6f, strokePaint)
        canvas.drawText("CLINICAL CONSULTATION NOTICE:", 50f, y + 14f, headerPaint)
        canvas.drawText("Patient self-reported health record. Informational tool for clinical reference; does not constitute lab diagnosis.", 50f, y + 27f, bodyPaint)
        y += 50f

        // BLOCK 1: EXECUTIVE CYCLE STATS
        canvas.drawText("1. EXECUTIVE CYCLE VITAL METRICS", 40f, y, headerPaint)
        y += 10f

        val statBoxRect = RectF(40f, y, 555f, y + 74f)
        canvas.drawRoundRect(statBoxRect, 8f, 8f, boxPaint)
        canvas.drawRoundRect(statBoxRect, 8f, 8f, strokePaint)

        val col1 = 55f
        val col2 = 220f
        val col3 = 390f

        canvas.drawText("Average Cycle Length:", col1, y + 20f, subtlePaint)
        canvas.drawText(summary.averageCycleLength.daysLabel(), col1, y + 34f, boldBodyPaint)
        canvas.drawText(summary.minCycleLength?.let { "Range ${it}–${summary.maxCycleLength} days" } ?: "Range unavailable", col1, y + 48f, bodyPaint)
        canvas.drawText("${summary.lengthSampleCount} length samples", col1, y + 62f, subtlePaint)

        canvas.drawText("Average Bleeding Duration:", col2, y + 20f, subtlePaint)
        canvas.drawText(summary.averagePeriodDuration.daysLabel(), col2, y + 34f, boldBodyPaint)
        canvas.drawText("${summary.intermenstrualSpottingCount} spotting days", col2, y + 48f, bodyPaint)
        canvas.drawText("${summary.durationSampleCount} duration samples", col2, y + 62f, subtlePaint)

        canvas.drawText("Regularity Classification:", col3, y + 20f, subtlePaint)
        canvas.drawText(summary.regularity?.name?.replace('_', ' ') ?: "Insufficient data", col3, y + 34f, boldBodyPaint)
        val lmpText = summary.lastMenstrualPeriod?.format(dateFormatter) ?: "None recorded"
        canvas.drawText("Last Period (LMP): $lmpText", col3, y + 48f, bodyPaint)

        y += 90f

        // BLOCK 2: 6-MONTH VISUAL CYCLE STRIP
        canvas.drawText("2. LONGITUDINAL CYCLE HISTORY STRIP", 40f, y, headerPaint)
        y += 14f

        if (summary.cycleStrips.isEmpty()) {
            canvas.drawText("No completed cycles recorded in this evaluation window.", 40f, y + 15f, subtlePaint)
            y += 30f
        } else {
            summary.cycleStrips.take(6).forEach { strip ->
                val monthLabel = if (strip.isExcluded) "${strip.monthLabel}*" else strip.monthLabel
                canvas.drawText(monthLabel, 40f, y + 10f, boldBodyPaint)

                // Scale cycle bars: 1 day = ~8.5 points width
                val barStartX = 110f
                val totalWidth = strip.cycleLength?.let { (it * 8.5f).coerceIn(40f, 220f) } ?: 0f
                val periodWidth = strip.periodDuration?.let { (it * 8.5f).coerceIn(8f, 220f) } ?: 0f
                if (totalWidth > 0f) {
                    canvas.drawRoundRect(RectF(barStartX, y + 2f, barStartX + totalWidth, y + 12f), 3f, 3f, cycleBarPaint)
                }
                if (periodWidth > 0f) {
                    canvas.drawRoundRect(RectF(barStartX, y + 2f, barStartX + periodWidth, y + 12f), 3f, 3f, periodBarPaint)
                }

                val length = strip.cycleLength?.let { "${it}d cycle" } ?: "Cycle length unavailable"
                val duration = strip.periodDuration?.let { "${it}d bleeding" } ?: "Bleeding duration unavailable"
                canvas.drawText("$length · $duration", barStartX + maxOf(totalWidth, periodWidth) + 8f, y + 10f, subtlePaint)
                y += 20f
            }
            canvas.drawText("Red shows bleeding days. Gray shows cycle length. * Excluded from metrics.", 110f, y + 8f, subtlePaint)
            y += 24f
        }

        // BLOCK 3: SYMPTOM & PAIN SUMMARY
        canvas.drawText("3. REPORTED SYMPTOMS & PAIN FREQUENCY", 40f, y, headerPaint)
        y += 14f

        val sympBoxRect = RectF(40f, y, 555f, y + 151f)
        canvas.drawRoundRect(sympBoxRect, 8f, 8f, boxPaint)
        canvas.drawRoundRect(sympBoxRect, 8f, 8f, strokePaint)

        canvas.drawText("Symptom", 55f, y + 18f, boldBodyPaint)
        canvas.drawText("Logged days and cycles", 200f, y + 18f, boldBodyPaint)
        canvas.drawText("Observed Cycle Timing", 350f, y + 18f, boldBodyPaint)
        canvas.drawLine(50f, y + 24f, 545f, y + 24f, strokePaint)

        var sympY = y + 38f
        if (summary.topSymptoms.isEmpty()) {
            canvas.drawText("No symptoms logged in this date range.", 55f, sympY, subtlePaint)
        } else {
            summary.topSymptoms.take(6).forEach { symp ->
                canvas.drawText(symp.symptomName, 55f, sympY, bodyPaint)
                canvas.drawText(symp.frequencyLabel, 200f, sympY, bodyPaint)
                canvas.drawText(symp.timingSummary, 350f, sympY, bodyPaint)
                sympY += 18f
            }
        }
        y += 171f

        // BLOCK 4: CLINICIAN NOTES SECTION
        canvas.drawText("4. CLINICIAN ASSESSMENT & RECOMMENDATIONS", 40f, y, headerPaint)
        y += 12f
        val notesRect = RectF(40f, y, 555f, y + 80f)
        canvas.drawRoundRect(notesRect, 6f, 6f, boxPaint)
        canvas.drawRoundRect(notesRect, 6f, 6f, strokePaint)
        canvas.drawText("[ Reserved for clinician handwritten clinical notes, ultrasound findings, or prescription notes ]", 50f, y + 20f, subtlePaint)

        pdfDocument.finishPage(page)

        FileOutputStream(pdfFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return pdfFile
    }

    fun generateRawCsv(context: Context, summary: ClinicalReportSummary): File {
        val reportDir = reportsDirectory(context).apply { mkdirs() }
        val csvFile = File(reportDir, "Aroa_Cycle_History_${System.currentTimeMillis()}.csv")

        csvFile.bufferedWriter().use { writer ->
            writer.write("Cycle_Number,Month,Start_Date,End_Date,Bleeding_Duration_Days,Total_Cycle_Length_Days,Excluded\n")
            summary.cycleStrips.forEach { strip ->
                writer.write("${strip.cycleNumber},${strip.monthLabel.csvQuoted()},${strip.startDate},${strip.endDate ?: ""},${strip.periodDuration ?: ""},${strip.cycleLength ?: ""},${strip.isExcluded}\n")
            }
            writer.write("\n")
            writer.write("Symptom,Logged_Days,Affected_Recorded_Cycles,Observed_Timing\n")
            summary.topSymptoms.forEach { symp ->
                writer.write("${symp.symptomName.csvQuoted()},${symp.loggedDays},${symp.affectedCycles},${symp.timingSummary.csvQuoted()}\n")
            }
            writer.write("\nMetric,Value,Samples\n")
            writer.write("Average_Cycle_Length_Days,${summary.averageCycleLength ?: ""},${summary.lengthSampleCount}\n")
            writer.write("Average_Bleeding_Duration_Days,${summary.averagePeriodDuration ?: ""},${summary.durationSampleCount}\n")
        }

        return csvFile
    }

    fun shareReport(context: Context, file: File, mimeType: String, title: String = "Share Clinical Report") {
        val uri = reportUri(context, file)

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Aroa Clinical Cycle Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    internal suspend fun removeLocalReports(context: Context) = filesMutex.withLock {
        removeClinicalReportFiles(reportsDirectory(context)) {
            val reportsUri = Uri.Builder()
                .scheme("content")
                .authority("${context.packageName}.fileprovider")
                .appendPath(REPORTS_PATH)
                .build()
            context.revokeUriPermission(reportsUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun reportUri(context: Context, file: File) =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private fun Double?.daysLabel(): String =
    this?.let { String.format(Locale.US, "%.1f days", it) } ?: "Unavailable"

private fun String.csvQuoted(): String = "\"${replace("\"", "\"\"")}\""

internal fun removeClinicalReportFiles(directory: File, revokeReadGrants: () -> Unit) {
    revokeReadGrants()
    if (!directory.exists()) return
    check(!Files.isSymbolicLink(directory.toPath())) { "The report directory is unavailable" }
    for (file in checkNotNull(directory.listFiles())) {
        check(file.delete()) { "An app-owned report could not be removed" }
    }
    check(directory.delete()) { "The app-owned report directory could not be removed" }
}

