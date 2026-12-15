package com.example.portability

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Xml
import com.example.domain.CalendarMath
import com.example.model.ActivityCategory
import com.example.model.ActivitySession
import com.example.model.DailyRecord
import com.example.model.ExportFormat
import com.example.model.ExportScope
import com.example.model.Goal
import com.example.model.GoalKind
import com.example.model.GoalPriority
import com.example.model.GoalStatus
import com.example.model.TaskItem
import com.example.model.TrackingType
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ImportPreviewTable(
    val fileName: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val suggestedDateCol: Int,
    val suggestedGoalCol: Int,
    val suggestedActualCol: Int,
    val suggestedTargetCol: Int,
    val suggestedNotesCol: Int
)

data class ValidatedImportResult(
    val newGoalsToCreate: List<Goal>,
    val recordsToInsert: List<DailyRecord>,
    val skippedDuplicates: Int,
    val invalidRows: Int,
    val sampleWarnings: List<String>
)

object PortabilityManager {

    fun parseFileForPreview(context: Context, uri: Uri, fileName: String): Result<ImportPreviewTable> {
        return try {
            val rows = if (fileName.endsWith(".xlsx", ignoreCase = true)) {
                readXlsxFirstSheet(context, uri)
            } else {
                readCsvRows(context, uri)
            }
            if (rows.isEmpty()) {
                return Result.failure(IllegalArgumentException("The selected file has no rows."))
            }
            val headers = rows.first().mapIndexed { i, cell -> cell.ifBlank { "Column ${i + 1}" } }
            val dataRows = rows.drop(1).filter { row -> row.any { it.isNotBlank() } }

            fun findCol(vararg keywords: String): Int {
                val idx = headers.indexOfFirst { h -> keywords.any { h.contains(it, ignoreCase = true) } }
                return idx
            }

            Result.success(
                ImportPreviewTable(
                    fileName = fileName,
                    headers = headers,
                    rows = dataRows,
                    suggestedDateCol = findCol("date", "day").coerceAtLeast(0),
                    suggestedGoalCol = findCol("goal", "habit", "activity", "title").let { if (it >= 0) it else 1.coerceAtMost(headers.lastIndex) },
                    suggestedActualCol = findCol("actual", "progress", "minutes", "value", "completed", "done").let { if (it >= 0) it else 2.coerceAtMost(headers.lastIndex) },
                    suggestedTargetCol = findCol("target", "goal_target"),
                    suggestedNotesCol = findCol("note", "comment", "remark")
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun validateMappedImport(
        preview: ImportPreviewTable,
        dateCol: Int,
        goalCol: Int,
        actualCol: Int,
        targetCol: Int,
        notesCol: Int,
        userId: String,
        existingGoals: List<Goal>,
        existingRecordIds: Set<String>
    ): ValidatedImportResult {
        val goalsByTitle = existingGoals.associateBy { it.title.trim().lowercase(Locale.US) }.toMutableMap()
        val newGoals = mutableListOf<Goal>()
        val records = mutableListOf<DailyRecord>()
        var skippedDuplicates = 0
        var invalidRows = 0
        val warnings = mutableListOf<String>()

        preview.rows.forEachIndexed { idx, row ->
            val rawDate = row.getOrNull(dateCol)?.trim().orEmpty()
            val normalizedDate = normalizeDate(rawDate)
            val goalName = row.getOrNull(goalCol)?.trim().orEmpty()
            val rawActual = row.getOrNull(actualCol)?.trim().orEmpty()

            if (normalizedDate == null || goalName.isBlank()) {
                invalidRows++
                if (warnings.size < 5) warnings.add("Row ${idx + 2}: invalid date '$rawDate' or empty goal")
                return@forEachIndexed
            }

            val parsedTarget = row.getOrNull(targetCol)?.toDoubleOrNull()?.coerceAtLeast(1.0)
            val parsedActual = parseActualValue(rawActual)
            if (parsedActual == null) {
                invalidRows++
                if (warnings.size < 5) warnings.add("Row ${idx + 2}: invalid completion value '$rawActual'")
                return@forEachIndexed
            }

            val key = goalName.lowercase(Locale.US)
            var goal = goalsByTitle[key]
            if (goal == null) {
                val safeId = "imp_" + goalName.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").take(30) + "_${newGoals.size}"
                val inferredType = if (rawActual.equals("true", true) || rawActual.equals("yes", true) || rawActual.equals("done", true) || rawActual.equals("false", true) || rawActual.equals("no", true)) {
                    TrackingType.BOOLEAN
                } else {
                    TrackingType.NUMERIC
                }
                goal = Goal(
                    id = safeId,
                    userId = userId,
                    title = goalName.take(120),
                    description = "Imported from ${preview.fileName}",
                    category = "Imported",
                    iconName = "flag",
                    colorHex = "#2563EB",
                    kind = GoalKind.HABIT.name,
                    trackingType = inferredType.name,
                    dailyTarget = parsedTarget ?: 1.0,
                    unit = if (inferredType == TrackingType.BOOLEAN) "done" else "units",
                    priority = GoalPriority.MEDIUM.name,
                    status = GoalStatus.ACTIVE.name,
                    sortOrder = existingGoals.size + newGoals.size,
                    startDate = normalizedDate
                )
                goalsByTitle[key] = goal
                newGoals.add(goal)
            }

            val recordId = "${normalizedDate}_${goal.id}"
            if (recordId in existingRecordIds || records.any { it.id == recordId }) {
                skippedDuplicates++
                return@forEachIndexed
            }

            val targetVal = parsedTarget ?: goal.dailyTarget.coerceAtLeast(1.0)
            val notes = if (notesCol >= 0) row.getOrNull(notesCol)?.trim().orEmpty().take(1000) else ""
            records.add(
                DailyRecord(
                    id = recordId,
                    userId = userId,
                    date = normalizedDate,
                    goalId = goal.id,
                    goalTitleSnapshot = goal.title,
                    trackingType = goal.trackingType,
                    targetValue = targetVal,
                    actualValue = parsedActual,
                    completed = parsedActual >= targetVal,
                    notes = notes
                )
            )
        }

        return ValidatedImportResult(
            newGoalsToCreate = newGoals,
            recordsToInsert = records,
            skippedDuplicates = skippedDuplicates,
            invalidRows = invalidRows,
            sampleWarnings = warnings
        )
    }

    private fun parseActualValue(raw: String): Double? {
        if (raw.isBlank()) return 0.0
        return when (raw.lowercase(Locale.US)) {
            "true", "yes", "done", "completed", "x", "1" -> 1.0
            "false", "no", "missed", "0" -> 0.0
            else -> raw.replace(",", "").toDoubleOrNull()?.coerceAtLeast(0.0)
        }
    }

    private fun normalizeDate(raw: String): String? {
        if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(raw)) return raw
        val slash = Regex("^(\\d{1,2})/(\\d{1,2})/(\\d{4})$").matchEntire(raw)
        if (slash != null) {
            val m = slash.groupValues[1].toIntOrNull() ?: return null
            val d = slash.groupValues[2].toIntOrNull() ?: return null
            val y = slash.groupValues[3].toIntOrNull() ?: return null
            if (m in 1..12 && d in 1..31) return CalendarMath.formatDate(y, m, d)
        }
        return null
    }

    fun exportToUri(
        context: Context,
        uri: Uri,
        format: ExportFormat,
        scope: ExportScope,
        startDate: String,
        endDate: String,
        selectedYear: Int,
        selectedMonth: Int,
        selectedGoalId: String?,
        goals: List<Goal>,
        records: List<DailyRecord>,
        tasks: List<TaskItem>,
        categories: List<ActivityCategory> = emptyList(),
        sessions: List<ActivitySession> = emptyList()
    ): Result<Int> {
        return try {
            val filteredRecords = when (scope) {
                ExportScope.DATE_RANGE -> records.filter { it.date in startDate..endDate }
                ExportScope.MONTH -> {
                    val prefix = String.format(Locale.US, "%04d-%02d-", selectedYear, selectedMonth)
                    records.filter { it.date.startsWith(prefix) }
                }
                ExportScope.YEAR -> {
                    val prefix = String.format(Locale.US, "%04d-", selectedYear)
                    records.filter { it.date.startsWith(prefix) }
                }
                ExportScope.SINGLE_GOAL -> records.filter { it.goalId == selectedGoalId }
                ExportScope.FULL_ACCOUNT -> records
            }.sortedWith(compareBy<DailyRecord> { it.date }.thenBy { it.goalTitleSnapshot })

            val filteredSessions = when (scope) {
                ExportScope.DATE_RANGE -> sessions.filter { it.date in startDate..endDate }
                ExportScope.MONTH -> {
                    val prefix = String.format(Locale.US, "%04d-%02d-", selectedYear, selectedMonth)
                    sessions.filter { it.date.startsWith(prefix) }
                }
                ExportScope.YEAR -> {
                    val prefix = String.format(Locale.US, "%04d-", selectedYear)
                    sessions.filter { it.date.startsWith(prefix) }
                }
                ExportScope.SINGLE_GOAL -> sessions.filter { it.categoryId == selectedGoalId }
                ExportScope.FULL_ACCOUNT -> sessions
            }.sortedByDescending { it.startMillis }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                when (format) {
                    ExportFormat.CSV -> out.write(buildCsv(filteredRecords).toByteArray(StandardCharsets.UTF_8))
                    ExportFormat.JSON -> out.write(buildJson(goals, filteredRecords, tasks, categories, filteredSessions).toByteArray(StandardCharsets.UTF_8))
                    ExportFormat.XLSX -> out.write(buildXlsxBytes(goals, filteredRecords, tasks))
                    ExportFormat.PDF -> writePdf(out, scope, goals, filteredRecords, tasks)
                }
            } ?: return Result.failure(IllegalStateException("Unable to open destination file"))

            Result.success(filteredRecords.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildCsv(records: List<DailyRecord>): String {
        val sb = StringBuilder()
        sb.appendLine("Date,Goal,TrackingType,Target,Actual,Completed,Notes")
        records.forEach { r ->
            sb.appendLine(
                listOf(
                    r.date,
                    csvEscape(r.goalTitleSnapshot),
                    r.trackingType,
                    r.targetValue.toString(),
                    r.actualValue.toString(),
                    r.completed.toString(),
                    csvEscape(r.notes)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun csvEscape(v: String): String {
        val clean = v.replace("\"", "\"\"")
        return if (clean.contains(",") || clean.contains("\"") || clean.contains("\n")) "\"$clean\"" else clean
    }

    fun parseJsonBackup(
        context: Context,
        uri: Uri,
        userId: String,
        existingGoals: List<Goal>,
        existingRecordIds: Set<String>
    ): Result<ValidatedImportResult> {
        return try {
            val rawText = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).readText()
            } ?: return Result.failure(IllegalStateException("Unable to read JSON file"))

            val root = JSONObject(rawText)
            val existingById = existingGoals.associateBy { it.id }.toMutableMap()
            val existingByTitle = existingGoals.associateBy { it.title.trim().lowercase(Locale.US) }.toMutableMap()
            val newGoals = mutableListOf<Goal>()
            val newRecords = mutableListOf<DailyRecord>()
            var skippedDuplicates = 0
            var invalidRows = 0
            val warnings = mutableListOf<String>()

            val goalsArr = root.optJSONArray("goals") ?: JSONArray()
            for (i in 0 until goalsArr.length()) {
                val obj = goalsArr.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                if (title.isBlank()) {
                    invalidRows++
                    continue
                }
                val id = obj.optString("id").trim().ifBlank {
                    "imp_json_${title.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").take(28)}_$i"
                }
                if (id in existingById || title.lowercase(Locale.US) in existingByTitle) {
                    continue
                }
                val g = Goal(
                    id = id,
                    userId = userId,
                    title = title.take(120),
                    category = obj.optString("category", "Imported").ifBlank { "Imported" }.take(60),
                    kind = GoalKind.safeFrom(obj.optString("kind")).name,
                    trackingType = TrackingType.safeFrom(obj.optString("trackingType")).name,
                    dailyTarget = obj.optDouble("dailyTarget", 1.0).coerceAtLeast(1.0),
                    unit = obj.optString("unit", "units").take(40),
                    status = GoalStatus.safeFrom(obj.optString("status")).name,
                    sortOrder = existingGoals.size + newGoals.size,
                    startDate = CalendarMath.todayDateString()
                )
                existingById[g.id] = g
                existingByTitle[g.title.lowercase(Locale.US)] = g
                newGoals.add(g)
            }

            val recArr = root.optJSONArray("dailyRecords") ?: JSONArray()
            for (i in 0 until recArr.length()) {
                val obj = recArr.optJSONObject(i) ?: continue
                val rawDate = obj.optString("date").trim()
                val normalizedDate = normalizeDate(rawDate)
                val rawGoalId = obj.optString("goalId").trim()
                val goalTitle = obj.optString("goalTitle").ifBlank { obj.optString("goalTitleSnapshot") }.trim()
                val resolvedGoal = existingById[rawGoalId] ?: existingByTitle[goalTitle.lowercase(Locale.US)]
                if (normalizedDate == null || (resolvedGoal == null && rawGoalId.isBlank() && goalTitle.isBlank())) {
                    invalidRows++
                    if (warnings.size < 5) warnings.add("JSON record $i: missing valid date or goal")
                    continue
                }
                val finalGoalId = resolvedGoal?.id ?: rawGoalId.ifBlank {
                    "imp_json_${goalTitle.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").take(28)}"
                }
                val recordId = "${normalizedDate}_${finalGoalId}"
                if (recordId in existingRecordIds || newRecords.any { it.id == recordId }) {
                    skippedDuplicates++
                    continue
                }
                val targetVal = obj.optDouble("targetValue", resolvedGoal?.dailyTarget ?: 1.0).coerceAtLeast(1.0)
                val actualVal = obj.optDouble("actualValue", 0.0).coerceAtLeast(0.0)
                newRecords.add(
                    DailyRecord(
                        id = recordId,
                        userId = userId,
                        date = normalizedDate,
                        goalId = finalGoalId,
                        goalTitleSnapshot = (resolvedGoal?.title ?: goalTitle).ifBlank { "Imported Goal" }.take(120),
                        trackingType = resolvedGoal?.trackingType ?: TrackingType.NUMERIC.name,
                        targetValue = targetVal,
                        actualValue = actualVal,
                        completed = obj.optBoolean("completed", actualVal >= targetVal),
                        notes = obj.optString("notes", "").take(1000)
                    )
                )
            }

            Result.success(
                ValidatedImportResult(
                    newGoalsToCreate = newGoals,
                    recordsToInsert = newRecords,
                    skippedDuplicates = skippedDuplicates,
                    invalidRows = invalidRows,
                    sampleWarnings = warnings
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildJson(
        goals: List<Goal>,
        records: List<DailyRecord>,
        tasks: List<TaskItem>,
        categories: List<ActivityCategory> = emptyList(),
        sessions: List<ActivitySession> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", "4.0")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("goalsCount", goals.size)
        root.put("recordsCount", records.size)
        root.put("sessionsCount", sessions.size)
        val goalsArr = JSONArray()
        goals.forEach { g ->
            goalsArr.put(JSONObject().apply {
                put("id", g.id)
                put("title", g.title)
                put("category", g.category)
                put("kind", g.kind)
                put("trackingType", g.trackingType)
                put("dailyTarget", g.dailyTarget)
                put("unit", g.unit)
                put("status", g.status)
            })
        }
        root.put("goals", goalsArr)

        val recArr = JSONArray()
        records.forEach { r ->
            recArr.put(JSONObject().apply {
                put("date", r.date)
                put("goalId", r.goalId)
                put("goalTitle", r.goalTitleSnapshot)
                put("targetValue", r.targetValue)
                put("actualValue", r.actualValue)
                put("completed", r.completed)
                put("notes", r.notes)
            })
        }
        root.put("dailyRecords", recArr)

        val taskArr = JSONArray()
        tasks.forEach { t ->
            taskArr.put(JSONObject().apply {
                put("title", t.title)
                put("dueDate", t.dueDate)
                put("priority", t.priority)
                put("completed", t.completed)
            })
        }
        root.put("tasks", taskArr)

        val catArr = JSONArray()
        categories.forEach { c ->
            catArr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("dailyTargetSeconds", c.dailyTargetSeconds)
                put("iconName", c.iconName)
                put("colorHex", c.colorHex)
                put("status", c.status)
            })
        }
        root.put("activityCategories", catArr)

        val sessArr = JSONArray()
        sessions.forEach { s ->
            sessArr.put(JSONObject().apply {
                put("id", s.id)
                put("date", s.date)
                put("categoryId", s.categoryId)
                put("categoryNameSnapshot", s.categoryNameSnapshot)
                put("subActivityId", s.subActivityId ?: "")
                put("subActivityNameSnapshot", s.subActivityNameSnapshot ?: "")
                put("actualSeconds", s.actualSeconds)
                put("targetSeconds", s.targetSeconds)
                put("notes", s.notes)
            })
        }
        root.put("activitySessions", sessArr)
        return root.toString(2)
    }

    private fun writePdf(
        out: java.io.OutputStream,
        scope: ExportScope,
        goals: List<Goal>,
        records: List<DailyRecord>,
        tasks: List<TaskItem>
    ) {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val titlePaint = Paint().apply {
            color = AndroidColor.rgb(37, 99, 235)
            textSize = 20f
            isFakeBoldText = true
        }
        val headerPaint = Paint().apply {
            color = AndroidColor.rgb(15, 23, 42)
            textSize = 13f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = AndroidColor.rgb(51, 65, 85)
            textSize = 10f
        }

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 48f

        canvas.drawText("GoalFlow Productivity Report", 40f, y, titlePaint)
        y += 22f
        canvas.drawText("Scope: ${scope.label} | Goals: ${goals.size} | Records: ${records.size} | Tasks: ${tasks.size}", 40f, y, bodyPaint)
        y += 26f
        canvas.drawText("Daily Records Summary", 40f, y, headerPaint)
        y += 18f

        val lines = if (records.isEmpty()) {
            listOf("No records found for selected scope.")
        } else {
            records.take(300).map { r ->
                val status = if (r.completed) "Done" else "Partial"
                "${r.date} | ${r.goalTitleSnapshot.take(30)} | ${r.actualValue.toInt()}/${r.targetValue.toInt()} | $status"
            }
        }

        for (line in lines) {
            if (y > pageHeight - 48f) {
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
            canvas.drawText(line, 40f, y, bodyPaint)
            y += 15f
        }
        pdf.finishPage(page)
        pdf.writeTo(out)
        pdf.close()
    }

    private fun readCsvRows(context: Context, uri: Uri): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                reader.forEachLine { line ->
                    if (line.isNotBlank()) {
                        rows.add(parseCsvLine(line))
                    }
                }
            }
        }
        return rows
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result.add(cur.toString())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
            i++
        }
        result.add(cur.toString())
        return result
    }

    private fun readXlsxFirstSheet(context: Context, uri: Uri): List<List<String>> {
        val sharedStrings = mutableListOf<String>()
        var sheetBytes: ByteArray? = null

        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                var entry: ZipEntry? = zip.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (name == "xl/sharedStrings.xml") {
                        sharedStrings.addAll(parseSharedStrings(zip.readBytes()))
                    } else if (name == "xl/worksheets/sheet1.xml" && sheetBytes == null) {
                        sheetBytes = zip.readBytes()
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }

        val bytes = sheetBytes ?: return emptyList()
        return parseWorksheetXml(bytes, sharedStrings)
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val strings = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(xmlBytes.inputStream(), "UTF-8")
        var inSi = false
        var inT = false
        val sb = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "si") {
                        inSi = true
                        sb.clear()
                    } else if (inSi && parser.name == "t") {
                        inT = true
                    }
                }
                XmlPullParser.TEXT -> if (inT) sb.append(parser.text)
                XmlPullParser.END_TAG -> {
                    if (parser.name == "t") inT = false
                    else if (parser.name == "si") {
                        strings.add(sb.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return strings
    }

    private fun parseWorksheetXml(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(xmlBytes.inputStream(), "UTF-8")

        var currentRow = mutableListOf<String>()
        var cellType: String? = null
        var cellRef: String? = null
        var inV = false
        var inT = false
        val valueBuf = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableListOf()
                    "c" -> {
                        cellType = parser.getAttributeValue(null, "t")
                        cellRef = parser.getAttributeValue(null, "r")
                        valueBuf.clear()
                    }
                    "v" -> inV = true
                    "t" -> inT = true
                }
                XmlPullParser.TEXT -> if (inV || inT) valueBuf.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> inV = false
                    "t" -> inT = false
                    "c" -> {
                        val raw = valueBuf.toString()
                        val resolved = if (cellType == "s") {
                            raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                        } else {
                            raw
                        }
                        val colIdx = columnIndexFromRef(cellRef)
                        while (currentRow.size < colIdx) currentRow.add("")
                        currentRow.add(resolved)
                    }
                    "row" -> if (currentRow.isNotEmpty()) rows.add(currentRow)
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun columnIndexFromRef(ref: String?): Int {
        if (ref.isNullOrBlank()) return 0
        var col = 0
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
            } else break
        }
        return (col - 1).coerceAtLeast(0)
    }

    private fun buildXlsxBytes(goals: List<Goal>, records: List<DailyRecord>, tasks: List<TaskItem>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            fun writeEntry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }

            writeEntry(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""
            )
            writeEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )
            writeEntry(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
</Relationships>"""
            )
            writeEntry(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="DailyRecords" sheetId="1" r:id="rId1"/>
    <sheet name="GoalsAndTasks" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""
            )

            val sheet1Rows = mutableListOf(
                listOf("Date", "Goal", "TrackingType", "Target", "Actual", "Completed", "Notes")
            )
            records.forEach { r ->
                sheet1Rows.add(
                    listOf(
                        r.date,
                        r.goalTitleSnapshot,
                        r.trackingType,
                        r.targetValue.toString(),
                        r.actualValue.toString(),
                        if (r.completed) "YES" else "NO",
                        r.notes
                    )
                )
            }
            writeEntry("xl/worksheets/sheet1.xml", buildSheetXml(sheet1Rows))

            val sheet2Rows = mutableListOf(
                listOf("Type", "Title", "Category/Due", "Target/Priority", "Status")
            )
            goals.forEach { g ->
                sheet2Rows.add(listOf(g.kind, g.title, g.category, "${g.dailyTarget} ${g.unit}", g.status))
            }
            tasks.forEach { t ->
                sheet2Rows.add(listOf("TASK", t.title, t.dueDate, t.priority, if (t.completed) "COMPLETED" else "OPEN"))
            }
            writeEntry("xl/worksheets/sheet2.xml", buildSheetXml(sheet2Rows))
        }
        return baos.toByteArray()
    }

    private fun buildSheetXml(rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            sb.append("<row r=\"$rNum\">")
            row.forEachIndexed { cIdx, cellVal ->
                val colRef = colLetters(cIdx) + rNum
                val num = cellVal.toDoubleOrNull()
                if (num != null && cIdx > 0 && rIdx > 0) {
                    sb.append("<c r=\"$colRef\"><v>$cellVal</v></c>")
                } else {
                    sb.append("<c r=\"$colRef\" t=\"inlineStr\"><is><t>${xmlEscape(cellVal)}</t></is></c>")
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun colLetters(index: Int): String {
        var i = index
        val sb = StringBuilder()
        while (i >= 0) {
            sb.insert(0, ('A' + (i % 26)))
            i = (i / 26) - 1
        }
        return sb.toString()
    }

    private fun xmlEscape(s: String): String =
        s.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}
