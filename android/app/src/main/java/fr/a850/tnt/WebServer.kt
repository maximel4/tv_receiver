package fr.a850.tnt

import fr.a850.tnt.ts.ServiceFilter
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder

/**
 * Serveur HTTP local — même API que a850/server.py, pour la même interface (ui/index.html)
 * affichée dans une WebView, et le flux d'une chaîne pour libVLC :
 *   http://127.0.0.1:8850/stream/<sid>.ts
 */
class WebServer(
    private val rx: Receiver,
    private val page: () -> ByteArray,
    private val onPlay: (Int) -> Unit,
    private val onStop: () -> Unit,
    private val playerActive: () -> Boolean,
    val port: Int = 8850,
) {
    private val server = ServerSocket(port, 50, InetAddress.getByName("127.0.0.1"))
    @Volatile private var running = true

    fun url(sid: Int) = "http://127.0.0.1:$port/stream/$sid.ts"

    fun start() {
        Thread({
            while (running) {
                val s = try { server.accept() } catch (_: IOException) { break }
                Thread({ handle(s) }, "http").apply { isDaemon = true; start() }
            }
        }, "http-accept").apply { isDaemon = true; start() }
    }

    fun close() {
        running = false
        try { server.close() } catch (_: IOException) {}
    }

    // ------------------------------------------------------------------ requêtes
    private class Req(val method: String, val path: String, val body: ByteArray)

    private fun readLine(i: InputStream): String? {
        val b = ByteArrayOutputStream()
        while (true) {
            val c = i.read()
            if (c < 0) return if (b.size() == 0) null else b.toString("ISO-8859-1")
            if (c == '\n'.code) return b.toString("ISO-8859-1").trimEnd('\r')
            b.write(c)
            if (b.size() > 8192) throw IOException("ligne trop longue")
        }
    }

    private fun parse(i: InputStream): Req? {
        val first = readLine(i) ?: return null
        val parts = first.split(" ")
        if (parts.size < 2) return null
        var len = 0
        while (true) {
            val l = readLine(i) ?: break
            if (l.isEmpty()) break
            val k = l.substringBefore(':').trim().lowercase()
            if (k == "content-length") len = l.substringAfter(':').trim().toIntOrNull() ?: 0
        }
        if (len > 1_000_000) throw IOException("corps trop grand")
        val body = ByteArray(len)
        var n = 0
        while (n < len) {
            val r = i.read(body, n, len - n)
            if (r < 0) break
            n += r
        }
        val path = URLDecoder.decode(parts[1].substringBefore('?'), "UTF-8")
        return Req(parts[0], path, body)
    }

    private fun send(o: OutputStream, code: Int, body: ByteArray, ctype: String, extra: String = "") {
        val reason = mapOf(200 to "OK", 400 to "Bad Request", 404 to "Not Found")[code] ?: "Error"
        val h = "HTTP/1.1 $code $reason\r\nContent-Type: $ctype\r\nContent-Length: ${body.size}\r\n" +
            "Cache-Control: no-store\r\nConnection: close\r\n$extra\r\n"
        o.write(h.toByteArray(Charsets.ISO_8859_1))
        o.write(body)
        o.flush()
    }

    private fun json(o: OutputStream, v: Any, code: Int = 200) =
        send(o, code, v.toString().toByteArray(Charsets.UTF_8), "application/json; charset=utf-8")

    private fun handle(s: Socket) {
        s.use {
            try {
                s.soTimeout = 10_000
                val inp = BufferedInputStream(s.getInputStream())
                val out = s.getOutputStream()
                val r = parse(inp) ?: return
                if (r.method == "GET") get(r.path, out, s) else if (r.method == "POST") post(r, out)
                else send(out, 400, "méthode".toByteArray(), "text/plain; charset=utf-8")
            } catch (_: IOException) {
            }
        }
    }

    private fun channels(): JSONArray {
        val a = JSONArray()
        for (c in rx.channelList()) {
            val (cur, nxt) = rx.nowNext(c.sid)
            a.put(c.toJson().put("now", cur ?: JSONObject.NULL).put("next", nxt ?: JSONObject.NULL).put("url", url(c.sid)))
        }
        return a
    }

    private fun playlist(): String {
        val sb = StringBuilder("#EXTM3U\n")
        for (c in rx.channelList()) {
            if (c.radio) continue
            val n = c.lcn?.toString() ?: ""
            sb.append("#EXTINF:-1 tvg-chno=\"$n\" tvg-name=\"${c.name}\",$n ${c.name}".replace(",  ", ", ")).append('\n')
            sb.append(url(c.sid)).append('\n')
        }
        return sb.toString()
    }

    private fun get(path: String, out: OutputStream, s: Socket) {
        when {
            path == "/" || path == "/index.html" -> send(out, 200, page(), "text/html; charset=utf-8")
            path == "/api/state" -> json(out, rx.state().put("players", JSONArray(listOf("vlc")))
                .put("player", if (playerActive()) "vlc" else JSONObject.NULL))
            path == "/api/channels" -> json(out, channels())
            path.startsWith("/api/epg/") -> {
                val sid = path.substringAfterLast('/').toIntOrNull()
                    ?: return send(out, 404, "introuvable".toByteArray(), "text/plain; charset=utf-8")
                json(out, JSONArray(rx.epgFor(sid)))
            }
            path == "/playlist.m3u" -> send(out, 200, playlist().toByteArray(Charsets.UTF_8),
                "audio/x-mpegurl; charset=utf-8", "Content-Disposition: attachment; filename=\"tnt.m3u\"\r\n")
            path.startsWith("/stream/") && path.endsWith(".ts") -> {
                val sid = path.substring(8, path.length - 3).toIntOrNull()
                    ?: return send(out, 404, "introuvable".toByteArray(), "text/plain; charset=utf-8")
                stream(sid, out, s)
            }
            else -> send(out, 404, "introuvable".toByteArray(), "text/plain; charset=utf-8")
        }
    }

    private fun stream(sid: Int, out: OutputStream, s: Socket) {
        val sub = try {
            rx.subscribe(sid)
        } catch (_: NoSuchElementException) {
            return send(out, 404, "chaine inconnue (lancer une recherche)".toByteArray(), "text/plain")
        }
        try {
            out.write(("HTTP/1.1 200 OK\r\nContent-Type: video/mp2t\r\nCache-Control: no-store\r\n" +
                "Connection: close\r\n\r\n").toByteArray(Charsets.ISO_8859_1))
            out.flush()
            s.soTimeout = 0
            val filt = ServiceFilter(sid)
            while (true) {
                val chunk = sub.next(15) ?: break     // fin, ou rien depuis 15 s (réglage raté, verrou perdu)
                val data = filt.feed(chunk)
                if (data.isNotEmpty()) out.write(data)
            }
        } catch (_: IOException) {
        } finally {
            rx.unsubscribe(sub)
        }
    }

    private fun post(r: Req, out: OutputStream) {
        try {
            val b = if (r.body.isEmpty()) JSONObject() else JSONObject(String(r.body, Charsets.UTF_8))
            when (r.path) {
                "/api/monitor" -> {
                    val chs = b.optJSONArray("channels")?.let { a -> List(a.length()) { a.getInt(it) } }
                    val dwell = if (b.has("dwell") && !b.isNull("dwell")) b.getDouble("dwell") else null
                    val on = if (b.has("on") && !b.isNull("on")) b.getBoolean("on") else null
                    rx.setMonitor(chs, dwell, on)
                    json(out, JSONObject().put("ok", true))
                }
                "/api/scan" -> {
                    val chs = if (b.optString("site").isNotEmpty()) {
                        Tnt.SITES[b.getString("site")]?.second?.keys?.sorted() ?: throw IllegalArgumentException("site inconnu")
                    } else {
                        (b.optInt("from", 21)..b.optInt("to", 48)).toList()
                    }
                    rx.requestScan(chs)
                    json(out, JSONObject().put("ok", true).put("channels", JSONArray(chs)))
                }
                "/api/play" -> {
                    val sid = b.getInt("sid")
                    rx.channelFor(sid) ?: throw IllegalArgumentException("chaîne inconnue (lancer une recherche)")
                    onPlay(sid)
                    json(out, JSONObject().put("ok", true).put("player", "vlc"))
                }
                "/api/stop" -> {
                    onStop()
                    rx.stopStream()
                    json(out, JSONObject().put("ok", true))
                }
                else -> json(out, JSONObject().put("ok", false).put("error", "introuvable"), 404)
            }
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            json(out, JSONObject().put("ok", false).put("error", e.message ?: e.toString()), 400)
        }
    }
}
