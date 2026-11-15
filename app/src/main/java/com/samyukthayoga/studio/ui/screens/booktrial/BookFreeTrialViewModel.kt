package com.samyukthayoga.studio.ui.screens.booktrial

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.samyukthayoga.studio.R
import com.samyukthayoga.studio.data.model.LeadEntity
import com.samyukthayoga.studio.data.repository.StudioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class BookFreeTrialUiState(
    val firstName: String = "",
    val lastName: String = "",
    val mobile: String = "",
    val gender: String = "Female",
    val age: String = "",
    val bodyWeight: String = "",
    val yogaExperience: String = "Beginner",
    val trialDate: LocalDate = nextWeekday(LocalDate.now()),
    val trialTime: String = "7:00 - 8:00 AM",
    val hasYogaMat: String = "Yes I have yoga mat",
    val selectedHealthConditions: Set<String> = emptySet(),
    val upcomingWeekdays: List<LocalDate> = nextWeekdays(LocalDate.now(), 6),
    val dateError: String? = null,
    val formError: String? = null,
    val isSubmitting: Boolean = false,
    val bookedPassLead: LeadEntity? = null,
    val qrBitmap: Bitmap? = null,
    val fullPassBitmap: Bitmap? = null,
    val isPassDownloaded: Boolean = false
) {
    companion object {
        fun nextWeekday(from: LocalDate): LocalDate {
            var d = from
            while (d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY) {
                d = d.plusDays(1)
            }
            return d
        }

        fun nextWeekdays(from: LocalDate, count: Int): List<LocalDate> {
            val result = mutableListOf<LocalDate>()
            var d = from
            while (result.size < count) {
                if (d.dayOfWeek != DayOfWeek.SATURDAY && d.dayOfWeek != DayOfWeek.SUNDAY) {
                    result += d
                }
                d = d.plusDays(1)
            }
            return result
        }
    }
}

class BookFreeTrialViewModel(
    private val repository: StudioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookFreeTrialUiState())
    val uiState: StateFlow<BookFreeTrialUiState> = _uiState.asStateFlow()

    fun updateFirstName(v: String) = _uiState.update { it.copy(firstName = v, formError = null) }
    fun updateLastName(v: String) = _uiState.update { it.copy(lastName = v) }
    fun updateMobile(v: String) = _uiState.update { it.copy(mobile = v, formError = null) }
    fun updateGender(v: String) = _uiState.update { it.copy(gender = v) }
    fun updateAge(v: String) = _uiState.update { it.copy(age = v) }
    fun updateBodyWeight(v: String) = _uiState.update { it.copy(bodyWeight = v) }
    fun updateExperience(v: String) = _uiState.update { it.copy(yogaExperience = v) }
    fun updateTrialTime(v: String) = _uiState.update { it.copy(trialTime = v) }
    fun updateHasYogaMat(v: String) = _uiState.update { it.copy(hasYogaMat = v) }

    fun setFullPassBitmap(bitmap: Bitmap) {
        _uiState.update { it.copy(fullPassBitmap = bitmap) }
    }

    fun setPassDownloaded(downloaded: Boolean) {
        _uiState.update { it.copy(isPassDownloaded = downloaded) }
    }

    fun toggleHealthCondition(condition: String) {
        _uiState.update { state ->
            val updated = when {
                condition == "None" -> if ("None" in state.selectedHealthConditions) emptySet() else setOf("None")
                condition in state.selectedHealthConditions -> state.selectedHealthConditions - condition
                else -> (state.selectedHealthConditions - "None") + condition
            }
            state.copy(selectedHealthConditions = updated)
        }
    }

    fun selectTrialDate(date: LocalDate) {
        val isWeekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
        if (isWeekend) {
            _uiState.update {
                it.copy(dateError = "Trial sessions run Monday to Friday. Please choose a weekday.")
            }
        } else {
            _uiState.update { it.copy(trialDate = date, dateError = null) }
        }
    }

    fun submitBooking() {
        val s = _uiState.value
        if (s.firstName.trim().isEmpty() || s.mobile.trim().length < 8) {
            _uiState.update { it.copy(formError = "Please enter your first name and a valid 10-digit mobile number.") }
            return
        }
        if (s.trialDate.dayOfWeek == DayOfWeek.SATURDAY || s.trialDate.dayOfWeek == DayOfWeek.SUNDAY) {
            _uiState.update { it.copy(dateError = "Trial sessions are available Monday–Friday only.") }
            return
        }

        _uiState.update { it.copy(isSubmitting = true, formError = null) }
        viewModelScope.launch {
            val nowId = System.currentTimeMillis()
            val bookingId = "SAM-${(nowId % 100000).toString().padStart(5, '0')}"
            val passNumber = "EX${(10000..99999).random()}"
            val conditionsList = s.selectedHealthConditions.toList()
            val formattedDate = s.trialDate.format(DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH))

            val lead = LeadEntity(
                id = "",
                firstName = s.firstName.trim(),
                lastName = s.lastName.trim(),
                mobile = s.mobile.trim(),
                gender = s.gender,
                age = s.age.trim(),
                bodyWeight = s.bodyWeight.trim(),
                healthCondition0 = conditionsList.getOrElse(0) { "" },
                healthCondition1 = conditionsList.drop(1).joinToString(", "),
                trialTime = s.trialTime,
                yogaExperience = s.yogaExperience,
                trialDate = formattedDate,
                status = "Pending",
                priority = 3,
                hasYogaMat = s.hasYogaMat,
                bookingId = bookingId,
                passNumber = passNumber,
                source = "Book Trial Page"
            )
            val result = runCatching {
                val savedId = repository.saveLead(lead)
                lead.copy(id = savedId)
            }
            result.onSuccess { savedLead ->
                val qrPayload = "SAMYUKTHA_TRIAL|$passNumber|$bookingId|${savedLead.fullName}|${savedLead.mobile}|$formattedDate|${s.trialTime}"
                val bitmap = generateQrBitmap(qrPayload)
                _uiState.update { it.copy(isSubmitting = false, bookedPassLead = savedLead, qrBitmap = bitmap) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        formError = err.localizedMessage ?: "Failed to save trial booking to Firestore."
                    )
                }
            }
        }
    }

    fun resetForm() {
        _uiState.value = BookFreeTrialUiState()
    }

    fun generateFullPassCardBitmap(context: Context, lead: LeadEntity, qrBitmap: Bitmap?): Bitmap {
        val width = 1100
        val height = 920
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Outer canvas background
        canvas.drawColor(0xFFFAF5EE.toInt())

        // Card container
        val cardRect = RectF(36f, 36f, 1064f, 884f)
        val cardRadius = 28f
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFDF9.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2D5C7.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, borderPaint)

        // Left accent bar (Terracotta red #8D3921)
        canvas.save()
        val clipPath = Path().apply {
            addRoundRect(cardRect, cardRadius, cardRadius, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF8D3921.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRect(36f, 36f, 48f, 884f, accentPaint)
        canvas.restore()

        // Typefaces
        val outfitFont = runCatching {
            ResourcesCompat.getFont(context, R.font.outfit)
        }.getOrNull() ?: Typeface.SANS_SERIF

        val regularTypeface = Typeface.create(outfitFont, Typeface.NORMAL)
        val boldTypeface = Typeface.create(outfitFont, Typeface.BOLD)
        val italicTypeface = Typeface.create(outfitFont, Typeface.ITALIC)

        // Logo
        val logoRaw = BitmapFactory.decodeResource(context.resources, R.drawable.brand_logo)
        if (logoRaw != null) {
            val logoScaled = Bitmap.createScaledBitmap(logoRaw, 52, 52, true)
            canvas.drawBitmap(logoScaled, 74f, 62f, null)
        }

        // Tagline: "Realign, transform, and thrive."
        val taglinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = italicTypeface
            textSize = 24f
            color = 0xFF7D6F65.toInt()
        }
        canvas.drawText("Realign, transform, and thrive.", 138f, 96f, taglinePaint)

        // Title: "YOUR ENTRY PASS"
        val entryPassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 17f
            color = 0xFF983B1F.toInt()
        }
        canvas.drawText("YOUR ENTRY PASS", 74f, 154f, entryPassPaint)

        // Heading: "TRIAL YOGA SESSION"
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 38f
            color = 0xFF231A15.toInt()
        }
        canvas.drawText("TRIAL YOGA SESSION", 74f, 202f, titlePaint)

        // Details Grid
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 15f
            color = 0xFF8E7E74.toInt()
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 24f
            color = 0xFF231A15.toInt()
        }

        val col1 = 74f
        val col2 = 430f

        // Row 1
        canvas.drawText("PASS NUMBER", col1, 248f, labelPaint)
        canvas.drawText(lead.passNumber.ifBlank { "EX768947159" }, col1, 278f, valuePaint)

        canvas.drawText("VALID FOR", col2, 248f, labelPaint)
        canvas.drawText("ONE TRIAL", col2, 278f, valuePaint)

        // Row 2
        canvas.drawText("DATE", col1, 318f, labelPaint)
        canvas.drawText(lead.trialDate.ifBlank { "16 Nov 2026" }, col1, 348f, valuePaint)

        canvas.drawText("SESSION TIME", col2, 318f, labelPaint)
        canvas.drawText(lead.trialTime.ifBlank { "8:00 AM – 9:00 AM" }, col2, 348f, valuePaint)

        // Row 3
        canvas.drawText("LOCATION", col1, 388f, labelPaint)
        canvas.drawText("Borewell Road, Whitefield", col1, 418f, valuePaint)

        canvas.drawText("MEMBER", col2, 388f, labelPaint)
        canvas.drawText(lead.fullName.ifBlank { "MEMBER" }, col2, 418f, valuePaint)

        // QR Code on right
        val qrBox = RectF(760f, 340f, 1010f, 610f)
        val qrBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(qrBox, 20f, 20f, qrBoxPaint)

        val qrBoxBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2D5C7.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        canvas.drawRoundRect(qrBox, 20f, 20f, qrBoxBorder)

        if (qrBitmap != null) {
            val qrScaled = Bitmap.createScaledBitmap(qrBitmap, 200, 200, true)
            canvas.drawBitmap(qrScaled, 785f, 360f, null)
        }

        val scanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 15f
            color = 0xFF983B1F.toInt()
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("SCAN AT ENTRY", 885f, 592f, scanPaint)

        // Callout Box (Light tan background) containing all specified notices
        val calloutRect = RectF(74f, 456f, 730f, 746f)
        val calloutBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF5EFE6.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(calloutRect, 18f, 18f, calloutBg)

        val calloutBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE8DDCF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(calloutRect, 18f, 18f, calloutBorder)

        val calloutHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 21f
            color = 0xFF983B1F.toInt()
        }
        canvas.drawText("✨ Thank you for booking your session!", 98f, 498f, calloutHeaderPaint)

        val calloutBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTypeface
            textSize = 17f
            color = 0xFF352B24.toInt()
        }
        canvas.drawText("Please arrive at the location at least 5 minutes before your scheduled time.", 98f, 538f, calloutBodyPaint)
        canvas.drawText("If you miss the session, a new pass must be purchased for ₹299.", 98f, 574f, calloutBodyPaint)

        val calloutMutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTypeface
            textSize = 17f
            color = 0xFF5A4C43.toInt()
        }
        canvas.drawText("We provide only one complimentary (free) pass.", 98f, 630f, calloutMutedPaint)
        canvas.drawText("Thank you for your understanding.", 98f, 666f, calloutMutedPaint)

        val calloutFooterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 18f
            color = 0xFF231A15.toInt()
        }
        canvas.drawText("We look forward to seeing you!", 98f, 706f, calloutFooterPaint)

        return bitmap
    }

    fun savePassToDownloads(context: Context, bitmap: Bitmap, passNumber: String): Uri? {
        return runCatching {
            val filename = "SamyukthaYoga_TrialPass_$passNumber.png"
            var savedUri: Uri? = null
            val fos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val imageUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                savedUri = imageUri
                imageUri?.let { resolver.openOutputStream(it) }
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                downloadsDir.mkdirs()
                val file = File(downloadsDir, filename)
                savedUri = Uri.fromFile(file)
                FileOutputStream(file)
            }
            fos?.use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            savedUri
        }.getOrNull()
    }

    fun cachePassForSharing(context: Context, bitmap: Bitmap, passNumber: String): Uri? {
        return runCatching {
            val passDir = File(context.cacheDir, "passes").apply { mkdirs() }
            val passFile = File(passDir, "SamyukthaYoga_TrialPass_$passNumber.png")
            FileOutputStream(passFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", passFile)
        }.getOrNull()
    }

    private fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        return runCatching {
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(x, y, if (matrix[x, y]) AndroidColor.parseColor("#2F2722") else AndroidColor.WHITE)
                }
            }
            bmp
        }.getOrNull()
    }

    companion object {
        val MORNING_SLOTS = listOf(
            "7:00 - 8:00 AM",
            "8:00 - 9:00 AM",
            "9:15 - 10:15 AM"
        )
        val EVENING_SLOTS = listOf(
            "5:30 - 6:30 PM"
        )
        val TRIAL_SLOTS = MORNING_SLOTS + EVENING_SLOTS
        val MAT_OPTIONS = listOf(
            "Yes I have yoga mat",
            "No, I need a studio mat"
        )
        val EXPERIENCE_LEVELS = listOf("Beginner", "Intermediate", "Advanced", "Returning Practitioner")
        val HEALTH_CONDITIONS = listOf(
            "Back pain",
            "No health issues",
            "Joint issues",
            "Allergies",
            "High blood pressure",
            "Obesity",
            "Difficulty in focusing",
            "Stress",
            "Low blood pressure",
            "Insomnia and sleep issues",
            "Physical weakness",
            "Flexibility issues",
            "Heart problem",
            "Hormonal imbalance",
            "Frequent migraines",
            "Cervical spondylosis",
            "Gastric problem",
            "Thyroid",
            "PCOD",
            "Digestion issues",
            "Arthritis"
        )
    }
}
