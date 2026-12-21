package fr.a850.tnt.usb

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbManager
import android.hardware.usb.UsbRequest
import android.os.Build
import fr.a850.tnt.driver.A850
import fr.a850.tnt.driver.Af9015
import fr.a850.tnt.driver.UsbLink
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/** Source de blocs TS (EP 0x84). */
interface TsSource {
    /** Prochain bloc ; tableau vide si rien pendant timeoutMs ; null une fois arrêté. */
    fun get(timeoutMs: Long): ByteArray?
    fun stop()
}

/** Clé ouverte : pilote + lecteur TS + fermeture. `id` change à chaque branchement. */
class OpenStick(val id: String, val dev: A850, val newReader: () -> TsSource, val close: () -> Unit)

/** Accès à la clé. */
interface StickPort {
    /** (identifiant du branchement, autorisation accordée) ou null si absente. */
    fun present(): Pair<String, Boolean>?
    fun requestPermission()
    fun open(log: (String) -> Unit): OpenStick
}

class AndroidUsbLink(private val c: UsbDeviceConnection, private val out: UsbEndpoint, private val inp: UsbEndpoint) : UsbLink {
    override fun bulkOut(ep: Int, data: ByteArray, timeoutMs: Int): Int = c.bulkTransfer(out, data, data.size, timeoutMs)
    override fun bulkIn(ep: Int, buf: ByteArray, timeoutMs: Int): Int = c.bulkTransfer(inp, buf, buf.size, timeoutMs)
}

/**
 * Lecture asynchrone du flux TS — équivalent de a850/usb_stream.py : N requêtes bulk toujours
 * en vol (UsbRequest.queue), resoumises dès leur retour. La clé envoie un bloc de 87 paquets
 * (16 356 o) toutes les ~5 ms et sa FIFO est petite : en lecture synchrone on perd des blocs.
 */
class UsbTsReader(
    private val conn: UsbDeviceConnection, private val ep: UsbEndpoint,
    nTransfers: Int = 16, private val size: Int = 87 * 188,
) : TsSource {
    private val q = ArrayBlockingQueue<ByteArray>(4096)
    private val reqs = ArrayList<UsbRequest>()
    @Volatile private var running = true
    @Volatile private var ended = false
    var lost = 0; private set          // blocs jetés faute de consommateur
    var errors = 0; private set
    private val thread: Thread

    init {
        repeat(nTransfers) {
            val r = UsbRequest()
            if (!r.initialize(conn, ep)) throw IOException("UsbRequest.initialize")
            val buf = ByteBuffer.allocateDirect(size)
            r.clientData = buf
            reqs += r
        }
        var pending = 0
        for (r in reqs) {
            if (!r.queue(r.clientData as ByteBuffer)) throw IOException("UsbRequest.queue")
            pending++
        }
        thread = Thread({ loop(pending) }, "ts-usb").apply { isDaemon = true; start() }
    }

    private fun loop(pending0: Int) {
        var pending = pending0
        var idleAfterStop = 0
        try {
            while (pending > 0) {
                val r: UsbRequest? = try {
                    conn.requestWait(100)
                } catch (_: TimeoutException) {
                    // arrêt demandé : les requêtes annulées reviennent vite ; au-delà de 1 s on abandonne
                    if (!running && ++idleAfterStop >= 10) break
                    continue
                }
                if (r == null) {                    // erreur (clé débranchée) : on arrête tout
                    errors++
                    running = false
                    break
                }
                pending--
                val buf = r.clientData as ByteBuffer
                val n = buf.position()             // octets reçus (queue(ByteBuffer), API 26+)
                if (n > 0 && running) {
                    val b = ByteArray(n)
                    buf.flip()
                    buf.get(b)
                    if (!q.offer(b)) lost++
                }
                buf.clear()
                if (running) {
                    if (r.queue(buf)) pending++ else errors++
                }
            }
        } finally {
            ended = true
            // comme usb_stream.py : on ne libère que si plus aucune requête n'est chez le noyau
            if (pending == 0) for (r in reqs) r.close()
        }
    }

    override fun get(timeoutMs: Long): ByteArray? {
        val b = q.poll(timeoutMs, TimeUnit.MILLISECONDS)
        if (b != null) return b
        return if (ended && q.isEmpty()) null else ByteArray(0)
    }

    override fun stop() {
        if (!running && ended) return
        running = false
        for (r in reqs) r.cancel()
        thread.join(2000)
    }
}

class AndroidStickPort(private val ctx: Context) : StickPort {
    companion object {
        const val ACTION_USB_PERMISSION = "fr.a850.tnt.USB_PERMISSION"
        const val FIRMWARE_ASSET = "dvb-usb-af9015.fw"
    }

    private val usb = ctx.getSystemService(Context.USB_SERVICE) as UsbManager
    private var asked: String? = null

    private fun device(): UsbDevice? =
        usb.deviceList.values.firstOrNull { it.vendorId == Af9015.VID && it.productId == Af9015.PID }

    override fun present(): Pair<String, Boolean>? = device()?.let { it.deviceName to usb.hasPermission(it) }

    /** Une seule demande par branchement (la boîte de dialogue système suffit). */
    override fun requestPermission() {
        val d = device() ?: return
        if (asked == d.deviceName) return
        asked = d.deviceName
        val flags = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val pi = PendingIntent.getBroadcast(ctx, 0, Intent(ACTION_USB_PERMISSION).setPackage(ctx.packageName), flags)
        usb.requestPermission(d, pi)
    }

    override fun open(log: (String) -> Unit): OpenStick {
        val d = device() ?: throw IOException("clé absente")
        val conn = usb.openDevice(d) ?: throw IOException("openDevice a échoué (autorisation ?)")
        try {
            val intf = d.getInterface(0)
            if (!conn.claimInterface(intf, true)) throw IOException("claimInterface a échoué")
            var epOut: UsbEndpoint? = null
            var epCmdIn: UsbEndpoint? = null
            var epTs: UsbEndpoint? = null
            for (i in 0 until intf.endpointCount) {
                val e = intf.getEndpoint(i)
                if (e.type != UsbConstants.USB_ENDPOINT_XFER_BULK) continue
                when (e.address) {
                    Af9015.EP_CMD_OUT -> epOut = e
                    Af9015.EP_CMD_IN -> epCmdIn = e
                    Af9015.EP_TS_IN -> epTs = e
                }
            }
            if (epOut == null || epCmdIn == null || epTs == null) throw IOException("points d'accès USB introuvables")
            val b = Af9015(AndroidUsbLink(conn, epOut, epCmdIn))
            A850.ensureWarm(b, { ctx.assets.open(FIRMWARE_ASSET).use { it.readBytes() } }, log)
            val dev = A850(b, log)
            val ts: UsbEndpoint = epTs
            return OpenStick(d.deviceName, dev, { UsbTsReader(conn, ts) }) {
                conn.releaseInterface(intf)
                conn.close()
            }
        } catch (e: Exception) {
            conn.close()
            throw e
        }
    }
}
