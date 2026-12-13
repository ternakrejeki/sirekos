package com.ternakrejeki.sirekos.ui

import android.annotation.SuppressLint
import android.os.Message
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.ternakrejeki.sirekos.data.SiRekosApi
import com.ternakrejeki.sirekos.data.UserInfo
import kotlinx.coroutines.delay

private const val CHROME_MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GoogleAuthScreen(
    api: SiRekosApi,
    onAuthenticated: (trsid: String, user: UserInfo) -> Unit,
    onClose: () -> Unit
) {
    var loadingPage by remember { mutableStateOf(true) }
    var popupWebView by remember { mutableStateOf<WebView?>(null) }
    var done by remember { mutableStateOf(false) }

    // Cek cookie trsid dari CookieManager secara berkala tanpa mengubah website
    LaunchedEffect(Unit) {
        val cm = CookieManager.getInstance()
        while (!done) {
            delay(1200L)
            cm.flush()
            val rawCookie = cm.getCookie(SiRekosApi.SITE).orEmpty()
            val sid = rawCookie
                .split(";")
                .map { it.trim() }
                .firstOrNull { it.startsWith("trsid=") }
                ?.removePrefix("trsid=")
                .orEmpty()
            if (sid.isNotBlank() && !sid.equals("deleted", ignoreCase = true)) {
                val verified = api.verifySession(sid)
                if (verified != null) {
                    done = true
                    onAuthenticated(sid, verified)
                    break
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Daftar Pakai Google",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (popupWebView != null) {
                            popupWebView?.destroy()
                            popupWebView = null
                        } else {
                            onClose()
                        }
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val cm = CookieManager.getInstance()
                    cm.setAcceptCookie(true)
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        cm.setAcceptThirdPartyCookies(this, true)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.setSupportMultipleWindows(true)
                        settings.userAgentString = CHROME_MOBILE_UA

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean = false

                            override fun onPageFinished(view: WebView?, url: String?) {
                                loadingPage = false
                                cm.flush()
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: Message?
                            ): Boolean {
                                val child = WebView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    cm.setAcceptThirdPartyCookies(this, true)
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.javaScriptCanOpenWindowsAutomatically = true
                                    settings.userAgentString = CHROME_MOBILE_UA
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            v: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean = false
                                    }
                                    webChromeClient = object : WebChromeClient() {
                                        override fun onCloseWindow(window: WebView?) {
                                            popupWebView = null
                                            window?.destroy()
                                        }
                                    }
                                }
                                popupWebView = child
                                val transport = resultMsg?.obj as? WebView.WebViewTransport
                                transport?.webView = child
                                resultMsg?.sendToTarget()
                                return true
                            }
                        }

                        loadUrl("${SiRekosApi.SITE}/dashboard")
                    }
                }
            )

            val activePopup = popupWebView
            if (activePopup != null) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { activePopup }
                )
            }

            if (loadingPage) {
                LinearProgressIndicator(
                    color = BrandBlue,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
