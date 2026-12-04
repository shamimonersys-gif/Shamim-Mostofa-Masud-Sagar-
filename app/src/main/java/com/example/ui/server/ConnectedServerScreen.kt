package com.example.ui.server

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.JsResult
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
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OnerCrimson
import com.example.ui.theme.OnerCyanBright

private val PortalHeaderTop = Color(0xFFE9F1FA)
private val PortalHeaderBottom = Color(0xFFF3F7FC)
private val PortalNavyAccent = Color(0xFF0C417A)
private val PortalLiveGreen = Color(0xFF10B981)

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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var currentUrl by remember { mutableStateOf(serverUrl) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var jsDialog by remember { mutableStateOf<JsDialogState?>(null) }

    val webView = remember {
        WebView(context).apply {
            val createdWebView = this
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                useWideViewPort = true
                loadWithOverviewMode = true
                builtInZoomControls = true
                displayZoomControls = false
                javaScriptCanOpenWindowsAutomatically = true
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }
            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(createdWebView, true)
            }
        }
    }

    BackHandler(enabled = canGoBack) {
        webView.goBack()
    }

    DisposableEffect(webView) {
        onDispose {
            jsDialog?.result?.cancel()
            webView.stopLoading()
            webView.destroy()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(PortalHeaderTop, PortalHeaderBottom),
                ),
            )
            .statusBarsPadding()
            .imePadding()
            .testTag("connected_server_screen"),
    ) {
        // Sleek top bar matching the user's design: centered IP pill with "✎ পরিবর্তন" + reload
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(modifier = Modifier.width(40.dp))

            Surface(
                onClick = onChangeIp,
                color = Color.White,
                shape = RoundedCornerShape(50),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .heightIn(min = 38.dp)
                    .testTag("webview_change_ip_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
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
                        modifier = Modifier.widthIn(max = 190.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(id = R.string.server_change_ip),
                        tint = PortalNavyAccent,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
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

            IconButton(
                onClick = {
                    pageError = null
                    webView.reload()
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

        // Rounded White Sheet hosting the live Server WebView
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            color = Color.White,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            shadowElevation = 4.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                AndroidView(
                    factory = {
                        webView.apply {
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
                                        pageError = error?.description?.toString()
                                            ?: "সার্ভারের লগইন পেজ লোড করা যায়নি।"
                                    }
                                }
                            }
                            loadUrl(serverUrl)
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                )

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
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = pageError.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF475569),
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedButton(
                                    onClick = onChangeIp,
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(stringResource(id = R.string.server_change_ip))
                                }
                                Button(
                                    onClick = {
                                        pageError = null
                                        webView.loadUrl(serverUrl)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PortalNavyAccent,
                                    ),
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
