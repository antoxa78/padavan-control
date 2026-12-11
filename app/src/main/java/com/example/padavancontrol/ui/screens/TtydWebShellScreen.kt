package com.example.padavancontrol.ui.screens

import com.example.padavancontrol.data.t

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.padavancontrol.data.PadavanRepository
import com.example.padavancontrol.network.RetrofitClient
import com.example.padavancontrol.network.isSameOriginAs
import com.example.padavancontrol.theme.ArcherTeal
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

// ttyd renders its terminal with JavaScript. Navigation is restricted to the
// router terminal's origin and file/content access is disabled below, so the
// script surface is limited to the local, authenticated ttyd page.
@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TtydWebShellScreen(
    onNavigateBack: () -> Unit,
    repository: PadavanRepository,
    modifier: Modifier = Modifier
) {
    val routerAddress = repository.getRouterIp()
    val ttydUrl = RetrofitClient.formatIp(routerAddress).toHttpUrlOrNull()
        ?.newBuilder()?.scheme("http")?.port(7681)?.build()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("ttyd Web Shell")) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = t("Back"),
                            tint = ArcherTeal
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors()
            )
        },
        modifier = modifier
    ) { innerPadding ->
        AndroidView(
            factory = { context ->
                WebView(context).apply {
                    // ttyd needs JavaScript for its terminal. Limit navigation
                    // to the router terminal and disable local file providers.
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                            request.url.toString().toHttpUrlOrNull()?.isSameOriginAs(ttydUrl) != true
                    }
                    ttydUrl?.let { loadUrl(it.toString()) }
                }
            },
            onRelease = { webView ->
                webView.stopLoading()
                webView.clearHistory()
                webView.removeAllViews()
                webView.destroy()
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }
}
