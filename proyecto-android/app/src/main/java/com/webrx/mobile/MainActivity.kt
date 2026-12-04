package com.webrx.mobile

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient

/**
 * Envoltorio nativo de la PWA: carga assets/index.html en un WebView.
 * La página se sirve desde file:///android_asset/, así que no hay bloqueo de contenido mixto
 * y puede abrir WebSockets ws:// (http) o wss:// (https) sin problemas.
 */
class MainActivity : Activity() {
    private lateinit var web: WebView
    private var cierre: BroadcastReceiver? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#0b0f14")
        window.navigationBarColor = Color.parseColor("#0b0f14")

        web = WebView(this)
        web.setBackgroundColor(Color.parseColor("#0b0f14"))
        web.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        setContentView(web)

        val s = web.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true                       // localStorage: servidores, favoritos, ajustes
        s.mediaPlaybackRequiresUserGesture = false       // el audio arranca al conectar
        s.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        s.allowFileAccess = true
        s.setSupportZoom(false)
        s.displayZoomControls = false
        s.textZoom = 100

        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) WebView.setWebContentsDebuggingEnabled(true)

        web.webViewClient = object : WebViewClient() {
            override fun onRenderProcessGone(view: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
                Log.e(TAG, "WebView render process gone; recreando")
                recreate(); return true
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                Log.d(TAG, "JS ${m.messageLevel()}: ${m.message()} (${m.sourceId()}:${m.lineNumber()})")
                return true
            }
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)

        // «Cerrar» en la notificación
        val rx = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) { finishAndRemoveTask() }
        }
        cierre = rx
        val f = IntentFilter(AudioService.ACTION_CLOSE)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(rx, f, Context.RECEIVER_NOT_EXPORTED) else registerReceiver(rx, f)

        if (savedInstanceState == null) web.loadUrl("file:///android_asset/index.html") else web.restoreState(savedInstanceState)
        arrancarServicio()
    }

    private fun arrancarServicio() {
        try { startForegroundService(Intent(this, AudioService::class.java)) }
        catch (e: Exception) { Log.w(TAG, "No se pudo iniciar el servicio en primer plano: $e") }
    }

    override fun onSaveInstanceState(outState: Bundle) { super.onSaveInstanceState(outState); web.saveState(outState) }

    // No se llama a web.onPause(): así el WebView (y su audio y WebSocket) sigue vivo con la pantalla apagada.
    override fun onResume() { super.onResume(); web.onResume() }

    // Atrás = enviar a segundo plano (la radio sigue sonando); se cierra del todo con «Cerrar» en la notificación.
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { moveTaskToBack(true) }

    override fun onDestroy() {
        try { cierre?.let { unregisterReceiver(it) } } catch (_: Exception) {}
        if (isFinishing) stopService(Intent(this, AudioService::class.java))
        web.destroy()
        super.onDestroy()
    }

    companion object { private const val TAG = "WebRX" }
}
