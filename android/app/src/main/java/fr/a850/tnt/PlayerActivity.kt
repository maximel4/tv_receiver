package fr.a850.tnt

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.GestureDetector
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.BaseAdapter
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.TextView
import org.json.JSONObject
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * Lecteur intégré (libVLC) du flux local http://127.0.0.1:8850/stream/<sid>.ts.
 *  - toucher (ou glisser depuis le bord gauche, touche ←) : volet des chaînes avec le
 *    programme en cours ; toucher une chaîne pour y aller ;
 *  - glisser vers le haut / bas (↑ ↓, CH+ / CH−) : chaîne suivante / précédente ;
 *  - en haut à droite : état de la lecture (réglage, chargement, lecture, erreur).
 */
class PlayerActivity : Activity() {
    companion object {
        const val EXTRA_SID = "sid"
        private const val BG = 0xE6101318.toInt()
        private const val PANEL = 0xF2171A21.toInt()
        private const val ACCENT = 0xFF4F9CF7.toInt()
        private const val MUTED = 0xFF8B93A3.toInt()
        private const val GOOD = 0xFF3FB950.toInt()
        private const val WARN = 0xFFE3B341.toInt()
        private const val BAD = 0xFFF85149.toInt()
    }

    private lateinit var app: TntApp
    private lateinit var vlc: LibVLC
    private lateinit var player: MediaPlayer
    private val ui = Handler(Looper.getMainLooper())
    /** Toutes les commandes libVLC bloquantes, dans l'ordre, hors du fil de l'interface. */
    private val vlcThread = Executors.newSingleThreadExecutor()
    private var sid = -1

    // vues
    private lateinit var status: TextView
    private lateinit var osd: LinearLayout
    private lateinit var osdTitle: TextView
    private lateinit var osdNow: TextView
    private lateinit var osdBar: ProgressBar
    private lateinit var osdNext: TextView
    private lateinit var panel: LinearLayout
    private lateinit var list: ListView
    private val adapter = ChannelAdapter()
    private var panelOpen = false

    // état libVLC (fil de l'interface)
    @Volatile private var vlcState = "ouverture"
    @Volatile private var buffering = 0f
    @Volatile private var hasVideo = false
    private var lastStatus = ""
    private var statusShownAt = 0L

    private val hhmm = SimpleDateFormat("HH:mm", Locale.FRANCE)

    private fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()
    private fun tv(sizeSp: Float, color: Int = Color.WHITE, bold: Boolean = false) = TextView(this).apply {
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }
    private fun round(color: Int, r: Int = 12) = GradientDrawable().apply { setColor(color); cornerRadius = dp(r).toFloat() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        app = application as TntApp
        app.ensureStarted()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        val video = VLCVideoLayout(this)
        root.addView(video, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)

        // ---- état de la lecture (haut droite)
        status = tv(14f).apply {
            background = round(BG, 16)
            setPadding(dp(14), dp(7), dp(14), dp(7))
        }
        root.addView(status, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END).apply { setMargins(dp(16), dp(16), dp(16), 0) })

        // ---- bandeau de chaîne (bas)
        osd = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = round(BG)
            setPadding(dp(20), dp(14), dp(20), dp(14))
        }
        osdTitle = tv(22f, bold = true)
        osdNow = tv(16f).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
        osdBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            progressTintList = android.content.res.ColorStateList.valueOf(ACCENT)
        }
        osdNext = tv(14f, MUTED).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
        val hint = tv(12f, MUTED).apply { text = "Toucher : liste des chaînes  ·  Glisser ↑ ↓ : chaîne suivante / précédente" }
        osd.addView(osdTitle)
        osd.addView(osdNow)
        osd.addView(osdBar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6)).apply { setMargins(0, dp(6), 0, dp(6)) })
        osd.addView(osdNext)
        osd.addView(hint, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
        root.addView(osd, FrameLayout.LayoutParams(dp(560).coerceAtMost(resources.displayMetrics.widthPixels - dp(32)),
            FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(24) })

        // ---- volet des chaînes (gauche)
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(PANEL)
            setPadding(0, dp(12), 0, 0)
            visibility = View.GONE
            isClickable = true                       // les touchers sur le volet ne vont pas à la vidéo
        }
        panel.addView(tv(18f, bold = true).apply { text = "Chaînes"; setPadding(dp(16), dp(4), dp(16), dp(8)) })
        list = ListView(this).apply {
            adapter = this@PlayerActivity.adapter
            divider = null
            isVerticalScrollBarEnabled = true
            setOnItemClickListener { _, _, pos, _ ->
                play(this@PlayerActivity.adapter.items[pos].sid)
                closePanel()
            }
        }
        panel.addView(list, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(panel, FrameLayout.LayoutParams(dp(380).coerceAtMost((resources.displayMetrics.widthPixels * 0.6).toInt()),
            FrameLayout.LayoutParams.MATCH_PARENT, Gravity.START))

        setContentView(root)
        hideSystemBars()

        // mêmes réglages que le lecteur VLC lancé par server.py (--network-caching=1500)
        vlc = LibVLC(this, arrayListOf("--network-caching=1500"))
        player = MediaPlayer(vlc)
        player.attachViews(video, null, false, false)
        player.setEventListener { ev ->
            when (ev.type) {
                MediaPlayer.Event.Opening -> { vlcState = "ouverture"; hasVideo = false }
                MediaPlayer.Event.Buffering -> buffering = ev.buffering
                MediaPlayer.Event.Playing -> vlcState = "lecture"
                MediaPlayer.Event.Vout -> hasVideo = ev.voutCount > 0
                MediaPlayer.Event.EncounteredError -> vlcState = "erreur"
                MediaPlayer.Event.EndReached -> vlcState = "fin"
            }
            refreshStatus()
        }

        val gestures = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                if (panelOpen) closePanel() else openPanel()
                return true
            }
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (abs(vx) > abs(vy) && abs(vx) > 800) {          // horizontal : volet
                    if (vx > 0 && !panelOpen) openPanel() else if (vx < 0 && panelOpen) closePanel()
                    return true
                }
                if (abs(vy) > 800 && !panelOpen) { zap(if (vy < 0) 1 else -1); return true }
                return false
            }
        })
        root.setOnTouchListener { v, e ->
            if (e.action == MotionEvent.ACTION_UP) v.performClick()
            gestures.onTouchEvent(e)
        }

        app.player = this
        play(intent.getIntExtra(EXTRA_SID, -1))
        ui.post(tick)
    }

    /** Toutes les secondes : état de la lecture ; toutes les 30 s : programmes du volet. */
    private var ticks = 0
    private val tick = object : Runnable {
        override fun run() {
            refreshStatus()
            if (++ticks % 30 == 0) { adapter.reload(); fillOsd() }
            ui.postDelayed(this, 1000)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        play(intent.getIntExtra(EXTRA_SID, -1))
    }

    /** Plus visible (Accueil, autre appli) : on arrête, comme une télé qu'on quitte. */
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) finish()
    }

    override fun onDestroy() {
        ui.removeCallbacksAndMessages(null)
        player.setEventListener(null)
        player.detachViews()
        val p = player
        val v = vlc
        vlcThread.execute {                   // l'arrêt attend la fin du fil de lecture
            p.stop()
            p.release()
            v.release()
        }
        vlcThread.shutdown()
        if (app.player === this) app.player = null
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.hide(WindowInsets.Type.systemBars())
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        }
    }

    // ------------------------------------------------------------------ état de la lecture
    private fun refreshStatus() {
        val st = app.rx.state()
        val dev = st.getJSONObject("device")
        val s = st.getJSONObject("stream")
        val ch = app.rx.channelFor(sid)?.channel
        val want = s.optInt("want", -1).takeIf { !s.isNull("want") }
        val cur = s.optInt("ch", -1).takeIf { !s.isNull("ch") }
        val err = s.optString("error").takeIf { !s.isNull("error") && it.isNotEmpty() }
        val (text, color) = when {
            !dev.optBoolean("ok") -> "⚠ " + dev.optString("error", "clé indisponible") to BAD
            err != null && cur == null -> "⚠ $err (antenne ?)" to BAD
            vlcState == "erreur" -> "⚠ Lecture impossible" to BAD
            vlcState == "fin" -> "⚠ Flux interrompu" to BAD
            want != null && cur != want -> "◌ Réglage C$want…" to WARN
            !hasVideo -> (if (buffering in 1f..99f) "◌ Chargement… ${buffering.toInt()} %" else "◌ Chargement…") to WARN
            else -> {
                val rate = s.optDouble("rate", 0.0)
                val m = st.getJSONObject("monitor").optJSONObject("measures")?.optJSONObject(ch?.toString() ?: "")
                val q = m?.let { if (it.isNull("margin")) null else it.getDouble("margin") }
                "● En lecture" + (if (rate > 0) String.format(Locale.FRANCE, " · %.1f Mbit/s", rate) else "") +
                    (q?.let { String.format(Locale.FRANCE, " · marge %+.0f dB", it) } ?: "") to
                    (if (q != null && q < 3) WARN else GOOD)
            }
        }
        if (text != lastStatus) { lastStatus = text; statusShownAt = System.currentTimeMillis() }
        status.text = text
        status.setTextColor(color)
        // en lecture normale : l'état s'efface après 4 s (reste affiché volet ouvert)
        val quiet = color == GOOD && !panelOpen && System.currentTimeMillis() - statusShownAt > 4000
        status.animate().alpha(if (quiet) 0f else 1f).setDuration(300).start()
    }

    // ------------------------------------------------------------------ bandeau
    private fun fillOsd() {
        val c = app.rx.channelFor(sid)
        osdTitle.text = if (c == null) "service $sid" else listOfNotNull(c.lcn?.toString(), c.name).joinToString("   ")
        val (now, next) = app.rx.nowNext(sid)
        if (now != null) {
            osdNow.text = "${span(now)}   ${now.optString("title")}"
            osdBar.progress = (progressOf(now) * 1000).toInt()
            osdBar.visibility = View.VISIBLE
        } else {
            osdNow.text = "Pas de guide pour cette chaîne"
            osdBar.visibility = View.GONE
        }
        osdNext.text = next?.let { "Ensuite  ${hhmm.format(Date(it.getLong("start") * 1000))}  ${it.optString("title")}" } ?: ""
        osdNext.visibility = if (next == null) View.GONE else View.VISIBLE
    }

    private fun span(ev: JSONObject): String {
        val s = ev.getLong("start")
        return hhmm.format(Date(s * 1000)) + "–" + hhmm.format(Date((s + ev.getInt("duration")) * 1000))
    }

    private fun progressOf(ev: JSONObject): Double {
        val d = ev.getInt("duration").coerceAtLeast(1)
        return ((System.currentTimeMillis() / 1000.0 - ev.getLong("start")) / d).coerceIn(0.0, 1.0)
    }

    private fun showOsd(ms: Long = 5000) {
        fillOsd()
        osd.animate().cancel()
        osd.alpha = 1f
        osd.visibility = View.VISIBLE
        ui.removeCallbacks(hideOsd)
        if (!panelOpen) ui.postDelayed(hideOsd, ms)
    }

    private val hideOsd = Runnable { osd.animate().alpha(0f).setDuration(400).start() }

    // ------------------------------------------------------------------ volet
    private fun openPanel() {
        adapter.reload()
        if (!panelOpen) interceptBack(true)
        panelOpen = true
        panel.visibility = View.VISIBLE
        panel.translationX = -panel.width.toFloat().coerceAtLeast(dp(300).toFloat())
        panel.animate().translationX(0f).setDuration(200).start()
        val i = adapter.items.indexOfFirst { it.sid == sid }
        if (i >= 0) { list.setSelection((i - 2).coerceAtLeast(0)); list.requestFocus() }
        showOsd()
        refreshStatus()
    }

    private fun closePanel() {
        if (panelOpen) interceptBack(false)
        panelOpen = false
        panel.animate().translationX(-panel.width.toFloat()).setDuration(200)
            .withEndAction { if (!panelOpen) panel.visibility = View.GONE }.start()
        ui.removeCallbacks(hideOsd)
        ui.postDelayed(hideOsd, 3000)
    }

    /** Retour : ferme le volet s'il est ouvert (sinon quitte le lecteur). */
    private val backCloses: Any? = if (Build.VERSION.SDK_INT >= 33) OnBackInvokedCallback { closePanel() } else null

    private fun interceptBack(on: Boolean) {
        if (Build.VERSION.SDK_INT >= 33) {
            val cb = backCloses as OnBackInvokedCallback
            if (on) onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb)
            else onBackInvokedDispatcher.unregisterOnBackInvokedCallback(cb)
        }
    }


    private inner class ChannelAdapter : BaseAdapter() {
        var items: List<Channel> = emptyList()
        private var now: Map<Int, JSONObject?> = emptyMap()

        fun reload() {
            items = app.rx.channelList().filter { !it.radio }
            now = items.associate { it.sid to app.rx.nowNext(it.sid).first }
            notifyDataSetChanged()
        }

        override fun getCount() = items.size
        override fun getItem(position: Int) = items[position]
        override fun getItemId(position: Int) = items[position].sid.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val row = (convertView as? LinearLayout) ?: LinearLayout(this@PlayerActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(8), dp(12), dp(8))
                addView(tv(18f, bold = true).apply { gravity = Gravity.CENTER },
                    LinearLayout.LayoutParams(dp(44), LinearLayout.LayoutParams.WRAP_CONTENT))
                addView(LinearLayout(this@PlayerActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(tv(16f, bold = true).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
                    addView(tv(13f, MUTED).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
                    addView(ProgressBar(this@PlayerActivity, null, android.R.attr.progressBarStyleHorizontal).apply {
                        max = 1000
                        progressTintList = android.content.res.ColorStateList.valueOf(ACCENT)
                    }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(4)).apply { topMargin = dp(4) })
                }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(8) })
            }
            val c = items[position]
            val col = row.getChildAt(1) as LinearLayout
            (row.getChildAt(0) as TextView).text = c.lcn?.toString() ?: "·"
            (col.getChildAt(0) as TextView).text = c.name
            val ev = now[c.sid]
            (col.getChildAt(1) as TextView).text = ev?.let { "${span(it)}  ${it.optString("title")}" } ?: "—"
            (col.getChildAt(2) as ProgressBar).apply {
                visibility = if (ev == null) View.INVISIBLE else View.VISIBLE
                progress = ev?.let { (progressOf(it) * 1000).toInt() } ?: 0
            }
            val playing = c.sid == sid
            row.background = if (playing) round(0x334F9CF7, 8) else null
            (row.getChildAt(0) as TextView).setTextColor(if (playing) ACCENT else Color.WHITE)
            return row
        }
    }

    // ------------------------------------------------------------------ lecture
    private fun play(newSid: Int) {
        if (newSid < 0) { finish(); return }
        if (newSid == sid) { showOsd(); return }
        sid = newSid
        hasVideo = false
        vlcState = "ouverture"
        buffering = 0f
        val url = app.web.url(sid)
        showOsd()
        adapter.notifyDataSetChanged()
        refreshStatus()
        // setMedia/stop ferment l'entrée en cours et attendent son fil (plusieurs secondes
        // parfois) : jamais sur le fil de l'interface (blocage -> Android tue l'appli).
        vlcThread.execute {
            player.stop()
            val m = Media(vlc, Uri.parse(url))
            player.media = m
            m.release()
            player.play()
        }
    }

    /** Chaîne suivante / précédente parmi les chaînes TV, dans l'ordre de la liste. */
    private fun zap(d: Int) {
        val tvs = app.rx.channelList().filter { !it.radio }
        if (tvs.isEmpty()) return
        val i = tvs.indexOfFirst { it.sid == sid }.coerceAtLeast(0)
        play(tvs[(i + d + tvs.size) % tvs.size].sid)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (panelOpen) {
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MENU -> { closePanel(); return true }
            }
            return super.onKeyDown(keyCode, event)       // ↑ ↓ Entrée : navigation dans la liste
        }
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_PAGE_UP -> zap(1)
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_PAGE_DOWN -> zap(-1)
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER -> openPanel()
            KeyEvent.KEYCODE_INFO -> showOsd()
            else -> return super.onKeyDown(keyCode, event)
        }
        return true
    }
}
