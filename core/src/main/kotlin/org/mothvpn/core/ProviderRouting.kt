package org.mothvpn.core

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/**
 * Xray JSON documents with several proxy outbounds and the provider's routing rules between them (Happ-style configs):
 * one server per document, named by remarks. The stored outbound is the main one (so ping, labels and the protocol subtitle
 * describe it) plus [KEY] with the other outbounds, the kept provider rules and the ids of the servers it replaces.
 * The provider rules are applied when the Xray config is built, unless "Provider routing" is off for the subscription.
 */
object ProviderRouting {
    const val KEY = "mothProviderRouting"
    private val infrastructure = mapOf("freedom" to "direct", "direct" to "direct", "blackhole" to "block", "block" to "block")
    private val matchers = listOf("domain", "ip", "port", "network", "protocol", "sourcePort")

    /** One converted proxy outbound of the document, in document order. [xray] is null for sing-box ones (Hysteria2, WireGuard). */
    class Part(val tag: String, val xray: JSONObject?, val singBox: Profile?)

    fun has(o: JSONObject) = o.optJSONObject(KEY) != null

    private fun present(r: JSONObject, key: String): Boolean = r.has(key) && when (val v = r.opt(key)) {
        null, JSONObject.NULL -> false
        is String -> v.isNotBlank()
        is JSONArray -> v.length() > 0
        else -> true
    }
    private fun sha(s: String) = MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    /**
     * Null when the document has no usable provider routing (then the outbounds stay separate servers as before).
     * Main outbound: the target of the last catch-all rule (no destination matcher) if it names a proxy outbound,
     * else the outbound tagged "proxy", else the first proxy outbound.
     */
    fun merged(doc: JSONObject, remarks: String, parts: List<Part>, legacyXrayId: (JSONObject) -> String): Profile? {
        val routing = doc.optJSONObject("routing") ?: return null
        val rules = routing.optJSONArray("rules") ?: return null
        if (rules.length() == 0) return null
        val byTag = parts.associateBy { it.tag }
        val infra = (doc.optJSONArray("outbounds")?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } }.orEmpty())
            .mapNotNull { o -> infrastructure[o.optString("protocol").lowercase()]?.let { o.optString("tag") to it } }.toMap()
        fun target(r: JSONObject): String? {
            if (present(r, "balancerTag")) return null
            val t = r.optString("outboundTag")
            return when {
                t in byTag -> t
                t in infra -> infra[t]
                else -> null
            }
        }
        val list = (0 until rules.length()).mapNotNull { rules.optJSONObject(it) }
        val catchAll = list.lastOrNull { r -> matchers.none { present(r, it) } && !present(r, "inboundTag") && !present(r, "source") && target(r) in byTag }
        val main = catchAll?.let { target(it) } ?: parts.firstOrNull { it.tag == "proxy" }?.tag ?: parts.first().tag
        val mainPart = byTag.getValue(main)
        val mainOut = mainPart.xray ?: return null // a sing-box main outbound cannot carry Xray routing
        val kept = JSONArray()
        var routesElsewhere = false
        for (r in list) {
            if (present(r, "inboundTag") || present(r, "source")) continue // provider inbounds do not exist in Moth
            val to = target(r) ?: continue
            if (to in byTag && byTag.getValue(to).xray == null) continue // extra sing-box outbound: not supported inside the Xray config
            val clean = JSONObject().put("type", "field")
            matchers.forEach { k -> if (present(r, k)) clean.put(k, r.opt(k)) }
            clean.put("outboundTag", when { to == main -> "proxy"; to in byTag -> "moth-pr-" + parts.indexOf(byTag.getValue(to)); else -> to })
            if (to != main) routesElsewhere = true
            kept.put(clean)
        }
        if (!routesElsewhere) return null
        val extras = JSONArray()
        parts.forEachIndexed { i, p -> if (p.tag != main && p.xray != null) extras.put(JSONObject().put("outbound", JSONObject(p.xray.toString()).put("tag", "moth-pr-" + i))) }
        val legacy = JSONArray()
        parts.forEach { p -> if (p.xray != null) legacy.put(legacyXrayId(p.xray)) else p.singBox?.let { legacy.put(it.id) } }
        val pr = JSONObject().put("main", "moth-pr-" + parts.indexOf(mainPart)).put("extras", extras).put("rules", kept).put("legacy", legacy)
        routing.optString("domainStrategy").takeIf { it in setOf("AsIs", "IPIfNonMatch", "IPOnDemand") }?.let { pr.put("domainStrategy", it) }
        val stored = JSONObject(mainOut.toString()).put("tag", "proxy").put(KEY, pr)
        val stream = mainOut.optJSONObject("streamSettings")
        val network = stream?.optString("network")?.ifBlank { "tcp" } ?: "tcp"
        val security = stream?.optString("security")?.ifBlank { "none" } ?: "none"
        val protocol = mainOut.optString("protocol").lowercase().let { if (it == "shadowsocks") "ss" else it }
        val label = (protocol + " · " + network + " · " + security).replace("none", "plain").lowercase()
        return Profile(sha("provider-routing|" + legacyXrayId(mainOut)), remarks.ifBlank { "Xray" }.take(160), label, stored.toString(), "xray")
    }

    /** The profile with only its main outbound: provider routing off, and pings. */
    fun mainOnly(p: Profile): Profile {
        val o = runCatching { JSONObject(p.outbound) }.getOrNull() ?: return p
        if (!has(o)) return p
        o.remove(KEY)
        return p.copy(outbound = o.toString())
    }

    /** Selections that pointed at servers now merged into one provider-routing server move to that server. */
    fun remapSelection(book: SubscriptionBook): SubscriptionBook {
        val ids = book.profiles.map { it.id }.toHashSet()
        val map = HashMap<String, String>()
        book.profiles.forEach { p -> legacyIds(p).forEach { old -> if (old !in ids) map.putIfAbsent(old, p.id) } }
        if (map.isEmpty()) return book
        fun fix(id: String) = if (id in ids) id else map[id] ?: id
        return book.copy(selected = fix(book.selected), wifiSelected = fix(book.wifiSelected), mobileSelected = fix(book.mobileSelected))
    }

    /** Favorites of servers now merged into one provider-routing server move to that server. */
    fun remapFavorites(favorites: List<String>, book: SubscriptionBook): List<String> {
        val ids = book.profiles.map { it.id }.toHashSet()
        val map = HashMap<String, String>()
        book.profiles.forEach { p -> legacyIds(p).forEach { old -> if (old !in ids) map.putIfAbsent(old, p.id) } }
        if (map.isEmpty()) return favorites
        return favorites.map { if (it in ids) it else map[it] ?: it }.distinct()
    }

    fun legacyIds(p: Profile): List<String> = runCatching {
        val a = JSONObject(p.outbound).optJSONObject(KEY)?.optJSONArray("legacy") ?: return emptyList()
        (0 until a.length()).map { a.optString(it) }
    }.getOrDefault(emptyList())

    /** Adds the provider's outbounds and rules to a built Xray config: Moth's rules first, then the provider's; unmatched traffic goes to the main outbound. */
    fun apply(config: JSONObject, stored: JSONObject, protect: (JSONObject) -> JSONObject) {
        val pr = stored
        val outbounds = config.getJSONArray("outbounds")
        // The main outbound keeps its tag, so Moth's own rules that point to it still match; it stays first, so unmatched traffic uses it.
        val extras = pr.optJSONArray("extras") ?: JSONArray()
        for (i in 0 until extras.length()) extras.optJSONObject(i)?.optJSONObject("outbound")?.let { outbounds.put(protect(JSONObject(it.toString()))) }
        val rulesIn = pr.optJSONArray("rules") ?: JSONArray()
        fun tags() = (0 until outbounds.length()).map { outbounds.getJSONObject(it).optString("tag") }.toSet()
        fun wants(tag: String) = (0 until rulesIn.length()).any { rulesIn.optJSONObject(it)?.optString("outboundTag") == tag }
        if (wants("direct") && "direct" !in tags()) outbounds.put(JSONObject().put("tag", "direct").put("protocol", "freedom"))
        if (wants("block") && "block" !in tags()) outbounds.put(JSONObject().put("tag", "block").put("protocol", "blackhole"))
        val routing = config.optJSONObject("routing") ?: JSONObject().put("domainStrategy", "AsIs").put("rules", JSONArray())
        val rules = routing.optJSONArray("rules") ?: JSONArray()
        var domain = false
        for (i in 0 until rulesIn.length()) rulesIn.optJSONObject(i)?.let { r ->
            val c = JSONObject(r.toString())
            if (c.has("domain")) domain = true
            rules.put(c)
        }
        // Anything no rule matched goes to the first outbound, which is the main one.
        routing.put("rules", rules)
        pr.optString("domainStrategy").takeIf { it.isNotEmpty() && routing.optString("domainStrategy", "AsIs") == "AsIs" }?.let { routing.put("domainStrategy", it) }
        config.put("routing", routing)
        if (domain) config.optJSONArray("inbounds")?.optJSONObject(0)?.let { inbound ->
            if (!inbound.has("sniffing")) inbound.put("sniffing", JSONObject().put("enabled", true).put("destOverride", JSONArray(listOf("http", "tls", "quic"))).put("routeOnly", true))
        }
    }
}
