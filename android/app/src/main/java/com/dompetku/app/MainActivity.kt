package com.dompetku.app

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    companion object {
        var activeWebView: WebView? = null
    }

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)
        setContentView(webView)
        activeWebView = webView

        val ws: WebSettings = webView.settings
        ws.javaScriptEnabled = true
        ws.domStorageEnabled = true
        ws.databaseEnabled = true
        ws.allowFileAccess = true
        ws.allowContentAccess = true
        ws.mediaPlaybackRequiresUserGesture = false

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                flushPendingToWeb()
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest?) {
                request?.grant(request.resources)
            }
        }

        webView.addJavascriptInterface(AndroidBridge(this), "DompetKuAndroid")
        webView.loadUrl("file:///android_asset/www/index.html")
    }

    override fun onResume() {
        super.onResume()
        activeWebView = webView
        flushPendingToWeb()
    }

    override fun onDestroy() {
        if (activeWebView === webView) activeWebView = null
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    private fun flushPendingToWeb() {
        val prefs = getSharedPreferences("dk_notif_prefs", Context.MODE_PRIVATE)
        val pending = prefs.getString("pending_tx", "[]") ?: "[]"
        if (pending != "[]" && pending.isNotEmpty()) {
            webView.post {
                webView.evaluateJavascript("window.onDompetKuNotifBatch && window.onDompetKuNotifBatch($pending);", null)
            }
        }
    }

    inner class AndroidBridge(private val ctx: Context) {
        @JavascriptInterface
        fun hasNotifPermission(): Boolean {
            val flat = Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners") ?: ""
            val cn = ComponentName(ctx, DompetKuNotifService::class.java).flattenToString()
            return flat.contains(cn)
        }

        @JavascriptInterface
        fun openNotifSettings() {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
        }

        @JavascriptInterface
        fun getPendingNotifTx(): String {
            val prefs = ctx.getSharedPreferences("dk_notif_prefs", Context.MODE_PRIVATE)
            return prefs.getString("pending_tx", "[]") ?: "[]"
        }

        @JavascriptInterface
        fun clearPendingNotifTx() {
            val prefs = ctx.getSharedPreferences("dk_notif_prefs", Context.MODE_PRIVATE)
            prefs.edit().putString("pending_tx", "[]").apply()
        }

        @JavascriptInterface
        fun syncNotifApps(appsJson: String) {
            val prefs = ctx.getSharedPreferences("dk_notif_prefs", Context.MODE_PRIVATE)
            prefs.edit().putString("allowed_apps", appsJson).apply()
        }

        @JavascriptInterface
        fun syncSession(apiUrl: String, uid: String, token: String, workspace: String, extra: String) {
            val prefs = ctx.getSharedPreferences("dk_notif_prefs", Context.MODE_PRIVATE)
            prefs.edit()
                .putString("uid", uid)
                .putString("workspace", workspace)
                .apply()
        }
    }
}
