package com.example.ui.server

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JsResult
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.ServerAuthSuccess
import com.example.data.ServerConfigRepository
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OnerCrimson
import com.example.ui.theme.OnerCyanBright
import kotlinx.coroutines.launch

private val PortalHeaderTop = Color(0xFFE9F1FA)
private val PortalHeaderBottom = Color(0xFFF3F7FC)
private val PortalNavyAccent = Color(0xFF0C417A)
private val PortalLiveGreen = Color(0xFF10B981)

object WebViewHealthState {
    @Volatile
    var hasRendererCrashed: Boolean = false
}

fun isLikelyEmulator(
    fingerprint: String = Build.FINGERPRINT,
    model: String = Build.MODEL,
    manufacturer: String = Build.MANUFACTURER,
    brand: String = Build.BRAND,
    device: String = Build.DEVICE,
    hardware: String = Build.HARDWARE,
    product: String = Build.PRODUCT,
): Boolean {
    return fingerprint.startsWith("generic", ignoreCase = true) ||
        fingerprint.startsWith("unknown", ignoreCase = true) ||
        fingerprint.contains("emulator", ignoreCase = true) ||
        model.contains("google_sdk", ignoreCase = true) ||
        model.contains("Emulator", ignoreCase = true) ||
        model.contains("Android SDK built for", ignoreCase = true) ||
        manufacturer.contains("Genymotion", ignoreCase = true) ||
        (brand.startsWith("generic", ignoreCase = true) && device.startsWith("generic", ignoreCase = true)) ||
        hardware.contains("goldfish", ignoreCase = true) ||
        hardware.contains("ranchu", ignoreCase = true) ||
        product.contains("sdk", ignoreCase = true) ||
        product.contains("emulator", ignoreCase = true) ||
        product.contains("simulator", ignoreCase = true)
}

private data class JsDialogState(
    val message: String,
    val isConfirm: Boolean,
    val result: JsResult,
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ConnectedServerScreen(
    serverUrl: String,
    onChangeIp: () -> Unit,
    onNativeAuthenticated: (ServerAuthSuccess) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val serverConfigRepository = remember(context) {
        ServerConfigRepository(context.applicationContext)
    }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var currentUrl by remember(serverUrl) { mutableStateOf(serverUrl) }
    var pageError by remember(serverUrl) { mutableStateOf<String?>(null) }
    var jsDialog by remember { mutableStateOf<JsDialogState?>(null) }
    var webViewEpoch by remember { mutableIntStateOf(0) }
    var nativeReloadNonce by remember { mutableIntStateOf(0) }
    var activeWebView by remember { mutableStateOf<WebView?>(null) }
    var useNativeLoginFallback by remember(serverUrl) {
        mutableStateOf(WebViewHealthState.hasRendererCrashed || isLikelyEmulator())
    }
    var fallbackReason by remember(serverUrl) { mutableStateOf<String?>(null) }
    var hasPersistedServerOnLoad by remember(serverUrl) { mutableStateOf(false) }

    BackHandler(enabled = !useNativeLoginFallback && canGoBack && activeWebView != null) {
        activeWebView?.goBack()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .imePadding()
            .testTag("connected_server_screen"),
    ) {
        // Sleek top bar: centered IP pill with "✎ পরিবর্তন" + Native/Web toggle + Reload
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(PortalHeaderTop, PortalHeaderBottom),
                    ),
                )
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    onClick = onChangeIp,
                    color = Color.White,
                    shape = RoundedCornerShape(50),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .testTag("webview_change_ip_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (pageError == null) PortalLiveGreen else OnerCrimson),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = currentUrl,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMono,
                                color = Color(0xFF1E293B),
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(id = R.string.server_change_ip),
                            tint = PortalNavyAccent,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = stringResource(id = R.string.server_change_ip_bn),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = PortalNavyAccent,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            maxLines = 1,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    onClick = {
                        useNativeLoginFallback = !useNativeLoginFallback
                        fallbackReason = null
                    },
                    color = if (useNativeLoginFallback) PortalNavyAccent else Color.White,
                    shape = RoundedCornerShape(50),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("toggle_native_mode_button"),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (useNativeLoginFallback) "WebView" else "Native",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (useNativeLoginFallback) Color.White else PortalNavyAccent,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }

                IconButton(
                    onClick = {
                        pageError = null
                        if (useNativeLoginFallback) {
                            nativeReloadNonce++
                        } else {
                            val wv = activeWebView
                            if (wv != null) {
                                wv.loadUrl(currentUrl.ifBlank { serverUrl })
                            } else {
                                webViewEpoch++
                            }
                        }
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("webview_reload_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(id = R.string.server_reload_page),
                        tint = PortalNavyAccent,
                    )
                }
            }

            HorizontalDivider(color = Color(0xFFDCE6F2))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.White)
                .navigationBarsPadding(),
        ) {
            if (useNativeLoginFallback) {
                NativeServerLoginPanel(
                    serverUrl = serverUrl,
                    statusBanner = fallbackReason,
                    externalReloadNonce = nativeReloadNonce,
                    onAuthenticated = { auth ->
                        val homeUrl = "${auth.webBaseUrl}/Home?token=${Uri.encode(auth.accessToken)}"
                        currentUrl = homeUrl
                        coroutineScope.launch {
                            serverConfigRepository.saveServerUrl(serverUrl)
                            serverConfigRepository.saveLoginSession(
                                company = auth.companyName,
                                location = auth.locationName,
                                username = auth.username,
                            )
                        }
                        onNativeAuthenticated(auth)
                    },
                    onRetryWebView = {
                        fallbackReason = null
                        useNativeLoginFallback = false
                        webViewEpoch++
                    },
                )
            } else {
                key(webViewEpoch, serverUrl) {
                    DisposableEffect(webViewEpoch, serverUrl) {
                        onDispose {
                            jsDialog?.result?.cancel()
                            jsDialog = null
                            activeWebView?.let { wv ->
                                (wv.parent as? ViewGroup)?.removeView(wv)
                                wv.stopLoading()
                                wv.destroy()
                            }
                            activeWebView = null
                        }
                    }

                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                val createdWebView = this
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )

                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    allowContentAccess = true
                                    allowFileAccess = false
                                    loadsImagesAutomatically = true
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    javaScriptCanOpenWindowsAutomatically = true
                                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    userAgentString = userAgentString.replace("; wv)", ")")
                                }

                                CookieManager.getInstance().apply {
                                    setAcceptCookie(true)
                                    setAcceptThirdPartyCookies(createdWebView, true)
                                }

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        loadProgress = newProgress
                                        isLoading = newProgress < 100
                                    }

                                    override fun onJsAlert(
                                        view: WebView?,
                                        url: String?,
                                        message: String?,
                                        result: JsResult?,
                                    ): Boolean {
                                        if (result == null) return false
                                        jsDialog = JsDialogState(
                                            message = message.orEmpty(),
                                            isConfirm = false,
                                            result = result,
                                        )
                                        return true
                                    }

                                    override fun onJsConfirm(
                                        view: WebView?,
                                        url: String?,
                                        message: String?,
                                        result: JsResult?,
                                    ): Boolean {
                                        if (result == null) return false
                                        jsDialog = JsDialogState(
                                            message = message.orEmpty(),
                                            isConfirm = true,
                                            result = result,
                                        )
                                        return true
                                    }
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(
                                        view: WebView?,
                                        url: String?,
                                        favicon: Bitmap?,
                                    ) {
                                        isLoading = true
                                        pageError = null
                                        if (!url.isNullOrBlank()) {
                                            currentUrl = url
                                        }
                                        canGoBack = view?.canGoBack() == true
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoading = false
                                        if (!url.isNullOrBlank()) {
                                            currentUrl = url
                                        }
                                        canGoBack = view?.canGoBack() == true
                                        CookieManager.getInstance().flush()
                                        if (!hasPersistedServerOnLoad &&
                                            pageError == null &&
                                            url != null &&
                                            (url.startsWith("http://", ignoreCase = true) ||
                                                url.startsWith("https://", ignoreCase = true))
                                        ) {
                                            hasPersistedServerOnLoad = true
                                            coroutineScope.launch {
                                                serverConfigRepository.saveServerUrl(serverUrl)
                                            }
                                        }
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean {
                                        val uri = request?.url ?: return false
                                        val scheme = uri.scheme?.lowercase()
                                        return if (scheme == "http" || scheme == "https") {
                                            false
                                        } else {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                            }
                                            true
                                        }
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?,
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            isLoading = false
                                            val desc = error?.description?.toString().orEmpty()
                                            val code = error?.errorCode
                                            pageError = if (desc.isNotBlank()) {
                                                "$desc (Code: $code)"
                                            } else {
                                                "সার্ভারের লগইন পেজ লোড করা যায়নি।"
                                            }
                                        }
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?,
                                    ): Boolean {
                                        WebViewHealthState.hasRendererCrashed = true
                                        view?.let { crashedView ->
                                            (crashedView.parent as? ViewGroup)?.removeView(crashedView)
                                            crashedView.destroy()
                                        }
                                        activeWebView = null
                                        isLoading = false
                                        fallbackReason = "WebView রেন্ডারার বন্ধ হওয়ায় সরাসরি সার্ভার API মোডে চালু করা হয়েছে।"
                                        useNativeLoginFallback = true
                                        return true
                                    }
                                }

                                activeWebView = this
                                loadUrl(serverUrl)
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                if (isLoading && loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { loadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.TopCenter),
                        color = OnerCyanBright,
                        trackColor = Color.Transparent,
                    )
                }

                if (pageError != null) {
                    Surface(
                        color = Color.White,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = OnerCrimson,
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "সার্ভারের সাথে সংযুক্ত হওয়া যায়নি",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFF0F172A),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = pageError.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF475569),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = {
                                    pageError = null
                                    useNativeLoginFallback = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PortalNavyAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().widthIn(max = 280.dp),
                            ) {
                                Text("সার্ভার API দিয়ে লগইন করুন")
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(serverUrl)),
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Browser")
                                }
                                OutlinedButton(
                                    onClick = {
                                        pageError = null
                                        activeWebView?.loadUrl(serverUrl) ?: run { webViewEpoch++ }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(stringResource(id = R.string.server_reload_page))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    jsDialog?.let { dialog ->
        AlertDialog(
            onDismissRequest = {
                dialog.result.cancel()
                jsDialog = null
            },
            title = { Text(stringResource(id = R.string.brand_suite_name)) },
            text = { Text(dialog.message) },
            confirmButton = {
                TextButton(
                    onClick = {
                        dialog.result.confirm()
                        jsDialog = null
                    },
                ) {
                    Text("OK")
                }
            },
            dismissButton = if (dialog.isConfirm) {
                {
                    TextButton(
                        onClick = {
                            dialog.result.cancel()
                            jsDialog = null
                        },
                    ) {
                        Text("Cancel")
                    }
                }
            } else {
                null
            },
        )
    }
}
