package com.samyukthayoga.studio.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.samyukthayoga.studio.data.util.MemberPhotoUtils
import com.samyukthayoga.studio.ui.theme.PortalForest
import com.samyukthayoga.studio.ui.theme.PortalForestDeep
import com.samyukthayoga.studio.ui.theme.PortalGold
import com.samyukthayoga.studio.ui.theme.PortalGoldLight
import java.net.URI
import java.util.Locale

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LockedInAppWebView(
    rawUrl: String,
    modifier: Modifier = Modifier,
    darkChrome: Boolean = true,
    autoPlayVideo: Boolean = false,
    onRequestExpandFullscreen: (() -> Unit)? = null,
    onScreenTouch: (() -> Unit)? = null,
    testTagPrefix: String = "locked_webview"
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val resolvedUrl = remember(rawUrl, autoPlayVideo) {
        val normalized = MemberPhotoUtils.normalizeGeneralMediaSource(rawUrl, isImageMedia = false)
        val embed = InAppMediaUrlUtils.toEmbedUrl(normalized)
        if (autoPlayVideo &&
            (InAppMediaUrlUtils.isYouTubeUrl(embed) || InAppMediaUrlUtils.isVimeoUrl(embed)) &&
            !embed.contains("autoplay=", ignoreCase = true)
        ) {
            val sep = if (embed.contains('?')) '&' else '?'
            "${embed}${sep}autoplay=1"
        } else {
            embed
        }
    }

    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    var customView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    fun dismissCustomView() {
        customView?.let { view ->
            (view.parent as? ViewGroup)?.removeView(view)
        }
        customViewCallback?.onCustomViewHidden()
        customView = null
        customViewCallback = null
    }

    BackHandler(enabled = customView != null) {
        dismissCustomView()
    }

    val webView = remember(context, resolvedUrl) {
        WebView(context).apply {
            setBackgroundColor(if (darkChrome) AndroidColor.BLACK else AndroidColor.WHITE)
            isFocusable = true
            isFocusableInTouchMode = true

            val targetWebView = this
            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(targetWebView, true)
            }

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                loadWithOverviewMode = true
                useWideViewPort = true
                builtInZoomControls = false
                displayZoomControls = false
                allowFileAccess = false
                allowContentAccess = false
                setSupportMultipleWindows(false)
                javaScriptCanOpenWindowsAutomatically = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                val defaultUa = userAgentString.orEmpty()
                if (defaultUa.contains("; wv)")) {
                    userAgentString = defaultUa.replace("; wv)", ")")
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val target = request?.url?.toString().orEmpty()
                    if (target.isBlank()) return true
                    val lowerTarget = target.lowercase(Locale.ENGLISH)
                    val isHttp = lowerTarget.startsWith("https://") || lowerTarget.startsWith("http://")
                    // Allow internal iframe/subframe HTTP(S) resources (CDNs, widgets, Drive viewer iframes)
                    if (request?.isForMainFrame == false && isHttp) {
                        return false
                    }
                    // Strictly block external app schemes (intent://, youtube://, spotify://, market://, mailto:, tel:, etc.)
                    if (!InAppMediaUrlUtils.isSafeWebNavigation(target, resolvedUrl)) {
                        return true
                    }
                    // Allow safe HTTP/HTTPS navigation only inside this locked WebView
                    return false
                }

                @Deprecated("Deprecated in Java")
                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                    val target = url.orEmpty()
                    if (target.isBlank()) return true
                    return !InAppMediaUrlUtils.isSafeWebNavigation(target, resolvedUrl)
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    isLoading = true
                    loadError = null
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    isLoading = false
                    progress = 100
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        isLoading = false
                        loadError = error?.description?.toString()?.takeIf { it.isNotBlank() }
                            ?: "Unable to load embedded media inside the app."
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progress = newProgress
                    if (newProgress >= 100) {
                        isLoading = false
                    }
                }

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view == null) {
                        callback?.onCustomViewHidden()
                        return
                    }
                    if (customView != null) {
                        callback?.onCustomViewHidden()
                        return
                    }
                    customView = view
                    customViewCallback = callback
                }

                override fun onHideCustomView() {
                    dismissCustomView()
                }
            }
        }
    }

    DisposableEffect(webView, resolvedUrl, reloadNonce) {
        if (resolvedUrl.isNotBlank() &&
            (resolvedUrl.startsWith("https://") || resolvedUrl.startsWith("http://"))
        ) {
            isLoading = true
            loadError = null
            val headers = buildMap {
                if (InAppMediaUrlUtils.isYouTubeUrl(resolvedUrl)) {
                    put("Referer", "https://www.youtube.com/")
                } else {
                    val uri = runCatching { URI(resolvedUrl) }.getOrNull()
                    val scheme = uri?.scheme
                    val host = uri?.host
                    if (!scheme.isNullOrBlank() && !host.isNullOrBlank()) {
                        put("Referer", "$scheme://$host/")
                    }
                }
            }
            webView.loadUrl(resolvedUrl, headers)
        } else {
            isLoading = false
            loadError = "Unsupported or empty media URL."
        }
        onDispose { }
    }

    DisposableEffect(webView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> webView.onPause()
                Lifecycle.Event.ON_RESUME -> webView.onResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            dismissCustomView()
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.removeAllViews()
            webView.destroy()
        }
    }

    Box(
        modifier = modifier
            .background(if (darkChrome) Color.Black else Color.White)
            .testTag(testTagPrefix)
    ) {
        if (loadError == null) {
            AndroidView(
                factory = { viewContext ->
                    TapObservingFrameLayout(viewContext) {
                        onScreenTouch?.invoke()
                    }.apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        (webView.parent as? ViewGroup)?.removeView(webView)
                        addView(
                            webView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                },
                update = { container ->
                    (container as? TapObservingFrameLayout)?.onTouchDetected = {
                        onScreenTouch?.invoke()
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(PortalForestDeep)
                    .padding(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WifiOff,
                    contentDescription = null,
                    tint = PortalGoldLight,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = loadError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { reloadNonce++ },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PortalGold,
                        contentColor = PortalForestDeep
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("${testTagPrefix}_retry_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reload In-App", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (isLoading && loadError == null) {
            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0.08f, 1f) },
                color = PortalGold,
                trackColor = Color.Black.copy(alpha = 0.25f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(3.dp)
            )
        }

        // Subtle locked badge & optional fullscreen toggle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        ) {
            if (onRequestExpandFullscreen != null) {
                Surface(
                    onClick = onRequestExpandFullscreen,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${testTagPrefix}_fullscreen_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = "Open fullscreen player",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }

    val activeCustomView = customView
    if (activeCustomView != null) {
        Dialog(
            onDismissRequest = { dismissCustomView() },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            BackHandler { dismissCustomView() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .safeDrawingPadding()
            ) {
                AndroidView(
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            (activeCustomView.parent as? ViewGroup)?.removeView(activeCustomView)
                            addView(
                                activeCustomView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    onClick = { dismissCustomView() },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .size(48.dp)
                        .testTag("${testTagPrefix}_exit_custom_fullscreen_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.FullscreenExit,
                            contentDescription = "Exit fullscreen video",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InAppLockedSecurityBadge(
    source: ResolvedMediaSource,
    modifier: Modifier = Modifier
) {
    val label = when (source) {
        ResolvedMediaSource.EMBED_YOUTUBE -> "YouTube · In-App Player"
        ResolvedMediaSource.EMBED_VIMEO -> "Vimeo · In-App Player"
        ResolvedMediaSource.EMBED_SOUNDCLOUD -> "SoundCloud · In-App Player"
        ResolvedMediaSource.EMBED_SPOTIFY -> "Spotify · In-App Player"
        ResolvedMediaSource.EMBED_GOOGLE_DRIVE -> "Google Drive · In-App Viewer"
        ResolvedMediaSource.PDF_DOCUMENT -> "Native PDF Reader"
        ResolvedMediaSource.WEB_ARTICLE -> "In-App Reader"
        else -> "In-App Media"
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = PortalForest.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, PortalGold.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = PortalGoldLight,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private class TapObservingFrameLayout(
    context: Context,
    var onTouchDetected: (() -> Unit)? = null
) : FrameLayout(context) {
    override fun onInterceptTouchEvent(ev: MotionEvent?): Boolean {
        if (ev?.actionMasked == MotionEvent.ACTION_DOWN) {
            onTouchDetected?.invoke()
        }
        return false
    }
}
