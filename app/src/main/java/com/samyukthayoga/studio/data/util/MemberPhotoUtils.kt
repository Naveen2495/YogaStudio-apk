package com.samyukthayoga.studio.data.util

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.util.Log
import coil.map.Mapper
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.Options
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.DocumentSnapshot
import java.net.URLEncoder
import java.util.Locale

/**
 * Resolves, normalizes, and decodes member profile photo values written by either
 * the Studio app or the Members app across Cloud Firestore.
 *
 * Supports:
 * - Standard HTTPS / HTTP URLs (including Google Drive & Dropbox share links)
 * - Firebase Storage gs:// URIs
 * - Inline RFC 2397 data URIs (data:image/...;base64,...)
 * - Raw Base64-encoded JPEG / PNG / WebP / GIF payloads
 * - Firestore Blob binary fields
 * - Same-app local content:// or file:// URIs (gracefully skips cross-app private URIs)
 */
object MemberPhotoUtils {

    private const val TAG = "MemberPhotoUtils"

    const val MAX_MEMBER_PHOTO_FIELD_LENGTH = 700_000
    const val MAX_ATTENDANCE_PHOTO_URL_LENGTH = 500

    private val PHOTO_STRING_KEYS = listOf(
        "photoUri",
        "photoUrl",
        "photoURL",
        "profilePhotoUrl",
        "profilePhotoUri",
        "profilePhoto",
        "profileImageUrl",
        "profileImage",
        "avatarUrl",
        "avatarUri",
        "avatar",
        "imageUrl",
        "imageUri",
        "pictureUrl",
        "picture",
        "photo",
        "photoBase64",
        "photoDataUri",
        "photoData",
        "profilePhotoBase64",
        "avatarBase64",
        "imageBase64"
    )

    private val PHOTO_BLOB_KEYS = listOf(
        "photoBlob",
        "photoBytes",
        "avatarBlob",
        "imageBlob",
        "photo",
        "photoData"
    )

    private val NESTED_MAP_KEYS = listOf("url", "uri", "downloadUrl", "downloadURL", "src", "dataUri", "base64")
    private val DRIVE_FILE_REGEX = Regex("""drive\.google\.com/file/d/([a-zA-Z0-9_-]+)""", RegexOption.IGNORE_CASE)
    private val DRIVE_OPEN_ID_REGEX = Regex("""[?&]id=([a-zA-Z0-9_-]+)""")
    private val WHITESPACE_REGEX = Regex("""\s+""")

    /**
     * Extracts the highest-priority syncable photo source from a Firestore document.
     * Priority:
     * 1. Remote cloud URL (https://, http://, gs://)
     * 2. Inline Base64 data URI, raw Base64 image, or Firestore Blob
     * 3. Any remaining non-blank URI (e.g. local content:// or file://)
     */
    fun extractBestPhotoSource(doc: DocumentSnapshot): String {
        var firstCloudUrl: String? = null
        var firstInlineData: String? = null
        var firstFallback: String? = null

        fun consider(raw: String?) {
            val cleaned = cleanRawString(raw)
            if (cleaned.isEmpty()) return
            when {
                isRemoteCloudUrl(cleaned) -> {
                    if (firstCloudUrl == null) firstCloudUrl = normalizePhotoSource(cleaned)
                }
                isBase64ImageSource(cleaned) -> {
                    if (firstInlineData == null) firstInlineData = cleaned
                }
                else -> {
                    if (firstFallback == null) firstFallback = cleaned
                }
            }
        }

        for (key in PHOTO_STRING_KEYS) {
            when (val value = doc.get(key)) {
                is String -> consider(value)
                is Blob -> {
                    if (firstInlineData == null) {
                        val bytes = value.toBytes()
                        if (bytes.isNotEmpty()) {
                            firstInlineData = "data:image/jpeg;base64," +
                                Base64.encodeToString(bytes, Base64.NO_WRAP)
                        }
                    }
                }
                is Map<*, *> -> {
                    for (nestedKey in NESTED_MAP_KEYS) {
                        val nestedVal = value[nestedKey] as? String
                        if (!nestedVal.isNullOrBlank()) consider(nestedVal)
                    }
                }
            }
            if (firstCloudUrl != null) return firstCloudUrl!!
        }

        if (firstInlineData == null) {
            for (key in PHOTO_BLOB_KEYS) {
                val blob = doc.get(key) as? Blob ?: continue
                val bytes = blob.toBytes()
                if (bytes.isNotEmpty()) {
                    firstInlineData = "data:image/jpeg;base64," +
                        Base64.encodeToString(bytes, Base64.NO_WRAP)
                    break
                }
            }
        }

        return firstCloudUrl ?: firstInlineData ?: firstFallback.orEmpty()
    }

    fun isSyncableCrossDevicePhoto(raw: String?): Boolean {
        val cleaned = cleanRawString(raw)
        if (cleaned.isEmpty()) return false
        return isRemoteCloudUrl(cleaned) || isBase64ImageSource(cleaned)
    }

    /**
     * Returns a compact URL safe to embed inside attendance check-in records without
     * bloating documents or failing the 500-char attendance field constraint.
     */
    fun toCompactAttendancePhotoUri(raw: String?): String {
        val cleaned = normalizePhotoSource(raw)
        if (cleaned.isEmpty()) return ""
        if (isBase64ImageSource(cleaned)) return ""
        if (cleaned.length > MAX_ATTENDANCE_PHOTO_URL_LENGTH) return ""
        return cleaned
    }

    fun isRemoteCloudUrl(raw: String): Boolean {
        val lower = raw.lowercase(Locale.ENGLISH)
        return lower.startsWith("https://") ||
            lower.startsWith("http://") ||
            lower.startsWith("gs://")
    }

    fun isBase64ImageSource(raw: String): Boolean {
        val lower = raw.lowercase(Locale.ENGLISH)
        if (lower.startsWith("data:image/") && lower.contains(";base64,")) return true
        // Raw Base64 image signatures (JPEG, PNG, WebP, GIF) without data: prefix
        return raw.length >= 64 && (
            raw.startsWith("/9j/") ||
                raw.startsWith("iVBORw0KGgo") ||
                raw.startsWith("UklGR") ||
                raw.startsWith("R0lGOD")
            )
    }

    fun normalizePhotoSource(raw: String?): String {
        return normalizeGeneralMediaSource(raw, isImageMedia = true)
    }

    /**
     * Normalizes media URLs across Firestore documents (Study, Mindfulness, Member photos):
     * - Trims quotes/whitespace
     * - Leaves inline data: URIs & raw Base64 images intact
     * - Converts Firebase Storage gs:// URIs to HTTPS download URLs
     * - Adds https:// prefix for bare known cloud/embed domains
     * - Converts Dropbox ?dl=0 share links into ?raw=1
     * - Rewrites Google Drive /view links to direct image stream ONLY when [isImageMedia] is true,
     *   preserving /view & /preview semantics for Drive videos, audio, and PDF documents.
     */
    fun normalizeGeneralMediaSource(raw: String?, isImageMedia: Boolean = false): String {
        val cleaned = cleanRawString(raw)
        if (cleaned.isEmpty()) return ""
        if (isBase64ImageSource(cleaned)) return cleaned

        var candidate = cleaned
        var lower = candidate.lowercase(Locale.ENGLISH)
        if (lower.startsWith("data:")) return candidate

        val bareHostPrefixes = listOf(
            "www.",
            "youtube.com/",
            "m.youtube.com/",
            "youtu.be/",
            "vimeo.com/",
            "player.vimeo.com/",
            "drive.google.com/",
            "docs.google.com/",
            "lh3.googleusercontent.com/",
            "firebasestorage.googleapis.com/",
            "storage.googleapis.com/",
            "img.youtube.com/",
            "soundcloud.com/",
            "open.spotify.com/",
            "spotify.com/",
            "dropbox.com/"
        )
        if (!lower.contains("://") && bareHostPrefixes.any { lower.startsWith(it) }) {
            candidate = "https://$candidate"
            lower = candidate.lowercase(Locale.ENGLISH)
        }

        // Convert gs://bucket/path into Firebase Storage HTTPS download URL
        if (lower.startsWith("gs://")) {
            val withoutScheme = candidate.substring(5)
            val slashIdx = withoutScheme.indexOf('/')
            if (slashIdx > 0 && slashIdx < withoutScheme.lastIndex) {
                val bucket = withoutScheme.substring(0, slashIdx)
                val objectPath = withoutScheme.substring(slashIdx + 1)
                val encodedPath = runCatching {
                    URLEncoder.encode(objectPath, "UTF-8").replace("+", "%20")
                }.getOrElse { objectPath }
                return "https://firebasestorage.googleapis.com/v0/b/$bucket/o/$encodedPath?alt=media"
            }
        }

        // Convert Google Drive viewer links into direct high-res thumbnail image URLs ONLY for images
        if (isImageMedia && (lower.contains("drive.google.com") || lower.contains("drive.usercontent.google.com"))) {
            val fileMatch = DRIVE_FILE_REGEX.find(candidate)
            val fileId = fileMatch?.groupValues?.getOrNull(1)
                ?: DRIVE_OPEN_ID_REGEX.find(candidate)?.groupValues?.getOrNull(1)
            if (!fileId.isNullOrBlank()) {
                return "https://drive.google.com/thumbnail?id=$fileId&sz=w1200"
            }
        }

        // Convert Dropbox share links into raw download URLs
        if (lower.contains("dropbox.com")) {
            if (lower.contains("dl=0")) {
                return candidate.replace("dl=0", "raw=1", ignoreCase = true)
            }
            if (!lower.contains("raw=1") && !lower.contains("dl=1")) {
                val sep = if (candidate.contains('?')) '&' else '?'
                return "$candidate${sep}raw=1"
            }
        }

        return candidate
    }

    /**
     * Decodes a data:image/...;base64,... URI or raw Base64 image string into bytes.
     * Returns null if the input is not a Base64 image string.
     */
    fun decodeBase64ImageBytes(raw: String): ByteArray? {
        val cleaned = cleanRawString(raw)
        if (!isBase64ImageSource(cleaned)) return null
        val payload = if (cleaned.startsWith("data:", ignoreCase = true)) {
            val commaIdx = cleaned.indexOf(',')
            if (commaIdx < 0 || commaIdx >= cleaned.lastIndex) return null
            cleaned.substring(commaIdx + 1)
        } else {
            cleaned
        }
        val compact = WHITESPACE_REGEX.replace(payload, "")
        return runCatching {
            Base64.decode(compact, Base64.DEFAULT).takeIf { it.isNotEmpty() }
        }.recoverCatching {
            Base64.decode(compact, Base64.URL_SAFE).takeIf { it.isNotEmpty() }
        }.onFailure { err ->
            Log.w(TAG, "Failed to decode Base64 profile photo (${compact.length} chars): ${err.message}")
        }.getOrNull()
    }

    /**
     * Detects local file:// or content:// URIs that belong to another app's sandbox
     * (e.g. Studio app's FileProvider or internal files dir) and cannot be read by this app.
     */
    fun isUnreadableForeignLocalUri(context: Context, normalized: String): Boolean {
        val lower = normalized.lowercase(Locale.ENGLISH)
        val ownPkg = context.packageName.lowercase(Locale.ENGLISH)
        if (lower.startsWith("file://")) {
            val path = Uri.parse(normalized).path.orEmpty().lowercase(Locale.ENGLISH)
            val isPrivateAppPath = path.startsWith("/data/user/") || path.startsWith("/data/data/")
            if (isPrivateAppPath && !path.contains("/$ownPkg/")) {
                return true
            }
        }
        if (lower.startsWith("content://")) {
            val authority = Uri.parse(normalized).authority.orEmpty().lowercase(Locale.ENGLISH)
            if (authority.startsWith("com.samyukthayoga.") && !authority.startsWith(ownPkg)) {
                return true
            }
        }
        return false
    }

    /**
     * Builds a Coil ImageRequest with:
     * - URL normalization (Drive/Dropbox/gs://)
     * - Version-aware cache keys so replaced photos at the same URL refresh immediately
     * - Compact cache keys & disabled disk caching for inline Base64 data URIs
     * - Fast rejection of unreadable foreign app sandbox URIs
     */
    fun buildPhotoImageRequest(
        context: Context,
        rawPhotoUri: String,
        versionKey: String = "",
        sizePx: Int = 320,
        crossfadeMs: Int = 150
    ): ImageRequest? {
        val normalized = normalizePhotoSource(rawPhotoUri)
        if (normalized.isEmpty()) return null

        if (isUnreadableForeignLocalUri(context, normalized)) {
            Log.w(TAG, "Ignoring unreadable local URI from another app sandbox (scheme=${Uri.parse(normalized).scheme})")
            return null
        }

        val builder = ImageRequest.Builder(context)
            .data(normalized)
            .size(sizePx)
            .crossfade(crossfadeMs)

        if (isBase64ImageSource(normalized)) {
            val key = "b64_${normalized.length}_${normalized.hashCode()}_$sizePx"
            builder
                .memoryCacheKey(key)
                .diskCachePolicy(CachePolicy.DISABLED)
        } else if (isRemoteCloudUrl(normalized)) {
            val versionSuffix = versionKey.trim().ifEmpty { "v0" }
            val key = "url_${normalized}_${versionSuffix}_$sizePx"
            builder
                .memoryCacheKey(key)
                .diskCacheKey(key)
                .addHeader(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                .addHeader("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
        }

        return builder.build()
    }

    /**
     * Extracts the best cover/thumbnail image source from a Study or Mindfulness Firestore document.
     * Supports all common Studio app field names, nested Maps, Base64 payloads, and Firestore Blobs,
     * prioritizing remote cloud URLs and inline Base64 data over device-local URIs.
     */
    fun extractMediaCoverSource(
        doc: DocumentSnapshot,
        includeGenericImageFields: Boolean = true
    ): String {
        val dedicatedKeys = listOf(
            "thumbnailUrl", "thumbnail_url", "thumbnail", "thumbnailUri", "thumbnail_uri",
            "thumbUrl", "thumb_url", "thumbUri", "thumb_uri", "thumb",
            "coverUrl", "cover_url", "coverUri", "cover_uri", "cover",
            "coverImage", "cover_image", "coverImageUrl", "cover_image_url", "coverImageUri", "cover_image_uri",
            "coverPhoto", "cover_photo", "coverPhotoUrl", "cover_photo_url", "coverPhotoUri", "cover_photo_uri",
            "posterUrl", "poster_url", "posterUri", "poster_uri", "posterImage", "poster_image", "poster",
            "bannerUrl", "banner_url", "previewImage", "preview_image", "previewImageUrl", "preview_image_url",
            "previewUrl", "preview_url", "preview", "artworkUrl", "artwork_url", "artwork",
            "thumbnailBase64", "thumbnail_base64", "coverBase64", "cover_base64",
            "coverImageBase64", "cover_image_base64", "coverPhotoBase64",
            "thumbnailDataUri", "coverDataUri"
        )
        val genericKeys = if (includeGenericImageFields) {
            listOf(
                "imageUrl", "image_url", "imageUri", "image_uri", "image",
                "photoUrl", "photo_url", "photoUri", "photo_uri", "photo",
                "imageBase64", "image_base64", "photoBase64"
            )
        } else {
            emptyList()
        }
        val nestedCoverKeys = listOf(
            "thumbnailUrl", "thumbnail_url", "coverUrl", "cover_url", "coverImage", "cover_image",
            "posterUrl", "imageUrl", "url", "downloadUrl", "downloadURL", "secureUrl", "secure_url",
            "uri", "src", "dataUri", "base64", "path"
        )
        val blobKeys = listOf(
            "thumbnailBlob", "coverBlob", "coverImageBlob", "thumbnailBytes", "coverBytes"
        )

        var firstCloudUrl: String? = null
        var firstInlineData: String? = null
        var firstFallback: String? = null

        fun consider(raw: String?) {
            val cleaned = cleanRawString(raw)
            if (cleaned.isEmpty()) return
            when {
                isRemoteCloudUrl(cleaned) -> {
                    if (firstCloudUrl == null) firstCloudUrl = normalizePhotoSource(cleaned)
                }
                isBase64ImageSource(cleaned) -> {
                    if (firstInlineData == null) firstInlineData = cleaned
                }
                else -> {
                    if (firstFallback == null) firstFallback = cleaned
                }
            }
        }

        fun inspectValue(value: Any?) {
            when (value) {
                is String -> consider(value)
                is Blob -> {
                    if (firstInlineData == null) {
                        val bytes = value.toBytes()
                        if (bytes.isNotEmpty()) {
                            firstInlineData = "data:image/jpeg;base64," +
                                Base64.encodeToString(bytes, Base64.NO_WRAP)
                        }
                    }
                }
                is Map<*, *> -> {
                    for (nk in nestedCoverKeys) {
                        val nestedVal = value[nk]
                        if (nestedVal is String && nestedVal.isNotBlank()) {
                            consider(nestedVal)
                        }
                    }
                }
            }
        }

        for (key in dedicatedKeys + genericKeys) {
            inspectValue(doc.get(key))
            if (firstCloudUrl != null) return firstCloudUrl!!
        }

        // Also inspect nested media/metadata maps for embedded thumbnailUrl/coverUrl properties
        for (containerKey in listOf("media", "file", "attachment", "resource", "asset", "metadata")) {
            val map = doc.get(containerKey) as? Map<*, *> ?: continue
            for (coverKey in listOf("thumbnailUrl", "thumbnail_url", "thumbnail", "coverUrl", "cover_url", "coverImage", "cover", "posterUrl", "coverBase64", "thumbnailBase64")) {
                inspectValue(map[coverKey])
                if (firstCloudUrl != null) return firstCloudUrl!!
            }
        }

        if (firstInlineData == null) {
            for (key in blobKeys) {
                val blob = doc.get(key) as? Blob ?: continue
                val bytes = blob.toBytes()
                if (bytes.isNotEmpty()) {
                    firstInlineData = "data:image/jpeg;base64," +
                        Base64.encodeToString(bytes, Base64.NO_WRAP)
                    break
                }
            }
        }

        return firstCloudUrl ?: firstInlineData ?: firstFallback.orEmpty()
    }

    private fun cleanRawString(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw.trim().trim('"', '\'')
    }
}

/**
 * Coil [Mapper] enabling transparent decoding of inline Base64 image strings
 * (`data:image/...;base64,...` and raw Base64 JPEG/PNG/WebP/GIF) on Coil's background threads.
 */
class Base64ImageMapper : Mapper<String, ByteArray> {
    override fun map(data: String, options: Options): ByteArray? {
        return MemberPhotoUtils.decodeBase64ImageBytes(data)
    }
}
