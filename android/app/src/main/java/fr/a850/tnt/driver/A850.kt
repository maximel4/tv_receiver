package fr.a850.tnt.driver

import fr.a850.tnt.tuner.Mxl5005s

/**
 * Assemblage A850 = bridge AF9015 + démodulateur AF9013 + tuner MxL5005S — port de a850/a850.py.
 *
 * Séquence du pilote Linux : firmware -> af9015_init -> af9013 probe -> init (démod puis
 * tuner) -> set_frontend (tuner.set_params puis démod) -> streaming_ctrl.
 */
class A850(
    val b: Af9015,
    private val log: (String) -> Unit = {},
    private val clock: Clock = SystemClock,
    verbose: Boolean = false,
) {
    private val debug: (String) -> Unit = if (verbose) log else { _ -> }
    val demod = Af9013(b, clk = 28_000_000, ifFrequency = 4_570_000, specInv = false, clock = clock)
    val tuner = Mxl5005s(demod::tunerI2cWrite, log = debug, clock = clock)
    var streaming = false
        private set
    private var lockAt: Double? = null      // 1er verrouillage vu depuis le dernier réglage

    companion object {
        /**
         * Délai minimal entre deux réglages. Les écritures I2C du tuner arrivant juste après le
         * verrouillage du réglage précédent figent le démod jusqu'au débranchement (« AF9015
         * firmware does not like if it gets interrupted by I2C adapter request on some critical
         * phases », af9015.c). Constaté le 21/12/2026 : ~5 ms après le verrou -> mort.
         */
        const val MIN_RETUNE_S = 2.0
        /** Et 2 s après tout verrouillage constaté (précaution, cf. README). */
        const val MIN_AFTER_LOCK_S = 2.0

        /** Dernier réglage, partagé par toutes les instances (équivalent du fichier horodaté Python). */
        @Volatile private var lastTune = -1e9

        /**
         * Ouvre la clé : resynchronise, charge le firmware si elle est à froid.
         * Linux (dvb_usb_v2) ne s'attend pas à une ré-énumération après BOOT : on attend
         * simplement que GET_CONFIG réponde « chaud » sur la même connexion.
         */
        fun ensureWarm(b: Af9015, firmware: () -> ByteArray, log: (String) -> Unit, clock: Clock = SystemClock) {
            b.resync()
            if (b.isWarm()) {
                log("Déjà à chaud.")
                return
            }
            val fw = firmware()
            log("À froid -> chargement du firmware (${fw.size} o)")
            b.downloadFirmware(fw)
            repeat(30) {
                clock.sleep(0.2)
                try {
                    if (b.isWarm()) return
                } catch (_: Af9015Exception) {
                }
            }
            throw Af9015Exception("La clé n'est pas passée à chaud")
        }
    }

    // registres du bridge (regmap af9015 : i2c_addr 0, sans mbox)
    fun breg(reg: Int): Int = b.ctrlMsg(Af9015.READ_MEMORY, 0, reg, dataLen = 1)[0].toInt() and 0xFF

    fun bwrite(reg: Int, data: ByteArray) {
        b.ctrlMsg(Af9015.WRITE_MEMORY, 0, reg, data = data)
    }

    fun bupdate(reg: Int, mask: Int, v: Int) {
        val o = breg(reg)
        val n = (o and mask.inv()) or (v and mask)
        if (n != o) bwrite(reg, byteArrayOf(n.toByte()))
    }

    /** Retourne la version du firmware du bridge. */
    fun open(): String {
        val t0 = clock.now()
        bwrite(0x98E9, byteArrayOf(0xFF.toByte()))         // af9015_init (RC canary)
        // NB : ne jamais LIRE le MxL5005 en I2C « nu » : il bloque le bus. Linux n'écrit que.
        val ver = demod.probe()
        log("Firmware AF9015 $ver")
        demod.init()
        guardRetune()                                     // tuner.init() = écritures I2C tuner
        tuner.init()
        log("Tuner MxL5005 initialisé")
        log(String.format(java.util.Locale.ROOT, "Init démod + tuner en %.2f s", clock.now() - t0))
        return ver
    }

    private fun guardRetune() {
        val wait = lastTune + MIN_RETUNE_S - clock.now()
        if (wait > 0) {
            debug(String.format(java.util.Locale.ROOT, "attente %.1f s avant réglage", wait))
            clock.sleep(wait)
        }
    }

    private fun guardLateLock() {
        if (lastTune < 0) return
        if (lockAt == null) {
            for (i in 0 until 3) {                         // verrou arrivé depuis la dernière lecture ?
                if (demod.rreg(0xD507) and 0x40 != 0) {
                    lockAt = clock.now()
                    break
                }
                if (i < 2) clock.sleep(0.15)
            }
        }
        val at = lockAt ?: return
        val wait = at + MIN_AFTER_LOCK_S - clock.now()
        if (wait > 0) {
            debug(String.format(java.util.Locale.ROOT, "verrou récent : attente %.1f s avant réglage", wait))
            clock.sleep(wait)
        }
    }

    fun tune(freqHz: Long, bandwidthHz: Long = 8_000_000) {
        guardRetune()
        guardLateLock()
        val t0 = clock.now()
        tuner.setParams(freqHz, bandwidthHz)
        demod.setFrontend(bandwidthHz, tuner.ifFrequency())
        lastTune = clock.now()
        lockAt = null
        debug(String.format(java.util.Locale.ROOT, "Réglé sur %.3f MHz en %.2f s", freqHz / 1e6, clock.now() - t0))
    }

    /** af9015_streaming_ctrl pour l'adaptateur 0 (EP 0x84), USB 2.0. */
    fun stream(on: Boolean) {
        if (on && !streaming) {
            val utmp1 = 87 * 188 / 4
            bwrite(0xDD88, byteArrayOf(utmp1.toByte(), (utmp1 shr 8).toByte()))
            bwrite(0xDD0C, byteArrayOf((512 / 4).toByte()))
            bupdate(0xD50B, 0x01, 0x00)
            bupdate(0xD520, 0x10, 0x00)
            bupdate(0xDD13, 0x20, 0x00)
            bupdate(0xDD11, 0x20, 0x20)
            bupdate(0xD507, 0x04, 0x00)
        } else if (!on && streaming) {
            bupdate(0xD507, 0x04, 0x04)
            bupdate(0xDD11, 0x20, 0x00)
            bupdate(0xDD13, 0x20, 0x20)
        }
        streaming = on
    }

    fun status(): Stats {
        val st = demod.readStatus()
        if (st.hasLock && lockAt == null) lockAt = clock.now()
        return st
    }

    /** Pas de demod.sleep() (Linux le fait) : inutile ici, cf. af9013.py. */
    fun close() {
        stream(false)
    }
}
