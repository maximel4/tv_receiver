package fr.a850.tnt.driver

import java.io.IOException
import java.util.Locale

/**
 * Couche protocole AF9015 (bridge USB de l'A850) — port de a850/af9015.py.
 *
 * Requête (EP 0x02, bulk OUT) :
 *   [0] cmd [1] seq [2] i2c_addr<<1|dir [3] addr_hi [4] addr_lo [5] mbox [6] addr_len [7] data_len [8..] data
 * Réponse (EP 0x81, bulk IN) : [0] seq [1] statut (0 = OK) [2..] données
 */
open class Af9015Exception(msg: String) : IOException(msg)
class UsbTimeoutException(msg: String) : Af9015Exception(msg)

/** Transport USB : UsbDeviceConnection sur Android, faux périphérique dans les tests. */
interface UsbLink {
    /** Nombre d'octets envoyés ; < 0 = échec (timeout). */
    fun bulkOut(ep: Int, data: ByteArray, timeoutMs: Int): Int
    /** Nombre d'octets reçus dans buf ; < 0 = échec (timeout). */
    fun bulkIn(ep: Int, buf: ByteArray, timeoutMs: Int): Int
}

/** Horloge monotone (s) et attente : remplaçable dans les tests. */
interface Clock {
    fun now(): Double
    fun sleep(seconds: Double)
}

object SystemClock : Clock {
    override fun now(): Double = System.nanoTime() / 1e9
    override fun sleep(seconds: Double) {
        if (seconds > 0) Thread.sleep((seconds * 1000).toLong())
    }
}

class Af9015(
    private val link: UsbLink,
    var timeoutMs: Int = 2000,
    private val clock: Clock = SystemClock,
    /** Journal brut des commandes, même format que A850_TRACE (tools/decode_usbmon.py). */
    var trace: ((String) -> Unit)? = null,
) {
    companion object {
        const val VID = 0x07CA
        const val PID = 0x850A
        const val EP_CMD_OUT = 0x02
        const val EP_CMD_IN = 0x81
        const val EP_TS_IN = 0x84

        const val BUF_LEN = 63
        const val REQ_HDR_LEN = 8
        const val ACK_HDR_LEN = 2

        const val GET_CONFIG = 0x10
        const val DOWNLOAD_FIRMWARE = 0x11
        const val BOOT = 0x13
        const val READ_MEMORY = 0x20
        const val WRITE_MEMORY = 0x21
        const val READ_WRITE_I2C = 0x22
        const val COPY_FIRMWARE = 0x23
        const val WRITE_VIRTUAL_MEMORY = 0x26
        const val GET_IR_CODE = 0x27
        const val RECONNECT_USB = 0x5A
        const val READ_I2C = 0x100       // pseudo-commandes (comme Linux)
        const val WRITE_I2C = 0x101

        const val I2C_EEPROM = 0x50
        const val I2C_DEMOD = 0x1C
        const val I2C_TUNER = 0x63
    }

    var seq = 0
        private set

    /**
     * À appeler à l'ouverture. Pas d'équivalent de set_configuration()/clear_halt() :
     * ils remettraient à zéro les data toggles côté hôte mais pas dans le firmware 8051
     * (cf. README, « Pièges »). Une commande perdue suffit à les réaligner.
     */
    fun resync(tries: Int = 4) {
        val saved = timeoutMs
        timeoutMs = 300
        try {
            repeat(tries) {
                try {
                    getConfig()
                    return
                } catch (_: UsbTimeoutException) {
                }
            }
        } finally {
            timeoutMs = saved
        }
        throw Af9015Exception("la clé ne répond plus : débrancher / rebrancher")
    }

    /** Envoie une requête ; retourne les données lues (vide pour une écriture). */
    fun ctrlMsg(
        cmd: Int, i2cAddr: Int = 0, addr: Int = 0, mbox: Int = 0, addrLen: Int = 0,
        data: ByteArray? = null, dataLen: Int = 0,
    ): ByteArray {
        var write = true
        var wireCmd = cmd
        var dirBit = 0
        var dlen = dataLen
        when (cmd) {
            GET_CONFIG, READ_MEMORY, RECONNECT_USB -> write = false
            READ_I2C -> { write = false; dirBit = 1; wireCmd = READ_WRITE_I2C }
            WRITE_I2C -> wireCmd = READ_WRITE_I2C
            WRITE_MEMORY -> if ((addr and 0xFF00) == 0xFF00 || (addr and 0xFF00) == 0xAE00) {
                wireCmd = WRITE_VIRTUAL_MEMORY
            }
            WRITE_VIRTUAL_MEMORY, COPY_FIRMWARE, DOWNLOAD_FIRMWARE, BOOT -> {}
            else -> throw Af9015Exception(String.format(Locale.ROOT, "commande inconnue 0x%02x", cmd))
        }
        val payload = if (write) (data ?: ByteArray(0)) else ByteArray(0)
        if (write) {
            dlen = payload.size
            if (dlen > BUF_LEN - REQ_HDR_LEN) throw Af9015Exception("trop de données pour une requête")
        } else if (dlen > BUF_LEN - ACK_HDR_LEN) {
            throw Af9015Exception("lecture trop longue pour une requête")
        }

        val s = seq
        seq = (seq + 1) and 0xFF
        val pkt = ByteArray(REQ_HDR_LEN + payload.size)
        pkt[0] = wireCmd.toByte()
        pkt[1] = s.toByte()
        pkt[2] = ((i2cAddr shl 1) or dirBit).toByte()
        pkt[3] = (addr shr 8).toByte()
        pkt[4] = addr.toByte()
        pkt[5] = mbox.toByte()
        pkt[6] = addrLen.toByte()
        pkt[7] = dlen.toByte()
        payload.copyInto(pkt, REQ_HDR_LEN)
        if (link.bulkOut(EP_CMD_OUT, pkt, timeoutMs) != pkt.size) {
            throw UsbTimeoutException("écriture EP 0x02 : délai dépassé")
        }

        if (cmd == DOWNLOAD_FIRMWARE || cmd == RECONNECT_USB) {
            trace?.invoke(String.format(Locale.ROOT, "%.6f OUT %s", clock.now(), pkt.hex()))
            return ByteArray(0)            // pas d'acquittement
        }

        val rlen = ACK_HDR_LEN + if (write) 0 else dlen
        var resp = readResponse()
        while (resp.isNotEmpty() && (resp[0].toInt() and 0xFF) != s) {   // réponse périmée
            resp = readResponse()
        }
        trace?.invoke(String.format(Locale.ROOT, "%.6f OUT %s IN %s", clock.now(), pkt.hex(), resp.hex()))
        if (resp.size < rlen) throw Af9015Exception("réponse courte (${resp.size} < $rlen) : ${resp.hex()}")
        if (resp[1].toInt() != 0) {
            throw Af9015Exception(String.format(Locale.ROOT, "cmd 0x%02x addr 0x%04x : statut 0x%02x",
                wireCmd, addr, resp[1].toInt() and 0xFF))
        }
        return resp.copyOfRange(ACK_HDR_LEN, rlen)
    }

    private fun readResponse(): ByteArray {
        val buf = ByteArray(64)
        val n = link.bulkIn(EP_CMD_IN, buf, timeoutMs)
        if (n < 0) throw UsbTimeoutException("lecture EP 0x81 : délai dépassé")
        return buf.copyOf(n)
    }

    // ------------------------------------------------------------------ helpers
    /** 0x02 = firmware chargé (warm), sinon cold. */
    fun getConfig(): Int = ctrlMsg(GET_CONFIG, dataLen = 1)[0].toInt() and 0xFF

    fun isWarm(): Boolean = getConfig() == 0x02

    fun i2cWrite(i2cAddr: Int, reg: Int, data: ByteArray, addrLen: Int = 1) {
        ctrlMsg(WRITE_I2C, i2cAddr, reg, addrLen = addrLen, data = data)
    }

    /** Charge le firmware en RAM (0x5100...) puis BOOT. Volatile : à refaire à chaque branchement. */
    fun downloadFirmware(fw: ByteArray) {
        val maxlen = BUF_LEN - REQ_HDR_LEN
        var off = 0
        while (off < fw.size) {
            ctrlMsg(DOWNLOAD_FIRMWARE, addr = 0x5100 + off, data = fw.copyOfRange(off, minOf(off + maxlen, fw.size)))
            off += maxlen
        }
        ctrlMsg(BOOT)
    }
}

fun ByteArray.hex(): String = joinToString("") { String.format(Locale.ROOT, "%02x", it.toInt() and 0xFF) }
