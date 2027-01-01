package org.mothvpn.core

import org.json.JSONObject
import java.net.URLDecoder
import java.nio.ByteBuffer
import java.util.Base64

/**
 * Provider's caption for one server (display only, never logged).
 * Links: base64 in "#name?serverDescription=…" (or appended to vmess://…), also accepted in the query.
 * VMess: plain JSON field serverDescription. JSON / Clash: meta.serverDescription, serverDescription or description.
 */
object ServerDescriptions {
    data class Split(val link: String, val description: String)
    private val marker = Regex("[?&](?:serverDescription|server-description|server_description)=", RegexOption.IGNORE_CASE)
    private val encodedMarker = Regex("%3FserverDescription%3D", RegexOption.IGNORE_CASE)
    private val keys = listOf("serverDescription", "server-description", "server_description", "description")

    private fun percent(s: String): String = runCatching { URLDecoder.decode(s.replace("+", "%2B"), "UTF-8") }.getOrDefault(s)

    fun clean(v: Any?): String {
        if (v !is String) return ""
        val t = ProviderLinks.announceText(v).replace('\n', ' ').trim()
        return if (t.length <= 200) t else t.take(199).trimEnd() + "…"
    }

    fun fields(get: (String) -> Any?, meta: (String) -> Any? = { null }): String {
        for (k in keys) clean(meta(k)).takeIf { it.isNotEmpty() }?.let { return it }
        for (k in keys) clean(get(k)).takeIf { it.isNotEmpty() }?.let { return it }
        return ""
    }

    fun json(o: JSONObject): String {
        val m = o.optJSONObject("meta")
        return fields({ o.opt(it) }, { m?.opt(it) })
    }

    /** A link parameter is base64 (standard or URL-safe); a plain-text value is kept as it is. */
    fun linkValue(raw: String): String {
        val v = percent(raw.trim())
        if (v.startsWith("base64:", ignoreCase = true)) return clean(v)
        val compact = v.trim()
        if (compact.length >= 2 && compact.matches(Regex("[A-Za-z0-9+/_-]+={0,2}"))) {
            for (d in listOf(Base64.getDecoder(), Base64.getUrlDecoder())) {
                val decoded = runCatching {
                    Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(d.decode(compact))).toString()
                }.getOrNull()
                if (decoded != null && decoded.isNotBlank() && decoded.none { it.isISOControl() && it != '\n' && it != '\r' && it != '\t' }) return clean(decoded)
            }
        }
        return clean(v)
    }

    fun split(input: String): Split {
        val link = input.trim()
        val hash = link.indexOf('#')
        val fragment = if (hash >= 0) link.substring(hash + 1) else ""
        if (hash >= 0) {
            marker.find(fragment)?.let { m ->
                val value = fragment.substring(m.range.last + 1).substringBefore('&')
                return Split(link.substring(0, hash + 1 + m.range.first), linkValue(value))
            }
            encodedMarker.find(fragment)?.let { m ->
                val value = percent(fragment.substring(m.range.last + 1))
                return Split(link.substring(0, hash + 1 + m.range.first), linkValue(value.replace("+", "%2B").replace("%", "%25")))
            }
        }
        val base = if (hash >= 0) link.substring(0, hash) else link
        val rest = if (hash >= 0) link.substring(hash) else ""
        val start = base.indexOf("://").let { if (it < 0) 0 else it + 3 }
        val m = marker.find(base, start) ?: return Split(input, "")
        val value = base.substring(m.range.last + 1).substringBefore('&')
        val end = base.indexOf('&', m.range.last + 1)
        val after = if (end < 0) "" else base.substring(end + 1)
        val before = base.substring(0, m.range.first)
        val rebuilt = when {
            after.isEmpty() -> before
            m.value.startsWith("?") -> before + "?" + after
            else -> before + "&" + after
        }
        return Split(rebuilt + rest, linkValue(value))
    }

    /** Description of a saved link, also for servers saved before descriptions were stored separately. */
    fun fromLink(link: String): String {
        if (link.isEmpty()) return ""
        return runCatching {
            val s = split(link)
            if (s.description.isNotEmpty()) s.description
            else if (s.link.startsWith("vmess://", ignoreCase = true)) {
                val payload = s.link.substringAfter("://").substringBefore('#')
                json(JSONObject(Subscriptions.unbase64(payload)))
            } else ""
        }.getOrDefault("")
    }
}
