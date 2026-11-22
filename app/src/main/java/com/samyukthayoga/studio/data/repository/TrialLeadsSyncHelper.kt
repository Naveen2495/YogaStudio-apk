package com.samyukthayoga.studio.data.repository

import com.samyukthayoga.studio.data.model.FollowUpNote
import com.samyukthayoga.studio.data.model.LeadEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

sealed interface TrialLeadSyncOutcome {
    data class Imported(
        val addedCount: Int,
        val skippedDuplicates: Int,
        val totalParsed: Int,
        val sourceFormat: String
    ) : TrialLeadSyncOutcome

    data class PublicFormPageDetected(
        val pageUrl: String,
        val pageTitle: String,
        val formProvider: String,
        val embeddedFormUrl: String?
    ) : TrialLeadSyncOutcome

    data class Error(val message: String) : TrialLeadSyncOutcome
}

sealed interface RemoteLeadFetchResult {
    data class LeadsParsed(
        val leads: List<LeadEntity>,
        val formatLabel: String
    ) : RemoteLeadFetchResult

    data class HtmlBookingPage(
        val resolvedUrl: String,
        val pageTitle: String,
        val formProvider: String,
        val embeddedFormUrl: String?
    ) : RemoteLeadFetchResult

    data class Failure(val message: String) : RemoteLeadFetchResult
}

object TrialLeadsSyncHelper {

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val MAX_REDIRECTS = 5

    fun fetchAndParseUrl(rawUrl: String, sourceLabel: String = "samyukthayoga.com"): RemoteLeadFetchResult {
        val normalizedUrl = normalizeHttpUrl(rawUrl)
            ?: return RemoteLeadFetchResult.Failure("Enter a valid https:// booking or feed URL.")

        return try {
            var currentUrl = normalizedUrl
            var connection: HttpURLConnection? = null
            var redirects = 0

            while (redirects < MAX_REDIRECTS) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    requestMethod = "GET"
                    setRequestProperty(
                        "Accept",
                        "application/json, text/csv, text/tab-separated-values, text/plain, text/html;q=0.9"
                    )
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                    )
                }
                val code = conn.responseCode
                if (code in listOf(
                        HttpURLConnection.HTTP_MOVED_PERM,
                        HttpURLConnection.HTTP_MOVED_TEMP,
                        HttpURLConnection.HTTP_SEE_OTHER,
                        307,
                        308
                    )
                ) {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (location.isNullOrBlank()) {
                        return RemoteLeadFetchResult.Failure("Redirect location missing (HTTP $code).")
                    }
                    currentUrl = URL(URL(currentUrl), location).toString()
                    redirects++
                    continue
                }
                connection = conn
                break
            }

            val finalConn = connection
                ?: return RemoteLeadFetchResult.Failure("Too many redirects while loading $normalizedUrl.")

            try {
                val statusCode = finalConn.responseCode
                if (statusCode !in 200..299) {
                    return RemoteLeadFetchResult.Failure("Server returned HTTP $statusCode for $currentUrl.")
                }

                val contentType = finalConn.contentType.orEmpty().lowercase(Locale.ROOT)
                val body = BufferedReader(InputStreamReader(finalConn.inputStream, Charsets.UTF_8))
                    .use { it.readText() }

                classifyAndParse(
                    body = body,
                    contentType = contentType,
                    resolvedUrl = currentUrl,
                    sourceLabel = sourceLabel
                )
            } finally {
                finalConn.disconnect()
            }
        } catch (e: Exception) {
            RemoteLeadFetchResult.Failure(
                e.localizedMessage ?: "Unable to connect to $normalizedUrl."
            )
        }
    }

    internal fun classifyAndParse(
        body: String,
        contentType: String,
        resolvedUrl: String,
        sourceLabel: String
    ): RemoteLeadFetchResult {
        val trimmed = body.trimStart('\uFEFF').trim()
        if (trimmed.isEmpty()) {
            return RemoteLeadFetchResult.Failure("The URL returned an empty response.")
        }

        val looksJson = contentType.contains("json") ||
            trimmed.startsWith("[") ||
            trimmed.startsWith("{")
        if (looksJson) {
            val leads = parseJsonLeads(trimmed, sourceLabel)
            if (leads.isNotEmpty()) {
                return RemoteLeadFetchResult.LeadsParsed(leads, "JSON Feed")
            }
        }

        val looksHtml = contentType.contains("html") ||
            trimmed.startsWith("<!doctype", ignoreCase = true) ||
            trimmed.startsWith("<html", ignoreCase = true) ||
            trimmed.contains("<form", ignoreCase = true)

        if (looksHtml && !contentType.contains("csv")) {
            val detection = inspectBookingPageHtml(trimmed)
            return RemoteLeadFetchResult.HtmlBookingPage(
                resolvedUrl = resolvedUrl,
                pageTitle = detection.pageTitle,
                formProvider = detection.formProvider,
                embeddedFormUrl = detection.embeddedFormUrl
            )
        }

        val csvLeads = parseDelimitedLeads(trimmed, sourceLabel)
        if (csvLeads.isNotEmpty()) {
            val formatLabel = if (contentType.contains("tab") || resolvedUrl.contains("tsv", ignoreCase = true)) {
                "TSV Feed"
            } else {
                "CSV Feed"
            }
            return RemoteLeadFetchResult.LeadsParsed(csvLeads, formatLabel)
        }

        return if (looksJson) {
            RemoteLeadFetchResult.LeadsParsed(emptyList(), "JSON Feed")
        } else {
            RemoteLeadFetchResult.Failure("No recognizable trial lead rows (CSV or JSON) were found at this URL.")
        }
    }

    fun parseDocumentText(rawText: String, sourceLabel: String = "Website Import"): List<LeadEntity> {
        val trimmed = rawText.trimStart('\uFEFF').trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            val jsonLeads = parseJsonLeads(trimmed, sourceLabel)
            if (jsonLeads.isNotEmpty()) return jsonLeads
        }
        return parseDelimitedLeads(trimmed, sourceLabel)
    }

    fun parseJsonLeads(rawJson: String, sourceLabel: String = "Website Feed"): List<LeadEntity> {
        val trimmed = rawJson.trimStart('\uFEFF').trim()
        val array: JSONArray = when {
            trimmed.startsWith("[") -> runCatching { JSONArray(trimmed) }.getOrNull() ?: return emptyList()
            trimmed.startsWith("{") -> {
                val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return emptyList()
                extractArrayFromObject(root) ?: return emptyList()
            }
            else -> return emptyList()
        }

        val result = ArrayList<LeadEntity>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val map = linkedMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val rawVal = obj.opt(key)
                if (rawVal != null && rawVal != JSONObject.NULL) {
                    val strVal = when (rawVal) {
                        is JSONArray -> (0 until rawVal.length())
                            .mapNotNull { idx -> rawVal.opt(idx)?.toString()?.trim()?.takeIf(String::isNotBlank) }
                            .joinToString(", ")
                        is JSONObject -> rawVal.toString()
                        else -> rawVal.toString().trim()
                    }
                    if (strVal.isNotEmpty()) {
                        map[normalizeKey(key)] = strVal
                    }
                }
            }
            mapToLeadEntity(map, sourceLabel)?.let { result.add(it) }
        }
        return result
    }

    private fun extractArrayFromObject(root: JSONObject): JSONArray? {
        val candidateKeys = listOf(
            "leads", "data", "submissions", "entries", "records", "bookings", "trials", "rows", "items", "result"
        )
        for (k in candidateKeys) {
            val direct = root.optJSONArray(k)
            if (direct != null) return direct
        }
        val nestedData = root.optJSONObject("data") ?: root.optJSONObject("result")
        if (nestedData != null) {
            for (k in candidateKeys) {
                val nested = nestedData.optJSONArray(k)
                if (nested != null) return nested
            }
        }
        val allKeys = root.keys()
        while (allKeys.hasNext()) {
            val arr = root.optJSONArray(allKeys.next())
            if (arr != null) return arr
        }
        return null
    }

    fun parseDelimitedLeads(rawText: String, sourceLabel: String = "Website Import"): List<LeadEntity> {
        val clean = rawText.trimStart('\uFEFF')
        val firstLine = clean.lineSequence().firstOrNull { it.isNotBlank() } ?: return emptyList()
        val delimiter = if (firstLine.count { it == '\t' } > firstLine.count { it == ',' }) '\t' else ','
        val rows = parseCsvRows(clean, delimiter).filter { row -> row.any { it.isNotBlank() } }
        if (rows.size < 2) return emptyList()

        val headers = rows.first().map { normalizeKey(it) }
        val result = ArrayList<LeadEntity>(rows.size - 1)
        for (r in 1 until rows.size) {
            val values = rows[r]
            val map = linkedMapOf<String, String>()
            headers.forEachIndexed { idx, key ->
                if (key.isNotBlank() && idx < values.size) {
                    val v = values[idx].trim()
                    if (v.isNotEmpty()) {
                        map[key] = v
                    }
                }
            }
            mapToLeadEntity(map, sourceLabel)?.let { result.add(it) }
        }
        return result
    }

    private fun mapToLeadEntity(fields: Map<String, String>, defaultSource: String): LeadEntity? {
        fun pick(vararg keys: String): String {
            for (k in keys) {
                val v = fields[k]
                if (!v.isNullOrBlank()) return v.trim()
            }
            return ""
        }

        var firstName = pick("firstname", "fname", "givenname")
        var lastName = pick("lastname", "lname", "familyname", "surname")
        if (firstName.isBlank()) {
            val fullName = pick("fullname", "name", "studentname", "clientname", "visitorname", "guestname", "leadname")
            if (fullName.isNotBlank()) {
                val parts = fullName.split(Regex("\\s+"), limit = 2)
                firstName = parts.firstOrNull().orEmpty()
                if (lastName.isBlank()) {
                    lastName = parts.getOrNull(1).orEmpty()
                }
            }
        }

        val mobile = pick("mobile", "mobilenumber", "phone", "phonenumber", "whatsapp", "whatsappnumber", "contact", "contactnumber", "tel")
        if (firstName.isBlank() && mobile.isBlank()) return null

        val gender = pick("gender", "sex").ifBlank { "Female" }
        val age = pick("age")
        val bodyWeight = pick("bodyweight", "weight", "weightkg")
        val health0 = pick("healthcondition0", "healthconditions", "healthissues", "medicalconditions", "healthnote", "concerns", "notes")
        val health1 = pick("healthcondition1")
        val trialDate = pick("trialdate", "preferreddate", "sessiondate", "bookingdate", "date", "startdate")
        val trialTime = pick("trialtime", "preferredslot", "timeslot", "slot", "sessiontime", "time", "batch")
        val experience = pick("yogaexperience", "experience", "experiencelevel", "level").ifBlank { "Beginner" }
        val rawMat = pick("hasyogamat", "yogamat", "mat")
        val hasYogaMat = when (rawMat.lowercase(Locale.ROOT)) {
            "true", "yes" -> "Yes I have yoga mat"
            "false", "no" -> "No, borrow studio mat"
            else -> rawMat
        }
        val rawStatus = pick("status", "bookingstatus", "leadstatus")
        val normalizedStatus = when (rawStatus.lowercase(Locale.ROOT)) {
            "", "confirmed", "pending", "new", "booked" -> "Pending"
            "attended", "trial completed", "completed" -> "Trial Completed"
            "trial postponed", "postponed", "rescheduled" -> "Trial Postponed"
            "membership purchased", "converted", "enrolled", "joined" -> "Membership Purchased"
            "not interested", "cancelled", "closed" -> "Not Interested"
            else -> "Pending"
        }
        val priority = pick("priority").toIntOrNull()?.coerceIn(0, 5) ?: 0
        val bookingId = pick("bookingid", "referenceid", "submissionid", "entryid", "id")
        val passNumber = pick("passnumber", "passno", "passid")
        val source = pick("source").ifBlank { defaultSource }

        val followUpNotes = buildList {
            if (health0.isNotBlank() && !health0.equals("No health issues", ignoreCase = true)) {
                add(
                    FollowUpNote(
                        id = "import_h_${System.nanoTime()}",
                        category = "Health",
                        text = "Health considerations: $health0",
                        timestamp = trialDate,
                        completed = false
                    )
                )
            }
        }

        return LeadEntity(
            id = "",
            firstName = firstName.ifBlank { "Guest" }.take(80),
            lastName = lastName.take(80),
            mobile = mobile.take(30),
            gender = gender.take(30),
            age = age.take(20),
            bodyWeight = bodyWeight.take(20),
            healthCondition0 = health0.take(200),
            healthCondition1 = health1.take(200),
            trialTime = trialTime.take(60),
            yogaExperience = experience.take(60),
            trialDate = trialDate.take(30),
            status = normalizedStatus,
            priority = priority,
            hasYogaMat = hasYogaMat.take(60),
            bookingId = bookingId.take(40),
            passNumber = passNumber.take(40),
            source = source.take(60),
            notes = followUpNotes
        )
    }

    internal data class HtmlInspection(
        val pageTitle: String,
        val formProvider: String,
        val embeddedFormUrl: String?
    )

    internal fun inspectBookingPageHtml(html: String): HtmlInspection {
        val titleMatch = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)
        val rawTitle = titleMatch?.groupValues?.getOrNull(1)
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            .orEmpty()
            .ifBlank { "Book a Free Trial" }

        val lower = html.lowercase(Locale.ROOT)
        val zohoIframeMatch = Regex("https?://[^\"'\\s>]*zohopublic[^\"'\\s>]+", RegexOption.IGNORE_CASE).find(html)
        val googleFormsMatch = Regex("https?://docs\\.google\\.com/forms/[^\"'\\s>]+", RegexOption.IGNORE_CASE).find(html)

        val provider = when {
            zohoIframeMatch != null || lower.contains("zohopublic") || lower.contains("zohoforms") -> "Zoho Forms"
            googleFormsMatch != null -> "Google Forms"
            lower.contains("wpforms") -> "WPForms (WordPress)"
            lower.contains("wpcf7") -> "Contact Form 7 (WordPress)"
            lower.contains("elementor-form") -> "Elementor Form (WordPress)"
            lower.contains("gform_wrapper") -> "Gravity Forms (WordPress)"
            lower.contains("fluentform") -> "Fluent Forms (WordPress)"
            else -> "Web Booking Form"
        }

        val embedUrl = zohoIframeMatch?.value ?: googleFormsMatch?.value
        return HtmlInspection(
            pageTitle = rawTitle,
            formProvider = provider,
            embeddedFormUrl = embedUrl
        )
    }

    private fun parseCsvRows(input: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < input.length && input[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    delimiter -> {
                        currentRow.add(field.toString())
                        field.clear()
                    }
                    '\r' -> {
                        if (i + 1 < input.length && input[i + 1] == '\n') i++
                        currentRow.add(field.toString())
                        field.clear()
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        field.clear()
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> field.append(ch)
                }
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }

    private fun normalizeKey(key: String): String =
        key.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "")

    fun normalizeHttpUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return runCatching {
            val parsed = URL(withScheme)
            if (parsed.protocol == "http" || parsed.protocol == "https") parsed.toString() else null
        }.getOrNull()
    }
}
