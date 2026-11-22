package com.samyukthayoga.studio.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.samyukthayoga.studio.data.model.FollowUpNote
import com.samyukthayoga.studio.data.model.LeadEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

data class DiscoveredFirebaseConfig(
    val projectId: String,
    val apiKey: String = "",
    val appId: String = "",
    val databaseId: String = ""
)

sealed interface FirestoreRestResult {
    data class Success(val leads: List<LeadEntity>) : FirestoreRestResult
    data class Failure(val code: String, val message: String) : FirestoreRestResult
}

object ExternalLeadsRemoteHelper {

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val MAX_REDIRECTS = 5
    private const val MAX_SCAN_BYTES = 2_000_000
    private const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    val DISPLAY_DATE_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH)

    fun formatDisplayDate(date: LocalDate): String = date.format(DISPLAY_DATE_FORMATTER)

    fun formatDisplayDate(rawDate: String): String {
        val trimmed = rawDate.trim()
        if (trimmed.isBlank()) return ""
        return parseFlexibleDate(trimmed)?.format(DISPLAY_DATE_FORMATTER) ?: trimmed
    }

    private val ignoredScriptHints = listOf(
        "jquery", "wp-includes", "wp-emoji", "gtag", "googletagmanager",
        "analytics", "facebook", "fbevents", "qrcode", "html2canvas", "fontawesome"
    )

    fun discoverFirebaseConfigFromBookingUrl(
        bookingUrl: String,
        targetDatabaseId: String
    ): DiscoveredFirebaseConfig? {
        val normalizedUrl = TrialLeadsSyncHelper.normalizeHttpUrl(bookingUrl) ?: return null
        val visited = HashSet<String>()
        val pageFetch = fetchTextUrl(normalizedUrl) ?: return null
        visited += pageFetch.first

        extractFirebaseConfigFromText(pageFetch.second, targetDatabaseId)?.let { return it }

        // Check /firebase-applet-config.json on the booking page's directory and origin
        for (cfgUrl in buildAppletConfigCandidateUrls(pageFetch.first)) {
            if (!visited.add(cfgUrl)) continue
            val cfgFetch = fetchTextUrl(cfgUrl) ?: continue
            extractFirebaseConfigFromText(cfgFetch.second, targetDatabaseId)?.let { return it }
        }

        // Collect embedded app/iframe URLs (including WordPress lazy-load data-src/data-lazy-src and run.app/web.app URLs)
        val embeddedUrls = buildList {
            for (attr in listOf("src", "data-src", "data-lazy-src", "data-litespeed-src", "data-cfsrc")) {
                addAll(extractAttributeUrls(pageFetch.second, pageFetch.first, tag = "iframe", attr = attr))
            }
            addAll(extractAttributeUrls(pageFetch.second, pageFetch.first, tag = "object", attr = "data"))
            addAll(extractAttributeUrls(pageFetch.second, pageFetch.first, tag = "embed", attr = "src"))
            addAll(extractHostedAppUrls(pageFetch.second, pageFetch.first))
        }.distinct().take(6)

        val prioritizedScripts = mutableListOf<String>()
        val parentScripts = mutableListOf<String>()

        parentScripts += extractScriptAndModuleUrls(pageFetch.second, pageFetch.first)

        for (embedUrl in embeddedUrls) {
            if (!visited.add(embedUrl)) continue
            // Probe firebase-applet-config.json on embedded app origin/path first (standard in AI Studio web apps)
            for (cfgUrl in buildAppletConfigCandidateUrls(embedUrl)) {
                if (!visited.add(cfgUrl)) continue
                val cfgFetch = fetchTextUrl(cfgUrl) ?: continue
                extractFirebaseConfigFromText(cfgFetch.second, targetDatabaseId)?.let { return it }
            }
            val embedFetch = fetchTextUrl(embedUrl) ?: continue
            extractFirebaseConfigFromText(embedFetch.second, targetDatabaseId)?.let { return it }
            prioritizedScripts += extractScriptAndModuleUrls(embedFetch.second, embedFetch.first)
        }

        // Scan embedded app scripts BEFORE parent WordPress scripts
        for (scriptUrl in (prioritizedScripts.distinct().take(12) + parentScripts.distinct().take(8))) {
            if (!visited.add(scriptUrl)) continue
            val scriptFetch = fetchTextUrl(scriptUrl) ?: continue
            extractFirebaseConfigFromText(scriptFetch.second, targetDatabaseId)?.let { return it }
        }

        return null
    }

    fun parseManualProjectInput(
        rawInput: String,
        targetDatabaseId: String
    ): DiscoveredFirebaseConfig? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.startsWith("{") || trimmed.contains("projectId", ignoreCase = true) || trimmed.contains("firebase", ignoreCase = true)) {
            extractFirebaseConfigFromText(trimmed, targetDatabaseId)?.let { return it }
        }
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            discoverFirebaseConfigFromBookingUrl(trimmed, targetDatabaseId)?.let { return it }
        }
        return null
    }

    private fun buildAppletConfigCandidateUrls(pageUrl: String): List<String> = runCatching {
        val parsed = URL(pageUrl)
        val origin = "${parsed.protocol}://${parsed.authority}"
        val dir = pageUrl.substringBeforeLast('/')
        listOf(
            "$origin/firebase-applet-config.json",
            "$dir/firebase-applet-config.json"
        ).distinct()
    }.getOrDefault(emptyList())

    private fun extractScriptAndModuleUrls(html: String, baseUrl: String): List<String> {
        val raw = extractAttributeUrls(html, baseUrl, tag = "script", attr = "src") +
            extractAttributeUrls(html, baseUrl, tag = "link", attr = "href")
                .filter { it.endsWith(".js", ignoreCase = true) || it.contains(".mjs", ignoreCase = true) }
        return raw.filter { url ->
            val lower = url.lowercase(Locale.ROOT)
            ignoredScriptHints.none { hint -> lower.contains(hint) }
        }
    }

    private fun extractHostedAppUrls(html: String, baseUrl: String): List<String> {
        val hostedRegex = Regex(
            """https?://[^\s"'<>\\]+(?:\.run\.app|\.web\.app|\.firebaseapp\.com)[^\s"'<>\\]*""",
            RegexOption.IGNORE_CASE
        )
        val anchorCandidates = extractAttributeUrls(html, baseUrl, tag = "a", attr = "href")
            .filter { url ->
                val lower = url.lowercase(Locale.ROOT)
                lower.contains(".run.app") ||
                    lower.contains(".web.app") ||
                    lower.contains(".firebaseapp.com") ||
                    lower.contains("book") ||
                    lower.contains("trial")
            }
        return (hostedRegex.findAll(html).map { it.value }.toList() + anchorCandidates)
            .filterNot { it.contains("firestore.googleapis.com") || it.contains("googleapis.com/v1") }
            .distinct()
    }

    internal fun extractFirebaseConfigFromText(
        text: String,
        targetDatabaseId: String
    ): DiscoveredFirebaseConfig? {
        if (text.isBlank()) return null

        val restPattern = Regex(
            """projects/([a-zA-Z0-9-]{4,100})/databases/([a-zA-Z0-9_()\-]{3,120})"""
        )
        val restMatches = restPattern.findAll(text).toList()
        val exactRestMatch = restMatches.firstOrNull {
            it.groupValues[2].equals(targetDatabaseId, ignoreCase = true)
        } ?: restMatches.firstOrNull {
            it.groupValues[2].startsWith("ai-studio-", ignoreCase = true)
        } ?: restMatches.firstOrNull()

        val apiKeyRegex = Regex("""\\?["']?apiKey\\?["']?\s*[:=]\s*\\?["'](AIza[0-9A-Za-z_-]{20,60})\\?["']""")
        val projectIdRegex = Regex("""\\?["']?(?:projectId|project_id|FIRESTORE_PROJECT_ID)\\?["']?\s*[:=]\s*\\?["']([a-z][a-z0-9-]{3,80})\\?["']""")
        val appIdRegex = Regex("""\\?["']?appId\\?["']?\s*[:=]\s*\\?["'](1:[0-9]+:(?:web|android|ios):[0-9A-Za-z]+)\\?["']""")
        val dbIdRegex = Regex("""\\?["']?(?:databaseId|firestoreDatabaseId|FIRESTORE_DATABASE_ID)\\?["']?\s*[:=]\s*\\?["'](ai-studio-[a-z0-9-]+)\\?["']""", RegexOption.IGNORE_CASE)

        val apiKey = apiKeyRegex.find(text)?.groupValues?.getOrNull(1).orEmpty()
        val appId = appIdRegex.find(text)?.groupValues?.getOrNull(1).orEmpty()
        val dbIdFromField = dbIdRegex.find(text)?.groupValues?.getOrNull(1).orEmpty()

        if (exactRestMatch != null) {
            return DiscoveredFirebaseConfig(
                projectId = exactRestMatch.groupValues[1],
                apiKey = apiKey,
                appId = appId,
                databaseId = exactRestMatch.groupValues[2]
            )
        }

        val anchorIdx = text.indexOf(targetDatabaseId, ignoreCase = true)
        val searchWindow = if (anchorIdx >= 0) {
            val start = (anchorIdx - 2500).coerceAtLeast(0)
            val end = (anchorIdx + 2500).coerceAtMost(text.length)
            text.substring(start, end)
        } else {
            text
        }

        val ignoredProjectValues = setOf("your-project-id", "your_project_id", "firebase-project-id", "placeholder", "undefined", "null")
        val projectId = projectIdRegex.findAll(searchWindow)
            .mapNotNull { it.groupValues.getOrNull(1) }
            .firstOrNull { it.lowercase(Locale.ROOT) !in ignoredProjectValues }
            ?: projectIdRegex.findAll(text)
                .mapNotNull { it.groupValues.getOrNull(1) }
                .firstOrNull { it.lowercase(Locale.ROOT) !in ignoredProjectValues }
            ?: return null

        val windowedApiKey = apiKeyRegex.find(searchWindow)?.groupValues?.getOrNull(1) ?: apiKey
        val windowedAppId = appIdRegex.find(searchWindow)?.groupValues?.getOrNull(1) ?: appId

        return DiscoveredFirebaseConfig(
            projectId = projectId,
            apiKey = windowedApiKey,
            appId = windowedAppId,
            databaseId = dbIdFromField.ifBlank { targetDatabaseId }
        )
    }

    fun fetchFirestoreRestLeads(
        projectId: String,
        apiKey: String,
        databaseId: String,
        collectionName: String,
        defaultWorkspaceId: String,
        refererUrl: String = "https://samyukthayoga.com/"
    ): FirestoreRestResult {
        if (projectId.isBlank() || databaseId.isBlank() || collectionName.isBlank()) {
            return FirestoreRestResult.Failure("INVALID_CONFIG", "Project ID, Database ID, or Collection Name is missing.")
        }

        val primaryAttempt = fetchRestCollectionDocuments(
            projectId = projectId,
            apiKey = apiKey,
            databaseId = databaseId,
            collectionName = collectionName,
            defaultWorkspaceId = defaultWorkspaceId,
            refererUrl = refererUrl
        )

        val resolvedResult = if (
            primaryAttempt is FirestoreRestResult.Failure &&
            apiKey.isNotBlank() &&
            (primaryAttempt.code == "PERMISSION_DENIED" || primaryAttempt.code == "HTTP_403") &&
            primaryAttempt.message.contains("referer", ignoreCase = true)
        ) {
            fetchRestCollectionDocuments(
                projectId = projectId,
                apiKey = "",
                databaseId = databaseId,
                collectionName = collectionName,
                defaultWorkspaceId = defaultWorkspaceId,
                refererUrl = refererUrl
            )
        } else {
            primaryAttempt
        }

        if (resolvedResult is FirestoreRestResult.Success && resolvedResult.leads.isEmpty()) {
            val cgResult = runCollectionGroupRestQuery(
                projectId = projectId,
                apiKey = apiKey,
                databaseId = databaseId,
                collectionName = collectionName,
                defaultWorkspaceId = defaultWorkspaceId,
                refererUrl = refererUrl
            )
            if (cgResult is FirestoreRestResult.Success && cgResult.leads.isNotEmpty()) {
                return cgResult
            }
        }

        return resolvedResult
    }

    private fun fetchRestCollectionDocuments(
        projectId: String,
        apiKey: String,
        databaseId: String,
        collectionName: String,
        defaultWorkspaceId: String,
        refererUrl: String
    ): FirestoreRestResult {
        return try {
            val allLeads = mutableListOf<LeadEntity>()
            var pageToken: String? = null
            var pages = 0
            val cleanCol = collectionName.trimStart('/')

            do {
                val base = "https://firestore.googleapis.com/v1/projects/$projectId/databases/$databaseId/documents/$cleanCol"
                val params = buildList {
                    add("pageSize=300")
                    if (apiKey.isNotBlank()) add("key=$apiKey")
                    if (!pageToken.isNullOrBlank()) add("pageToken=$pageToken")
                }.joinToString("&")
                val url = "$base?$params"

                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", BROWSER_USER_AGENT)
                    if (refererUrl.isNotBlank()) {
                        setRequestProperty("Referer", refererUrl)
                    }
                }

                try {
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val body = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()

                    if (code !in 200..299) {
                        val parsedErr = runCatching { JSONObject(body).optJSONObject("error") }.getOrNull()
                        val errStatus = parsedErr?.optString("status").orEmpty().ifBlank { "HTTP_$code" }
                        val errMsg = parsedErr?.optString("message").orEmpty().ifBlank { "HTTP $code error reading $collectionName" }
                        return FirestoreRestResult.Failure(errStatus, errMsg)
                    }

                    val json = JSONObject(body)
                    val docs = json.optJSONArray("documents")
                    if (docs != null) {
                        for (i in 0 until docs.length()) {
                            val docObj = docs.optJSONObject(i) ?: continue
                            allLeads += parseFirestoreRestDocument(docObj, defaultWorkspaceId)
                        }
                    }
                    pageToken = json.optString("nextPageToken").takeIf { it.isNotBlank() }
                    pages++
                } finally {
                    conn.disconnect()
                }
            } while (!pageToken.isNullOrBlank() && pages < 5)

            FirestoreRestResult.Success(allLeads)
        } catch (e: Exception) {
            FirestoreRestResult.Failure("NETWORK_ERROR", e.localizedMessage ?: "Failed to query Firestore REST endpoint.")
        }
    }

    internal fun runCollectionGroupRestQuery(
        projectId: String,
        apiKey: String,
        databaseId: String,
        collectionName: String,
        defaultWorkspaceId: String,
        refererUrl: String = "https://samyukthayoga.com/"
    ): FirestoreRestResult {
        return try {
            val leafCollectionId = collectionName.trim('/').substringAfterLast('/')
            val queryUrl = buildString {
                append("https://firestore.googleapis.com/v1/projects/$projectId/databases/$databaseId/documents:runQuery")
                if (apiKey.isNotBlank()) append("?key=$apiKey")
            }
            val payload = JSONObject().put(
                "structuredQuery",
                JSONObject()
                    .put("from", JSONArray().put(JSONObject().put("collectionId", leafCollectionId).put("allDescendants", true)))
                    .put("limit", 300)
            ).toString()

            val conn = (URL(queryUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", BROWSER_USER_AGENT)
                if (refererUrl.isNotBlank()) {
                    setRequestProperty("Referer", refererUrl)
                }
                outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            }

            try {
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()
                if (code !in 200..299) {
                    val parsedErr = runCatching { JSONObject(body).optJSONObject("error") }.getOrNull()
                    val errStatus = parsedErr?.optString("status").orEmpty().ifBlank { "HTTP_$code" }
                    val errMsg = parsedErr?.optString("message").orEmpty().ifBlank { "HTTP $code error querying $collectionName" }
                    return FirestoreRestResult.Failure(errStatus, errMsg)
                }
                FirestoreRestResult.Success(parseRunQueryResponse(body, defaultWorkspaceId))
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            FirestoreRestResult.Failure("NETWORK_ERROR", e.localizedMessage ?: "Failed to run Firestore collectionGroup query.")
        }
    }

    internal fun parseRunQueryResponse(body: String, defaultWorkspaceId: String): List<LeadEntity> {
        val arr = runCatching { JSONArray(body) }.getOrNull() ?: return emptyList()
        val leads = mutableListOf<LeadEntity>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val docObj = item.optJSONObject("document") ?: continue
            leads += parseFirestoreRestDocument(docObj, defaultWorkspaceId)
        }
        return leads
    }

    internal fun parseFirestoreRestDocument(
        docObj: JSONObject,
        defaultWorkspaceId: String
    ): LeadEntity {
        val fullNamePath = docObj.optString("name")
        val docId = fullNamePath.substringAfterLast('/').ifBlank { "rest_${System.nanoTime()}" }
        val fieldsObj = docObj.optJSONObject("fields")
        val rawMap = decodeRestFieldsMap(fieldsObj)
        val createTime = docObj.optString("createTime").takeIf { it.isNotBlank() }
        val updateTime = docObj.optString("updateTime").takeIf { it.isNotBlank() }
        return mapRawDocToLeadEntity(
            id = docId,
            rawInput = rawMap,
            typed = null,
            createTimeFallback = createTime,
            updateTimeFallback = updateTime,
            defaultWorkspaceId = defaultWorkspaceId
        )
    }

    private fun decodeRestFieldsMap(fieldsObj: JSONObject?): Map<String, Any?> {
        if (fieldsObj == null) return emptyMap()
        val result = linkedMapOf<String, Any?>()
        val keys = fieldsObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            result[k] = decodeRestValue(fieldsObj.optJSONObject(k))
        }
        return result
    }

    private fun decodeRestValue(valueObj: JSONObject?): Any? {
        if (valueObj == null) return null
        return when {
            valueObj.has("stringValue") -> valueObj.optString("stringValue")
            valueObj.has("integerValue") -> valueObj.optString("integerValue").toLongOrNull() ?: valueObj.optLong("integerValue")
            valueObj.has("doubleValue") -> valueObj.optDouble("doubleValue")
            valueObj.has("booleanValue") -> valueObj.optBoolean("booleanValue")
            valueObj.has("timestampValue") -> valueObj.optString("timestampValue")
            valueObj.has("nullValue") -> null
            valueObj.has("mapValue") -> {
                val mapFields = valueObj.optJSONObject("mapValue")?.optJSONObject("fields")
                decodeRestFieldsMap(mapFields)
            }
            valueObj.has("arrayValue") -> {
                val arr = valueObj.optJSONObject("arrayValue")?.optJSONArray("values") ?: return emptyList<Any?>()
                (0 until arr.length()).map { idx -> decodeRestValue(arr.optJSONObject(idx)) }
            }
            else -> null
        }
    }

    fun mapRawDocToLeadEntity(
        id: String,
        rawInput: Map<String, Any?>,
        typed: LeadEntity?,
        createTimeFallback: Any?,
        updateTimeFallback: Any?,
        defaultWorkspaceId: String
    ): LeadEntity {
        val raw = linkedMapOf<String, Any?>()
        raw.putAll(rawInput)
        // Flatten 1-level nested form wrapper maps (e.g. data, formData, participant, booking, details)
        listOf("data", "formData", "form_data", "participant", "booking", "lead", "customer", "user", "details", "fields")
            .forEach { wrapperKey ->
                val nested = rawInput[wrapperKey] as? Map<*, *>
                nested?.forEach { (k, v) ->
                    val ks = k?.toString()
                    if (!ks.isNullOrBlank() && !raw.containsKey(ks)) {
                        raw[ks] = v
                    }
                }
            }

        fun firstStr(vararg keys: String): String {
            for (k in keys) {
                when (val v = raw[k]) {
                    is String -> if (v.isNotBlank()) return v.trim()
                    is Number -> return v.toString()
                }
            }
            return ""
        }

        var firstName = typed?.firstName?.takeIf { it.isNotBlank() }
            ?: firstStr("firstName", "first_name", "givenName", "fname")
        var lastName = typed?.lastName?.takeIf { it.isNotBlank() }
            ?: firstStr("lastName", "last_name", "familyName", "lname", "surname")

        if (firstName.isBlank()) {
            val combinedName = firstStr(
                "fullName", "full_name", "name", "guestName", "guest_name",
                "clientName", "client_name", "studentName", "student_name",
                "visitorName", "visitor_name", "leadName", "lead_name",
                "participantName", "participant_name", "userName", "user_name",
                "customerName", "customer_name", "applicantName", "displayName"
            )
            if (combinedName.isNotBlank()) {
                val parts = combinedName.split(Regex("\\s+"), limit = 2)
                firstName = parts.firstOrNull().orEmpty()
                if (lastName.isBlank()) {
                    lastName = parts.getOrNull(1).orEmpty()
                }
            }
        }
        if (firstName.isBlank()) {
            firstName = firstStr("email", "userEmail", "emailAddress").substringBefore("@").ifBlank { "Trial Guest" }
        }

        val mobile = typed?.mobile?.takeIf { it.isNotBlank() }
            ?: firstStr(
                "mobile", "mobileNumber", "mobile_number", "mobileNo", "mobile_no",
                "phone", "phoneNumber", "phone_number", "phoneNo", "phone_no",
                "contact", "contactNumber", "contact_number",
                "whatsapp", "whatsappNumber", "whatsapp_number", "whatsappNo", "tel", "telephone"
            )

        val gender = typed?.gender?.takeIf { it.isNotBlank() }
            ?: firstStr("gender", "sex").ifBlank { "Female" }

        val age = typed?.age?.takeIf { it.isNotBlank() }
            ?: firstStr("age")

        val bodyWeight = typed?.bodyWeight?.takeIf { it.isNotBlank() }
            ?: firstStr("bodyWeight", "body_weight", "weight", "weightKg")

        var health0 = typed?.healthCondition0?.takeIf { it.isNotBlank() }
            ?: firstStr("healthCondition0", "health_condition_0")
        var health1 = typed?.healthCondition1?.takeIf { it.isNotBlank() }
            ?: firstStr("healthCondition1", "health_condition_1")

        if (health0.isBlank()) {
            val hc = raw["healthConditions"] ?: raw["health_conditions"]
                ?: raw["healthIssues"] ?: raw["health_issues"]
                ?: raw["medicalConditions"] ?: raw["medical_conditions"]
                ?: raw["health"] ?: raw["healthNotes"] ?: raw["health_notes"]
                ?: raw["medicalNotes"] ?: raw["medical_notes"]
                ?: raw["concerns"] ?: raw["remarks"] ?: raw["message"] ?: raw["comments"]
                ?: (raw["notes"] as? String)
            when (hc) {
                is List<*> -> {
                    val list = hc.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotBlank) }
                    health0 = list.firstOrNull().orEmpty()
                    if (health1.isBlank() && list.size > 1) {
                        health1 = list.drop(1).joinToString(", ")
                    }
                }
                is String -> health0 = hc.trim()
            }
        }

        val trialTime = typed?.trialTime?.takeIf { it.isNotBlank() }
            ?: firstStr(
                "trialTime", "trial_time", "preferredSlot", "preferred_slot",
                "preferredTime", "preferred_time", "timeSlot", "time_slot",
                "trialSlot", "trial_slot", "selectedSlot", "selected_slot",
                "selectedTime", "selected_time", "sessionSlot", "session_slot",
                "slot", "sessionTime", "session_time", "time", "batch", "batchTime"
            )

        val yogaExperience = typed?.yogaExperience?.takeIf { it.isNotBlank() }
            ?: firstStr(
                "yogaExperience", "yoga_experience", "experience",
                "experienceLevel", "experience_level", "level", "practiceLevel", "practice_level"
            ).ifBlank { "Beginner" }

        var trialDate = typed?.trialDate?.takeIf { it.isNotBlank() }
            ?: firstStr(
                "trialDate", "trial_date", "preferredDate", "preferred_date",
                "sessionDate", "session_date", "bookingDate", "booking_date",
                "selectedDate", "selected_date", "dateOfTrial", "date_of_trial",
                "appointmentDate", "appointment_date", "visitDate", "visit_date",
                "classDate", "class_date", "scheduledDate", "scheduled_date", "date"
            )

        // Normalize string trialDate if possible, or coerce from Timestamp/Number
        if (trialDate.isNotBlank()) {
            parseFlexibleDate(trialDate)?.let { parsed ->
                trialDate = parsed.toString()
            }
        } else {
            val rawDateObj = raw["trialDate"] ?: raw["trial_date"]
                ?: raw["preferredDate"] ?: raw["preferred_date"]
                ?: raw["sessionDate"] ?: raw["session_date"]
                ?: raw["bookingDate"] ?: raw["booking_date"]
                ?: raw["selectedDate"] ?: raw["date"]
            trialDate = extractLocalDateString(rawDateObj)
        }

        val createdTs = typed?.createdAt ?: coerceToTimestamp(
            raw["createdAt"] ?: raw["created_at"] ?: raw["submittedAt"] ?: raw["timestamp"] ?: createTimeFallback
        )
        val updatedTs = typed?.updatedAt ?: coerceToTimestamp(
            raw["updatedAt"] ?: raw["updated_at"] ?: updateTimeFallback
        )

        if (trialDate.isBlank() && createdTs != null) {
            trialDate = Instant.ofEpochSecond(createdTs.seconds, createdTs.nanoseconds.toLong())
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toString()
        } else if (trialDate.isBlank()) {
            val fallbackDateStr = firstStr("createdAt", "created_at", "timestamp", "submittedAt")
            trialDate = parseFlexibleDate(fallbackDateStr)?.toString()
                ?: extractLocalDateString(createTimeFallback)
        }

        val status = typed?.status?.takeIf { it.isNotBlank() }
            ?: firstStr("status", "bookingStatus", "booking_status").ifBlank { "Pending" }

        val priority = typed?.priority
            ?: (raw["priority"] as? Number)?.toInt()?.coerceIn(0, 5)
            ?: (raw["priority"] as? String)?.toIntOrNull()?.coerceIn(0, 5)
            ?: 0

        val hasYogaMat = typed?.hasYogaMat?.takeIf { it.isNotBlank() }
            ?: when (val matVal = raw["hasYogaMat"] ?: raw["has_yoga_mat"] ?: raw["yogaMat"] ?: raw["yoga_mat"] ?: raw["matRequired"] ?: raw["mat_required"] ?: raw["needMat"] ?: raw["ownMat"] ?: raw["mat"]) {
                is Boolean -> if (matVal) "Yes I have yoga mat" else "No, borrow studio mat"
                is String -> matVal.trim()
                else -> ""
            }

        val bookingId = typed?.bookingId?.takeIf { it.isNotBlank() }
            ?: firstStr("bookingId", "booking_id", "referenceId", "reference_id")

        val passNumber = typed?.passNumber?.takeIf { it.isNotBlank() }
            ?: firstStr("passNumber", "pass_number", "passNo", "passId", "pass_id")

        val source = typed?.source?.takeIf { it.isNotBlank() }
            ?: firstStr("source").ifBlank { "Trial Booking" }

        val notes = typed?.notes?.takeIf { it.isNotEmpty() } ?: run {
            when (val rawNotes = raw["notes"]) {
                is List<*> -> rawNotes.mapNotNull { item ->
                    val m = item as? Map<*, *> ?: return@mapNotNull null
                    FollowUpNote(
                        id = m["id"]?.toString().orEmpty(),
                        category = m["category"]?.toString()?.ifBlank { "General" } ?: "General",
                        text = m["text"]?.toString().orEmpty(),
                        timestamp = m["timestamp"]?.toString().orEmpty(),
                        followUpDate = m["followUpDate"]?.toString(),
                        completed = (m["completed"] as? Boolean) ?: false
                    )
                }
                is String -> {
                    val trimmedNote = rawNotes.trim()
                    if (trimmedNote.isNotEmpty() && trimmedNote != health0) {
                        listOf(
                            FollowUpNote(
                                id = "web_note_${id}",
                                category = "Booking Note",
                                text = trimmedNote,
                                timestamp = trialDate,
                                completed = false
                            )
                        )
                    } else {
                        emptyList()
                    }
                }
                else -> emptyList()
            }
        }

        return LeadEntity(
            id = id,
            userId = typed?.userId?.takeIf { it.isNotBlank() } ?: firstStr("userId", "studioId").ifBlank { defaultWorkspaceId },
            firstName = firstName,
            lastName = lastName,
            mobile = mobile,
            gender = gender,
            age = age,
            bodyWeight = bodyWeight,
            healthCondition0 = health0,
            healthCondition1 = health1,
            trialTime = trialTime,
            yogaExperience = yogaExperience,
            trialDate = trialDate,
            status = status,
            priority = priority,
            hasYogaMat = hasYogaMat,
            bookingId = bookingId,
            passNumber = passNumber,
            source = source,
            notes = notes,
            createdAt = createdTs,
            updatedAt = updatedTs
        )
    }

    fun DocumentSnapshot.safeTimestamp(field: String): Timestamp? {
        return runCatching {
            getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }.getOrNull()
    }

    private fun extractLocalDateString(value: Any?): String {
        val ts = coerceToTimestamp(value)
        if (ts != null) {
            return Instant.ofEpochSecond(ts.seconds, ts.nanoseconds.toLong())
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toString()
        }
        return when (value) {
            is String -> parseFlexibleDate(value)?.toString().orEmpty()
            else -> ""
        }
    }

    fun coerceToTimestamp(value: Any?): Timestamp? = when (value) {
        is Timestamp -> value
        is Date -> Timestamp(value)
        is Number -> {
            val n = value.toLong()
            if (n > 1_000_000_000_000L) Timestamp(Date(n))
            else if (n > 1_000_000_000L) Timestamp(n, 0)
            else null
        }
        is String -> {
            val s = value.trim()
            if (s.isBlank()) null
            else {
                val asNum = s.toLongOrNull()
                if (asNum != null) {
                    coerceToTimestamp(asNum)
                } else {
                    runCatching { Timestamp(Date.from(Instant.parse(s))) }.getOrNull()
                        ?: runCatching { Timestamp(Date.from(OffsetDateTime.parse(s).toInstant())) }.getOrNull()
                }
            }
        }
        else -> null
    }

    fun parseFlexibleDate(dateStr: String): LocalDate? {
        val trimmed = dateStr.trim()
        if (trimmed.isBlank()) return null

        // Strip leading weekday names like "Mon, 23 Nov 2026" or "Monday, Nov 23, 2026"
        val withoutWeekday = trimmed.replace(
            Regex("""^(Mon|Tue|Wed|Thu|Fri|Sat|Sun)[a-z]*,?\s+""", RegexOption.IGNORE_CASE),
            ""
        ).trim()

        if (withoutWeekday.length >= 10 && withoutWeekday[4] == '-' && withoutWeekday[7] == '-') {
            runCatching { return LocalDate.parse(withoutWeekday.take(10)) }
        }
        runCatching { return OffsetDateTime.parse(withoutWeekday).toLocalDate() }
        runCatching { return Instant.parse(withoutWeekday).atZone(ZoneId.systemDefault()).toLocalDate() }

        val asEpoch = withoutWeekday.toLongOrNull()
        if (asEpoch != null && asEpoch > 1_000_000_000L) {
            val millis = if (asEpoch < 10_000_000_000L) asEpoch * 1000L else asEpoch
            return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
        }

        val formats = listOf(
            DateTimeFormatter.ofPattern("yyyy-M-d", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d-M-yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d/M/yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("M/d/yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d-MMM-yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MMMM dd, yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.ENGLISH)
        )
        for (fmt in formats) {
            runCatching { return LocalDate.parse(withoutWeekday, fmt) }
        }
        return null
    }

    private fun fetchTextUrl(rawUrl: String): Pair<String, String>? {
        return runCatching {
            var currentUrl = rawUrl
            var connection: HttpURLConnection? = null
            var redirects = 0
            while (redirects < MAX_REDIRECTS) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    requestMethod = "GET"
                    setRequestProperty("Accept", "text/html,application/javascript,text/javascript,application/json,*/*;q=0.8")
                    setRequestProperty("User-Agent", BROWSER_USER_AGENT)
                }
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val loc = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (loc.isNullOrBlank()) return null
                    currentUrl = URL(URL(currentUrl), loc).toString()
                    redirects++
                    continue
                }
                connection = conn
                break
            }
            val finalConn = connection ?: return null
            try {
                if (finalConn.responseCode !in 200..299) return null
                val reader = BufferedReader(InputStreamReader(finalConn.inputStream, Charsets.UTF_8))
                val sb = StringBuilder()
                val buf = CharArray(8192)
                var total = 0
                while (total < MAX_SCAN_BYTES) {
                    val read = reader.read(buf)
                    if (read == -1) break
                    sb.appendRange(buf, 0, read)
                    total += read
                }
                currentUrl to sb.toString()
            } finally {
                finalConn.disconnect()
            }
        }.getOrNull()
    }

    private fun extractAttributeUrls(html: String, baseUrl: String, tag: String, attr: String): List<String> {
        val pattern = Regex(
            """<$tag\b[^>]*?\b$attr\s*=\s*["']([^"']+)["']""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        return pattern.findAll(html)
            .mapNotNull { match ->
                val raw = match.groupValues.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                if (raw.startsWith("data:") || raw.startsWith("javascript:")) return@mapNotNull null
                runCatching { URL(URL(baseUrl), raw).toString() }.getOrNull()
            }
            .toList()
    }
}
