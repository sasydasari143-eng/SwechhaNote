package com.swechhanote.app.ai

import com.swechhanote.app.model.CalculationItem
import com.swechhanote.app.model.NoteCardColor
import com.swechhanote.app.model.NotePoint
import com.swechhanote.app.model.PointColor
import com.swechhanote.app.model.SmartNote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject
import android.util.Base64
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AnalysisOutcome(
    val note: SmartNote,
    val statusMessage: String,
    val usedGemini: Boolean
)

@Serializable
private data class GeminiNotePayload(
    val title: String = "కొత్త స్వేచ్ఛ నోట్",
    val category: String = "రోజువారీ",
    val categoryEmoji: String = "✨",
    val briefDescription: String = "",
    val points: List<GeminiPointPayload> = emptyList(),
    val calculations: List<GeminiCalcPayload> = emptyList(),
    val calculationExpression: String = "",
    val cardColor: String = "YELLOW",
    val reminderEpochMillis: Long? = null,
    val reminderLabel: String = "",
    val transcript: String = ""
)

@Serializable
private data class GeminiPointPayload(
    val text: String = "",
    val tag: String = "పాయింట్",
    val color: String = "BLUE"
)

@Serializable
private data class GeminiCalcPayload(
    val label: String = "",
    val amount: Double = 0.0
)

class GeminiNoteAnalyzer {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun analyzeAudioFile(
        audioFile: File,
        apiKey: String,
        modelName: String = "gemini-2.5-flash",
        deviceName: String = "",
        deviceId: String = ""
    ): AnalysisOutcome = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        val nowMillis = System.currentTimeMillis()
        if (key.isEmpty()) {
            val fallback = SmartNote(
                title = "ఆడియో నోట్",
                briefDescription = "నాన్‌స్టాప్ ఆడియో అనాలిసిస్ కోసం సెట్టింగ్స్‌లో Google Gemini API Key జోడించండి.",
                createdAtMillis = nowMillis,
                updatedAtMillis = nowMillis,
                updatedByDevice = deviceName,
                updatedByDeviceId = deviceId
            )
            return@withContext AnalysisOutcome(fallback, "⚠️ నాన్‌స్టాప్ ఆడియోకు Google Gemini API Key అవసరం", false)
        }
        try {
            val audioBytes = audioFile.readBytes()
            val base64Audio = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
            val nowHuman = SimpleDateFormat("yyyy-MM-dd HH:mm (EEEE, Z)", Locale.US).format(Date(nowMillis))
            val model = modelName.ifBlank { "gemini-2.5-flash" }
            val encodedKey = URLEncoder.encode(key, "UTF-8")
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$encodedKey"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            val prompt = """
                You are the AI brain inside "స్వేచ్ఛ నోట్" (Swechha Note). Listen carefully to this Telugu/English voice audio recording.
                Current local date/time: $nowHuman (epoch millis: $nowMillis).
                Return ONLY a valid JSON object matching this exact schema:
                {
                  "transcript": "Full accurate Telugu/English transcription of everything spoken in the audio",
                  "title": "Short catchy Telugu title (max 5 words)",
                  "category": "One Telugu category: షాపింగ్, ఆఫీస్, లెక్కలు, వ్యక్తిగతం, పనులు, ఆరోగ్యం",
                  "categoryEmoji": "Single relevant emoji",
                  "briefDescription": "Clear 2-sentence Telugu summary of everything spoken",
                  "points": [{"text": "Actionable Telugu bullet point", "tag": "1-word Telugu tag", "color": "PURPLE|BLUE|GREEN|ORANGE|PINK|TEAL"}],
                  "calculations": [{"label": "Item label in Telugu", "amount": 100.0}],
                  "calculationExpression": "e.g. '60 + 240 = 300' or empty string",
                  "cardColor": "YELLOW|BLUE|GREEN|PURPLE|PEACH|PINK",
                  "reminderEpochMillis": null or future Unix epoch millis if a time/reminder was spoken,
                  "reminderLabel": "Short Telugu reminder label or empty string"
                }
            """.trimIndent()

            val parts = JSONArray().apply {
                put(JSONObject().put("text", prompt))
                put(JSONObject().put("inlineData", JSONObject().apply {
                    put("mimeType", "audio/mp4")
                    put("data", base64Audio)
                }))
            }

            val reqJson = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().put("parts", parts)))
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.25)
                    put("responseMimeType", "application/json")
                })
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(reqJson.toString()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val rawResponse = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            conn.disconnect()

            if (code !in 200..299) {
                val errMsg = try {
                    JSONObject(rawResponse).optJSONObject("error")?.optString("message") ?: "HTTP $code"
                } catch (_: Exception) { "HTTP $code" }
                throw RuntimeException(errMsg)
            }

            val root = JSONObject(rawResponse)
            val textContent = root.getJSONArray("candidates")
                .getJSONObject(0).getJSONObject("content")
                .getJSONArray("parts").getJSONObject(0).getString("text")
                .trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()

            val payload = json.decodeFromString<GeminiNotePayload>(textContent)
            val mappedPoints = payload.points.filter { it.text.isNotBlank() }.mapIndexed { idx, p ->
                val color = PointColor.entries.firstOrNull { it.name.equals(p.color, ignoreCase = true) }
                    ?: PointColor.entries[idx % PointColor.entries.size]
                NotePoint(text = p.text.trim(), tag = p.tag.ifBlank { "పాయింట్" }, color = color)
            }
            val mappedCalcs = payload.calculations.filter { it.label.isNotBlank() || it.amount != 0.0 }
                .map { CalculationItem(label = it.label.ifBlank { "ఐటమ్" }, amount = it.amount) }
            val cardColor = NoteCardColor.entries.firstOrNull { it.name.equals(payload.cardColor, ignoreCase = true) }
                ?: NoteCardColor.YELLOW
            val validReminder = payload.reminderEpochMillis?.takeIf { it > nowMillis + 30_000L }

            val note = SmartNote(
                title = payload.title.ifBlank { "స్వేచ్ఛ ఆడియో నోట్" },
                category = payload.category.ifBlank { "రోజువారీ" },
                categoryEmoji = payload.categoryEmoji.ifBlank { "🎙️" },
                briefDescription = payload.briefDescription.ifBlank { payload.transcript },
                points = mappedPoints.ifEmpty { listOf(NotePoint(text = payload.transcript.ifBlank { "ఆడియో నోట్" }, tag = "నోట్", color = PointColor.BLUE)) },
                calculations = mappedCalcs,
                calculationExpression = payload.calculationExpression,
                rawTranscript = payload.transcript,
                cardColor = cardColor,
                createdAtMillis = nowMillis,
                updatedAtMillis = nowMillis,
                updatedByDevice = deviceName,
                updatedByDeviceId = deviceId,
                reminderAtMillis = validReminder,
                reminderLabel = if (validReminder != null) payload.reminderLabel.ifBlank { payload.title } else "",
                poweredByGemini = true
            )
            AnalysisOutcome(note, "🎧 Google Gemini ఆడియో అనాలిసిస్ పూర్తయింది!", true)
        } catch (e: Exception) {
            val errNote = SmartNote(
                title = "ఆడియో అనాలిసిస్ లోపం",
                briefDescription = "ఆడియో ప్రాసెస్ కాలేదు: ${e.message}",
                createdAtMillis = nowMillis,
                updatedAtMillis = nowMillis,
                updatedByDevice = deviceName,
                updatedByDeviceId = deviceId
            )
            AnalysisOutcome(errNote, "❌ ఆడియో లోపం: ${e.message}", false)
        }
    }
    suspend fun analyzeTranscript(
        transcript: String,
        apiKey: String,
        modelName: String = "gemini-2.5-flash",
        deviceName: String = "",
        deviceId: String = ""
    ): AnalysisOutcome = withContext(Dispatchers.IO) {
        val cleaned = transcript.trim()
        val now = System.currentTimeMillis()
        if (cleaned.isBlank()) {
            val emptyNote = SmartNote(
                title = "ఖాళీ నోట్",
                briefDescription = "ఏమీ రికార్డ్ కాలేదు.",
                rawTranscript = "",
                createdAtMillis = now,
                updatedAtMillis = now,
                updatedByDevice = deviceName,
                updatedByDeviceId = deviceId
            )
            return@withContext AnalysisOutcome(emptyNote, "టెక్స్ట్ ఖాళీగా ఉంది", false)
        }

        val trimmedKey = apiKey.trim()
        if (trimmedKey.isNotEmpty()) {
            val geminiResult = callGeminiApi(cleaned, trimmedKey, modelName.ifBlank { "gemini-2.5-flash" }, deviceName, deviceId)
            if (geminiResult.isSuccess) {
                val note = geminiResult.getOrThrow()
                val remNote = if (note.hasActiveReminder) " + ⏰ ఆటో రిమైండర్ సెట్ అయింది!" else ""
                return@withContext AnalysisOutcome(
                    note = note,
                    statusMessage = "✨ Google Gemini AI తో నోట్ సిద్ధమైంది$remNote",
                    usedGemini = true
                )
            } else {
                val localFallback = analyzeLocally(cleaned, deviceName, deviceId)
                val reason = geminiResult.exceptionOrNull()?.message ?: "నెట్‌వర్క్ సమస్య"
                return@withContext AnalysisOutcome(
                    note = localFallback,
                    statusMessage = "⚡ Gemini అందుబాటులో లేదు ($reason) — లోకల్ AI తో సేవ్ చేయబడింది",
                    usedGemini = false
                )
            }
        }

        val localNote = analyzeLocally(cleaned, deviceName, deviceId)
        val remSuffix = if (localNote.hasActiveReminder) " • ⏰ ఆటో రిమైండర్ సెట్ అయింది!" else ""
        AnalysisOutcome(
            note = localNote,
            statusMessage = "⚡ స్మార్ట్ లోకల్ AI తో సేవ్ చేయబడింది$remSuffix",
            usedGemini = false
        )
    }

    suspend fun testApiConnection(apiKey: String, modelName: String): Result<String> =
        withContext(Dispatchers.IO) {
            val key = apiKey.trim()
            if (key.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("దయచేసి ముందుగా Google Gemini API Key నమోదు చేయండి."))
            }
            val model = modelName.trim().ifBlank { "gemini-2.5-flash" }
            try {
                val encodedKey = URLEncoder.encode(key, "UTF-8")
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$encodedKey")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12_000
                    readTimeout = 15_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }

                val body = JSONObject().apply {
                    put("contents", JSONArray().put(
                        JSONObject().put("parts", JSONArray().put(
                            JSONObject().put("text", "Reply in one short Telugu sentence confirming connection to Swechha Note.")
                        ))
                    ))
                }

                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val responseText = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                conn.disconnect()

                if (code in 200..299) {
                    Result.success("✅ Google AI ($model) విజయవంతంగా కనెక్ట్ అయింది!")
                } else {
                    val errMsg = try {
                        JSONObject(responseText).optJSONObject("error")?.optString("message") ?: "HTTP $code"
                    } catch (_: Exception) {
                        "HTTP $code"
                    }
                    Result.failure(RuntimeException(errMsg))
                }
            } catch (e: Exception) {
                Result.failure(RuntimeException(e.message ?: "కనెక్షన్ విఫలమైంది"))
            }
        }

    private fun callGeminiApi(
        transcript: String,
        apiKey: String,
        modelName: String,
        deviceName: String,
        deviceId: String
    ): Result<SmartNote> {
        return try {
            val nowMillis = System.currentTimeMillis()
            val nowHuman = SimpleDateFormat("yyyy-MM-dd HH:mm (EEEE, Z)", Locale.US).format(Date(nowMillis))
            val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$encodedKey"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 25_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            val systemPrompt = """
                You are the AI brain inside "స్వేచ్ఛ నోట్" (Swechha Note), an Android voice note-taking app for Telugu & English speakers.
                Current local date/time: $nowHuman (epoch millis: $nowMillis).
                Analyze the user's spoken transcript and return ONLY a valid JSON object matching this exact schema:
                {
                  "title": "Short catchy title in Telugu (or matching user's language, max 5 words)",
                  "category": "One short Telugu category like షాపింగ్, ఆఫీస్, లెక్కలు, వ్యక్తిగతం, పనులు, ఆరోగ్యం, ప్రయాణం",
                  "categoryEmoji": "Single relevant emoji",
                  "briefDescription": "A clear, concise 2-sentence brief description summarizing everything spoken in natural Telugu",
                  "points": [
                    {
                      "text": "Clear actionable bullet point in natural Telugu",
                      "tag": "1-word Telugu tag like ఖర్చు, కాల్, పని, రిమైండర్, మీటింగ్, ముఖ్యం",
                      "color": "One of: PURPLE, BLUE, GREEN, ORANGE, PINK, TEAL"
                    }
                  ],
                  "calculations": [
                    {
                      "label": "Item or calculation label in Telugu",
                      "amount": 120.0
                    }
                  ],
                  "calculationExpression": "Human-readable calculation formula e.g. '60 + 240 + 500 = 800' (empty string if none)",
                  "cardColor": "One of: YELLOW, BLUE, GREEN, PURPLE, PEACH, PINK",
                  "reminderEpochMillis": null or future Unix epoch milliseconds if user mentioned any time/reminder (e.g. 'సాయంత్రం 6 గంటలకు', 'రేపు ఉదయం 9 కి', 'in 15 minutes'),
                  "reminderLabel": "Short Telugu reminder text if reminderEpochMillis is set, otherwise empty string"
                }
                Rules:
                1. Extract EVERY expense, price, budget, or arithmetic math mentioned in the speech into `calculations`.
                2. If user mentions a future time or reminder, compute exact `reminderEpochMillis` relative to current epoch $nowMillis. Otherwise set null.
                3. Give each bullet point a distinct, meaningful `color`.
                4. Keep Telugu natural, friendly, and accurate.
            """.trimIndent()

            val requestJson = JSONObject().apply {
                put("systemInstruction", JSONObject().put(
                    "parts", JSONArray().put(JSONObject().put("text", systemPrompt))
                ))
                put("contents", JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(
                        JSONObject().put("text", "User voice transcript:\n$transcript")
                    ))
                ))
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.3)
                    put("responseMimeType", "application/json")
                })
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(requestJson.toString()) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val rawResponse = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            conn.disconnect()

            if (code !in 200..299) {
                val errMsg = try {
                    JSONObject(rawResponse).optJSONObject("error")?.optString("message") ?: "HTTP $code"
                } catch (_: Exception) {
                    "HTTP $code"
                }
                return Result.failure(RuntimeException(errMsg))
            }

            val root = JSONObject(rawResponse)
            val textContent = root.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
                .trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val payload = json.decodeFromString<GeminiNotePayload>(textContent)
            val mappedPoints = payload.points
                .filter { it.text.isNotBlank() }
                .mapIndexed { idx, p ->
                    val color = PointColor.entries.firstOrNull { it.name.equals(p.color, ignoreCase = true) }
                        ?: PointColor.entries[idx % PointColor.entries.size]
                    NotePoint(
                        text = p.text.trim(),
                        tag = p.tag.ifBlank { "పాయింట్" },
                        color = color
                    )
                }

            val mappedCalcs = payload.calculations
                .filter { it.label.isNotBlank() || it.amount != 0.0 }
                .map { CalculationItem(label = it.label.ifBlank { "ఐటమ్" }, amount = it.amount) }

            val cardColor = NoteCardColor.entries.firstOrNull { it.name.equals(payload.cardColor, ignoreCase = true) }
                ?: NoteCardColor.entries[(transcript.hashCode().and(0x7fffffff)) % NoteCardColor.entries.size]

            val validReminder = payload.reminderEpochMillis?.takeIf { it > nowMillis + 30_000L }
                ?: extractLocalReminderMillis(transcript)

            Result.success(
                SmartNote(
                    title = payload.title.ifBlank { "స్వేచ్ఛ AI నోట్" },
                    category = payload.category.ifBlank { "రోజువారీ" },
                    categoryEmoji = payload.categoryEmoji.ifBlank { "✨" },
                    briefDescription = payload.briefDescription.ifBlank { transcript },
                    points = mappedPoints.ifEmpty { listOf(NotePoint(text = transcript, tag = "నోట్", color = PointColor.BLUE)) },
                    calculations = mappedCalcs,
                    calculationExpression = payload.calculationExpression,
                    rawTranscript = transcript,
                    cardColor = cardColor,
                    createdAtMillis = nowMillis,
                    updatedAtMillis = nowMillis,
                    updatedByDevice = deviceName,
                    updatedByDeviceId = deviceId,
                    reminderAtMillis = validReminder,
                    reminderLabel = if (validReminder != null) payload.reminderLabel.ifBlank { payload.title } else "",
                    poweredByGemini = true
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun analyzeLocally(
        transcript: String,
        deviceName: String = "",
        deviceId: String = ""
    ): SmartNote {
        val normalized = transcript.trim()
        val now = System.currentTimeMillis()
        val calcItems = extractCalculations(normalized)
        val reminderMillis = extractLocalReminderMillis(normalized)
        val sentences = normalized
            .split(Regex("[.!?\\n।]+|(?:,|మరియు|అలాగే|తర్వాత|and|then)"))
            .map { it.trim() }
            .filter { it.length >= 3 }

        val palette = PointColor.entries
        val points = if (sentences.isEmpty()) {
            listOf(NotePoint(text = normalized, tag = "నోట్", color = PointColor.BLUE))
        } else {
            sentences.take(8).mapIndexed { index, chunk ->
                val (tag, color) = classifyPoint(chunk, palette[index % palette.size])
                NotePoint(text = chunk, tag = tag, color = color)
            }
        }

        val (category, emoji, cardColor) = classifyNote(normalized, calcItems.isNotEmpty())
        val title = buildSmartTitle(normalized, category, calcItems.isNotEmpty())
        val brief = if (calcItems.isNotEmpty()) {
            val totalFormatted = formatAmount(calcItems.sumOf { it.amount })
            "మొత్తం ${calcItems.size} లెక్కల వివరాలతో (టోటల్ ₹$totalFormatted) పాటు ${points.size} ముఖ్యమైన పాయింట్లు రికార్డ్ చేయబడ్డాయి."
        } else {
            if (normalized.length <= 130) normalized
            else normalized.take(125).trimEnd() + "..."
        }

        val expression = if (calcItems.isNotEmpty()) {
            val lhs = calcItems.joinToString(" + ") { formatAmount(it.amount) }
            "$lhs = ${formatAmount(calcItems.sumOf { it.amount })}"
        } else ""

        return SmartNote(
            title = title,
            category = category,
            categoryEmoji = emoji,
            briefDescription = brief,
            points = points,
            calculations = calcItems,
            calculationExpression = expression,
            rawTranscript = normalized,
            cardColor = cardColor,
            createdAtMillis = now,
            updatedAtMillis = now,
            updatedByDevice = deviceName,
            updatedByDeviceId = deviceId,
            reminderAtMillis = reminderMillis,
            reminderLabel = if (reminderMillis != null) title else "",
            poweredByGemini = false
        )
    }

    private fun extractLocalReminderMillis(text: String): Long? {
        val lower = text.lowercase()
        val nowCal = Calendar.getInstance()

        // 1) Relative minutes: "15 నిమిషాల్లో" / "in 10 minutes"
        val minMatch = Regex("""(\d{1,3})\s*(?:నిమిషాల్లో|నిమిషాల|mins?|minutes?)""", RegexOption.IGNORE_CASE).find(lower)
        if (minMatch != null) {
            val mins = minMatch.groupValues[1].toIntOrNull() ?: 0
            if (mins in 1..1440) {
                nowCal.add(Calendar.MINUTE, mins)
                return nowCal.timeInMillis
            }
        }

        // 2) Relative hours: "2 గంటల్లో" / "in 1 hour"
        val hrRelMatch = Regex("""(\d{1,2})\s*(?:గంటల్లో|గంటల తర్వాత|hours?|hrs?)""", RegexOption.IGNORE_CASE).find(lower)
        if (hrRelMatch != null) {
            val hrs = hrRelMatch.groupValues[1].toIntOrNull() ?: 0
            if (hrs in 1..48) {
                nowCal.add(Calendar.HOUR_OF_DAY, hrs)
                return nowCal.timeInMillis
            }
        }

        // 3) Clock time: "6 గంటలకు", "6:30 pm", "సాయంత్రం 6", "రేపు ఉదయం 9"
        val timeMatch = Regex("""(\d{1,2})(?::(\d{2}))?\s*(?:am|pm|గంటలకు|కి|వద్ద)""", RegexOption.IGNORE_CASE).find(lower)
        if (timeMatch != null) {
            var hour = timeMatch.groupValues[1].toIntOrNull() ?: return null
            val minute = timeMatch.groupValues[2].toIntOrNull() ?: 0
            if (hour !in 1..23 || minute !in 0..59) return null

            val isPmHint = lower.containsAny("సాయంత్రం", "రాత్రి", "మధ్యాహ్నం", "pm", "evening", "night")
            val isAmHint = lower.containsAny("ఉదయం", "am", "morning")
            if (isPmHint && hour in 1..11) hour += 12
            if (isAmHint && hour == 12) hour = 0

            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (lower.containsAny("రేపు", "tomorrow")) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            } else if (target.timeInMillis <= System.currentTimeMillis() + 30_000L) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
            return target.timeInMillis
        }
        return null
    }

    private fun extractCalculations(text: String): List<CalculationItem> {
        val results = mutableListOf<CalculationItem>()
        val mathRegex = Regex("""(\d+(?:\.\d+)?)\s*([+\-*/×÷])\s*(\d+(?:\.\d+)?)""")
        mathRegex.findAll(text).forEach { match ->
            val a = match.groupValues[1].toDoubleOrNull() ?: return@forEach
            val op = match.groupValues[2]
            val b = match.groupValues[3].toDoubleOrNull() ?: return@forEach
            val res = when (op) {
                "+" -> a + b
                "-" -> a - b
                "*", "×" -> a * b
                "/", "÷" -> if (b != 0.0) a / b else 0.0
                else -> a + b
            }
            results.add(CalculationItem(label = "${formatAmount(a)} $op ${formatAmount(b)}", amount = res))
        }
        if (results.isNotEmpty()) return results

        val ignoreTimeRegex = Regex("""\b\d{1,2}(?::\d{2})?\s*(?:am|pm|గంటలకు|గంటలు|గంటల్లో|నిమిషాల్లో|వ తేదీ|:)\b""", RegexOption.IGNORE_CASE)
        val cleanedForMoney = ignoreTimeRegex.replace(text, " ")

        val pairRegex = Regex("""([^\d,.\n₹]{2,26}?)\s*(?:₹|rs\.?|రూ\.?)?\s*(\d+(?:,\d+)*(?:\.\d+)?)\s*(?:రూపాయలు|రూ\.?|rs\.?|rupees|/-)?""", RegexOption.IGNORE_CASE)
        pairRegex.findAll(cleanedForMoney).forEach { match ->
            val rawLabel = match.groupValues[1]
                .replace(Regex("^(?:ఈరోజు|మార్కెట్‌లో|మరియు|అలాగే|ఇంకా|మొత్తం|ఖర్చు|and|plus|for|bought)\\s+", RegexOption.IGNORE_CASE), "")
                .trim(' ', '-', ':', ',', '.')
            val amount = match.groupValues[2].replace(",", "").toDoubleOrNull() ?: return@forEach
            if (amount > 0 && rawLabel.length >= 2) {
                val words = rawLabel.split(Regex("\\s+"))
                val shortLabel = words.takeLast(2).joinToString(" ")
                results.add(CalculationItem(label = shortLabel, amount = amount))
            }
        }
        return results
    }

    private fun classifyPoint(text: String, fallback: PointColor): Pair<String, PointColor> {
        val lower = text.lowercase()
        return when {
            lower.containsAny("కాల్", "ఫోన్", "call", "phone") -> "కాల్" to PointColor.BLUE
            lower.containsAny("మీటింగ్", "ఆఫీస్", "డెమో", "meeting", "office", "demo") -> "మీటింగ్" to PointColor.TEAL
            lower.containsAny("రూపాయలు", "ఖర్చు", "బిల్లు", "రెంట్", "₹", "rs", "paid", "cost") -> "ఖర్చు" to PointColor.PURPLE
            lower.containsAny("రేపు", "సాయంత్రం", "ఉదయం", "గంటలకు", "reminder", "tomorrow") -> "రిమైండర్" to PointColor.ORANGE
            lower.containsAny("పని", "సర్వీసింగ్", "చేయాలి", "కొనాలి", "buy", "task") -> "పని" to PointColor.GREEN
            else -> "పాయింట్" to fallback
        }
    }

    private fun classifyNote(text: String, hasCalc: Boolean): Triple<String, String, NoteCardColor> {
        val lower = text.lowercase()
        return when {
            lower.containsAny("ఆఫీస్", "మీటింగ్", "ప్రాజెక్ట్", "office", "meeting", "work") ->
                Triple("ఆఫీస్", "💼", NoteCardColor.BLUE)
            lower.containsAny("పాలు", "కూరగాయలు", "మార్కెట్", "సరుకులు", "షాపింగ్", "shop", "market", "grocery") ->
                Triple("షాపింగ్", "🛒", NoteCardColor.YELLOW)
            lower.containsAny("ఇంటి", "రెంట్", "కరెంట్", "బిల్లు", "rent", "bill", "home") ->
                Triple("లెక్కలు", "🏠", NoteCardColor.GREEN)
            hasCalc ->
                Triple("లెక్కలు", "🧮", NoteCardColor.PEACH)
            lower.containsAny("పుట్టినరోజు", "పార్టీ", "birthday", "gift") ->
                Triple("వేడుకలు", "🎂", NoteCardColor.PURPLE)
            else ->
                Triple("రోజువారీ", "✨", NoteCardColor.entries[(System.currentTimeMillis() % NoteCardColor.entries.size).toInt()])
        }
    }

    private fun buildSmartTitle(text: String, category: String, hasCalc: Boolean): String {
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            words.size <= 4 -> text.take(28)
            hasCalc -> "$category లెక్కలు & నోట్"
            else -> words.take(3).joinToString(" ").take(28)
        }
    }

    private fun String.containsAny(vararg keys: String): Boolean = keys.any { this.contains(it) }

    companion object {
        fun formatAmount(value: Double): String {
            return if (value % 1.0 == 0.0) {
                String.format("%,.0f", value)
            } else {
                String.format("%,.2f", value)
            }
        }
    }
}