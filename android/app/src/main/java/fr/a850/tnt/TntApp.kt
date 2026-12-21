package fr.a850.tnt

import android.app.Application
import android.content.Intent
import android.util.Log
import fr.a850.tnt.usb.AndroidStickPort

/**
 * Process de l'appli : un récepteur (un fil qui pilote la clé) et le serveur HTTP local,
 * créés au premier écran et gardés tant que le process vit.
 */
class TntApp : Application() {
    lateinit var rx: Receiver; private set
    lateinit var web: WebServer; private set
    private var started = false

    /** Lecteur intégré au premier plan (pour /api/state) ; fermé par /api/stop. */
    @Volatile var player: PlayerActivity? = null

    @Synchronized
    fun ensureStarted() {
        if (started) return
        rx = Receiver(AndroidStickPort(this), filesDir) { Log.i("A850", it) }
        web = WebServer(
            rx,
            page = { assets.open("index.html").use { it.readBytes() } },
            onPlay = { sid ->
                startActivity(Intent(this, PlayerActivity::class.java)
                    .putExtra(PlayerActivity.EXTRA_SID, sid)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            },
            onStop = { player?.let { p -> p.runOnUiThread { p.finish() } } },
            playerActive = { player != null },
        )
        rx.start()
        web.start()
        started = true
    }
}
