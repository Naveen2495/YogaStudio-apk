package com.samyukthayoga.studio.ui.components

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.samyukthayoga.studio.R
import com.samyukthayoga.studio.data.util.MemberPhotoUtils
import java.io.File
import java.security.MessageDigest
import java.util.Locale

sealed interface PlayableUriResolution {
    data class Ready(val uri: Uri) : PlayableUriResolution
    data class Unavailable(val reason: String) : PlayableUriResolution
}

object InAppExoPlayerFactory {

    private const val CHROME_MOBILE_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    @OptIn(UnstableApi::class)
    fun build(context: Context): ExoPlayer {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(25_000)
            .setUserAgent(CHROME_MOBILE_USER_AGENT)
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        return ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
    }

    fun inflateTexturePlayerView(context: Context): PlayerView {
        return LayoutInflater.from(context)
            .inflate(R.layout.inapp_texture_player_view, null, false) as PlayerView
    }

    fun resolvePlayableUri(
        context: Context,
        rawUrl: String,
        defaultExtension: String
    ): PlayableUriResolution {
        val clean = rawUrl.trim()
        if (clean.isBlank()) {
            return PlayableUriResolution.Unavailable("Media link is empty.")
        }

        if (MemberPhotoUtils.isUnreadableForeignLocalUri(context, clean)) {
            return PlayableUriResolution.Unavailable(
                "This file points to private device storage from the Studio device. Re-upload it via cloud storage or a shareable link in Studio so Members can play it."
            )
        }

        val lower = clean.lowercase(Locale.ENGLISH)
        if (lower.startsWith("data:") && lower.contains(";base64,")) {
            val cachedUri = decodeBase64DataUriToCache(context, clean, defaultExtension)
            return if (cachedUri != null) {
                PlayableUriResolution.Ready(cachedUri)
            } else {
                PlayableUriResolution.Unavailable("Unable to decode embedded media data.")
            }
        }

        val normalized = MemberPhotoUtils.normalizeGeneralMediaSource(clean, isImageMedia = false)
        if (normalized.isBlank()) {
            return PlayableUriResolution.Unavailable("Media link is empty.")
        }

        if (lower.startsWith("file://")) {
            val path = Uri.parse(normalized).path.orEmpty()
            if (path.isBlank() || !File(path).exists()) {
                return PlayableUriResolution.Unavailable(
                    "Local file is no longer available on this device. Please re-upload from Studio."
                )
            }
        }

        return PlayableUriResolution.Ready(Uri.parse(normalized))
    }

    private fun decodeBase64DataUriToCache(
        context: Context,
        dataUri: String,
        fallbackExt: String
    ): Uri? {
        return runCatching {
            val commaIdx = dataUri.indexOf(',')
            if (commaIdx <= 0 || commaIdx >= dataUri.lastIndex) return null
            val header = dataUri.substring(5, commaIdx).lowercase(Locale.ENGLISH)
            val ext = when {
                header.contains("audio/mpeg") || header.contains("audio/mp3") -> "mp3"
                header.contains("audio/mp4") || header.contains("audio/m4a") || header.contains("audio/aac") -> "m4a"
                header.contains("audio/wav") || header.contains("audio/x-wav") -> "wav"
                header.contains("audio/ogg") -> "ogg"
                header.contains("video/mp4") -> "mp4"
                header.contains("video/webm") -> "webm"
                header.contains("video/quicktime") -> "mov"
                else -> fallbackExt
            }
            val payload = dataUri.substring(commaIdx + 1).replace("\\s+".toRegex(), "")
            val bytes = Base64.decode(payload, Base64.DEFAULT)
            if (bytes.isEmpty()) return null

            val hash = MessageDigest.getInstance("SHA-256")
                .digest(dataUri.take(2048).toByteArray() + bytes.size.toString().toByteArray())
                .joinToString("") { "%02x".format(it) }
                .take(24)
            val dir = File(context.cacheDir, "inapp_media_cache").apply { mkdirs() }
            val outFile = File(dir, "$hash.$ext")
            if (!outFile.exists() || outFile.length() != bytes.size.toLong()) {
                outFile.writeBytes(bytes)
            }
            Uri.fromFile(outFile)
        }.getOrNull()
    }
}
