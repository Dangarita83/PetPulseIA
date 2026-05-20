package com.proyecto.petpulseia.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.proyecto.petpulseia.data.AgendaEvent
import com.proyecto.petpulseia.data.DailyLog
import com.proyecto.petpulseia.data.MedicalTimelineHelper
import com.proyecto.petpulseia.data.PetContextHelper
import com.proyecto.petpulseia.data.DailyWalkInsights
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.VetExpenseSummary
import com.proyecto.petpulseia.walks.formatWalkDuration
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MedicalReportExporter {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 40f
    private const val LINE = 16f

    fun export(
        context: Context,
        pet: PetProfile,
        dailyLogs: List<DailyLog>,
        agendaEvents: List<AgendaEvent>,
        days: Int = 30
    ): Result<File> = runCatching {
        val cutoff = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_YEAR, -days)
        }
        val recentLogs = dailyLogs
            .filter { log ->
                try {
                    val d = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(log.date)
                    d != null && !d.before(cutoff.time)
                } catch (_: Exception) {
                    true
                }
            }
            .sortedByDescending { it.date }
        val recentEvents = agendaEvents
            .filter { it.date >= SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cutoff.time) }
            .sortedBy { it.date }

        val lines = buildReportLines(pet, recentLogs, recentEvents, days)
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        val file = File(dir, "Reporte_${pet.name}_$stamp.pdf")

        val doc = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas
        var y = MARGIN + 20f
        val paintTitle = Paint().apply {
            textSize = 18f
            isFakeBoldText = true
        }
        val paintBody = Paint().apply { textSize = 11f }
        val paintSmall = Paint().apply {
            textSize = 9f
            color = 0xFF666666.toInt()
        }

        fun newPageIfNeeded() {
            if (y > PAGE_H - MARGIN - LINE) {
                doc.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create()
                page = doc.startPage(pageInfo)
                canvas = page.canvas
                y = MARGIN
            }
        }

        fun drawLine(text: String, paint: Paint = paintBody) {
            newPageIfNeeded()
            val wrapped = wrapText(text, paint, PAGE_W - 2 * MARGIN)
            wrapped.forEach { line ->
                newPageIfNeeded()
                canvas.drawText(line, MARGIN, y, paint)
                y += LINE
            }
        }

        drawLine("PetPulse IA — Expediente veterinario", paintTitle)
        drawLine("Generado: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())}", paintSmall)
        y += 8f
        drawLine("Paciente: ${pet.name} · ${pet.species} · ${pet.breed}")
        drawLine("Edad: ${PetContextHelper.formatAge(pet.birthDate)} · Peso: ${pet.weight ?: "S/R"} kg")
        drawLine("Grupo sanguíneo: ${pet.bloodType ?: "S/R"}")
        drawLine("Microchip: ${pet.microchipId ?: "No registrado"}")
        if (!pet.passportId.isNullOrBlank()) {
            drawLine("Pasaporte: ${pet.passportId}")
        }
        drawLine("Veterinario: ${pet.vetName ?: "No registrado"} · Vacunas: ${pet.completedVaccines.size}")
        y += 8f

        drawLine("RESUMEN (${days} días)", paintTitle)
        drawLine(PetContextHelper.buildRichPetSummary(pet, recentLogs))
        y += 8f

        val concernDays = MedicalTimelineHelper.consecutiveConcernDays(recentLogs)
        if (concernDays >= 2) {
            drawLine("⚠ Alerta: $concernDays días seguidos con ánimo bajo o apetito reducido.", paintBody)
        }

        drawLine("ACTIVIDAD Y PASOS (PODÓMETRO)", paintTitle)
        val walkSummary = DailyWalkInsights.buildSummary(pet, recentLogs)
        val walkInsight = DailyWalkInsights.medicalInsight(pet, recentLogs)
        drawLine("Hoy: ~${walkSummary.todaySteps} pasos · Objetivo orientativo: ~${walkSummary.suggestedDailyTarget}/día")
        drawLine("Semana: total ${walkSummary.weekTotalSteps} pasos, promedio ~${walkSummary.weekAverageSteps} (${walkSummary.daysWithWalk} días con paseo)")
        drawLine("Tendencia: ${walkSummary.trendVsPriorWeek}")
        drawLine("Lectura clínica: ${walkInsight.activityLevel}")
        walkInsight.diagnosticNotes.forEach { drawLine("• $it", paintSmall) }
        if (walkSummary.last7Days.isNotEmpty()) {
            walkSummary.last7Days.forEach { day ->
                drawLine("${day.dateLabel}: ~${day.steps} pasos (${formatWalkDuration(day.durationSeconds)})", paintSmall)
            }
        }
        y += 8f

        drawLine("BITÁCORA RECIENTE", paintTitle)
        if (recentLogs.isEmpty()) {
            drawLine("Sin registros en el período.")
        } else {
            recentLogs.take(20).forEach { log ->
                drawLine("${log.date} — ${log.mood}, apetito ${log.appetite}, actividad ${log.activity}" +
                    (log.temperature?.let { ", ${it}°C" } ?: "") +
                    (log.notes.takeIf { it.isNotBlank() }?.let { ". $it" } ?: ""))
            }
        }
        y += 8f

        drawLine("CITAS Y CONTROLES", paintTitle)
        if (recentEvents.isEmpty()) {
            drawLine("Sin citas en el período.")
        } else {
            recentEvents.forEach { ev ->
                drawLine("${ev.date} ${ev.time} — ${ev.type}: ${ev.title} (${ev.location})")
            }
        }
        y += 8f

        drawLine("ANTECEDENTES CLÍNICOS", paintTitle)
        if (pet.medicalHistory.isEmpty()) {
            drawLine("Sin antecedentes registrados.")
        } else {
            pet.medicalHistory.takeLast(15).forEach { r ->
                drawLine("${r.date} [${r.recordType}]: ${r.description}")
            }
        }
        y += 8f

        drawLine("MEDICACIÓN ACTIVA", paintTitle)
        val activeMeds = pet.medications.filter { it.active }
        if (activeMeds.isEmpty()) {
            drawLine("Ninguna.")
        } else {
            activeMeds.forEach { m ->
                drawLine("${m.name} — ${m.dose} · ${m.schedule}")
            }
        }
        y += 8f

        drawLine("GASTOS VETERINARIOS (mes actual)", paintTitle)
        val monthSummary = VetExpenseSummary.currentMonth(pet.vetExpenses)
        drawLine("Total ${monthSummary.monthLabel}: ${VetExpenseSummary.formatAmount(monthSummary.total)} (${monthSummary.count} registros)")
        if (monthSummary.expenses.isEmpty()) {
            drawLine("Sin gastos este mes.")
        } else {
            monthSummary.expenses.take(12).forEach { exp ->
                drawLine("${exp.date} — ${exp.type}: ${exp.title} — ${VetExpenseSummary.formatAmount(exp.amount)}")
            }
        }
        val periodExpenses = pet.vetExpenses.filter { exp ->
            try {
                val d = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(exp.date)
                d != null && !d.before(cutoff.time)
            } catch (_: Exception) {
                true
            }
        }
        if (periodExpenses.size > monthSummary.expenses.size) {
            y += 4f
            drawLine("GASTOS EN EL PERIODO ($days días)", paintTitle)
            val periodTotal = periodExpenses.sumOf { it.amount.toDouble() }.toFloat()
            drawLine("Total período: ${VetExpenseSummary.formatAmount(periodTotal)}")
            periodExpenses.sortedByDescending { it.date }.take(10).forEach { exp ->
                drawLine("${exp.date} — ${exp.title}: ${VetExpenseSummary.formatAmount(exp.amount)}")
            }
        }
        y += 12f
        drawLine("Este documento es orientativo. No sustituye diagnóstico veterinario.", paintSmall)

        doc.finishPage(page)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        file
    }

    fun sharePdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir expediente"))
    }

    private fun buildReportLines(
        pet: PetProfile,
        logs: List<DailyLog>,
        events: List<AgendaEvent>,
        days: Int
    ): List<String> = emptyList()

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val test = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(test) <= maxWidth) {
                current = test
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        return if (lines.isEmpty()) listOf(text) else lines
    }
}
