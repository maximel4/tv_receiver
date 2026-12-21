package fr.a850.tnt

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowInsets
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast

/** Interface (modes Installateur et TV) : la même page que sur PC, servie par le serveur interne. */
class MainActivity : Activity() {
    private lateinit var web: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as TntApp
        app.ensureStarted()
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true            // localStorage (mode, sélection des canaux)
            settings.mediaPlaybackRequiresUserGesture = false   // bip de pointage
            setBackgroundColor(0xFF0F1115.toInt())
            webViewClient = object : WebViewClient() {
                // Playlist .m3u : ouverte par une autre appli (VLC pour Android, s'il est installé)
                override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
                    if (!req.url.path.orEmpty().endsWith(".m3u")) return false
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(req.url, "audio/x-mpegurl"))
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(this@MainActivity, "Aucune appli pour ouvrir la playlist (installer VLC)",
                            Toast.LENGTH_LONG).show()
                    }
                    return true
                }
            }
            webChromeClient = WebChromeClient()          // alert() de la page
        }
        // Android 15+ dessine sous les barres système : on décale le contenu
        web.setOnApplyWindowInsetsListener { v, insets ->
            if (Build.VERSION.SDK_INT >= 30) {
                val i = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(i.left, i.top, i.right, i.bottom)
            } else {
                @Suppress("DEPRECATION")
                v.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            }
            insets
        }
        setContentView(web)
        if (savedInstanceState == null) web.loadUrl("http://127.0.0.1:${app.web.port}/")
        else web.restoreState(savedInstanceState)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    override fun onDestroy() {
        web.destroy()
        super.onDestroy()
    }
}
