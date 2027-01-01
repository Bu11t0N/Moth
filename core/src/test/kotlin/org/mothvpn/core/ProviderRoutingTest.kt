package org.mothvpn.core

import org.json.JSONArray
import org.json.JSONObject
import kotlin.test.*
import org.mothvpn.core.XrayJsonFixtures as F

class ProviderRoutingTest {
    private fun rule(tag: String, vararg pairs: Pair<String, Any>) = JSONObject().put("type", "field").put("outboundTag", tag).apply { pairs.forEach { put(it.first, it.second) } }
    private fun doc(vararg rules: JSONObject, proxies: List<JSONObject> = listOf(F.tcpReality("proxy", "a.example.com"), F.grpcReality("proxy-2"), F.ws("proxy-3"))): JSONObject {
        val d = F.config("Provider plan", *proxies.toTypedArray())
        d.put("routing", JSONObject().put("domainStrategy", "IPIfNonMatch").put("rules", JSONArray().apply { rules.forEach { put(it) } }))
        return d
    }
    private fun parse(d: JSONObject) = Subscriptions.parse(d.toString())
    private fun tags(c: JSONObject) = c.getJSONArray("outbounds").let { a -> (0 until a.length()).map { a.getJSONObject(it).getString("tag") } }
    private fun rules(c: JSONObject) = c.getJSONObject("routing").getJSONArray("rules").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }

    @Test fun severalOutboundsWithRoutingBecomeOneServerNamedByRemarks() {
        val r = parse(doc(
            rule("proxy-2", "domain" to JSONArray(listOf("domain:video.example.com"))),
            rule("direct", "domain" to JSONArray(listOf("domain:bank.example.com"))),
            rule("block", "domain" to JSONArray(listOf("geosite:category-ads-all"))),
            rule("proxy")))
        assertEquals(1, r.profiles.size)
        val p = r.profiles[0]
        assertEquals("Provider plan", p.name)
        assertEquals("xray", p.engine)
        assertTrue(p.protocol.startsWith("vless"))
        val stored = JSONObject(p.outbound)
        assertEquals("proxy", stored.getString("tag"))
        assertTrue(ProviderRouting.has(stored))
        assertEquals(2, stored.getJSONObject(ProviderRouting.KEY).getJSONArray("extras").length())
    }

    @Test fun builtConfigKeepsMothRulesFirstThenProviderRulesAndDefaultsToMain() {
        val p = parse(doc(
            rule("proxy-2", "domain" to JSONArray(listOf("domain:video.example.com"))),
            rule("direct", "domain" to JSONArray(listOf("domain:bank.example.com"))),
            rule("block", "domain" to JSONArray(listOf("geosite:category-ads-all"))),
            rule("proxy-3", "inboundTag" to JSONArray(listOf("socks"))),
            rule("missing-tag", "domain" to JSONArray(listOf("domain:x.example.com"))),
            rule("proxy"))).profiles[0]
        val user = ClientSettings(routingRules = listOf(RoutingRule("domain", "mine.example.com", "block")))
        val c = JSONObject(LocalProxyConfig.xray(p, 1080, "u", "p", user, bridge = true))
        assertEquals(listOf("proxy", "direct", "block", "moth-pr-1", "moth-pr-2"), tags(c))
        val rs = rules(c)
        assertEquals("block", rs[0].getString("outboundTag"))
        assertTrue(rs[0].toString().contains("mine.example.com"))
        assertEquals(listOf("moth-pr-1", "direct", "block", "proxy"), rs.drop(1).map { it.getString("outboundTag") })
        assertTrue(rs.none { it.toString().contains("socks") || it.toString().contains("missing-tag") })
        assertEquals("IPIfNonMatch", c.getJSONObject("routing").getString("domainStrategy"))
        assertTrue(c.getJSONArray("inbounds").getJSONObject(0).getJSONObject("sniffing").getBoolean("enabled"))
        assertFalse(c.toString().contains(ProviderRouting.KEY))
    }

    @Test fun providerRoutingOffAndPingsUseOnlyTheMainOutbound() {
        val p = parse(doc(rule("direct", "domain" to JSONArray(listOf("domain:bank.example.com"))), rule("proxy-2"))).profiles[0]
        // Last catch-all rule points to proxy-2, so proxy-2 is the main outbound.
        assertTrue(p.protocol.contains("grpc"))
        val off = JSONObject(LocalProxyConfig.xray(p, 1080, "u", "p", ClientSettings(), bridge = true, providerRouting = false))
        assertEquals(listOf("proxy"), tags(off))
        assertFalse(off.has("routing"))
        val ping = JSONObject(LocalProxyConfig.xray(ProviderRouting.mainOnly(p), 1080, "u", "p", ClientSettings()))
        assertEquals(listOf("proxy"), tags(ping))
        assertFalse(ping.has("routing"))
    }

    @Test fun severalOutboundsWithoutRoutingStaySeparate() {
        val d = F.config("Split", F.tcpReality("proxy", "a.example.com"), F.grpcReality("proxy-2"))
        d.remove("routing")
        val r = parse(d)
        assertEquals(listOf("Split · proxy", "Split · proxy-2"), r.profiles.map { it.name })
    }

    @Test fun balancerDocumentsKeepBalancerHandling() {
        val r = Subscriptions.parse(F.balancerDocument())
        assertEquals(1, r.profiles.size)
        assertTrue(JSONObject(r.profiles[0].outbound).optBoolean("group"))
    }

    @Test fun selectionAndFavoritesMoveToTheMergedServer() {
        val split = F.config("Provider plan", F.tcpReality("proxy", "a.example.com"), F.grpcReality("proxy-2")).also { it.remove("routing") }
        val old = parse(split).profiles
        assertEquals(2, old.size)
        val merged = parse(doc(rule("proxy-2", "domain" to JSONArray(listOf("domain:video.example.com"))), rule("proxy"))).profiles
        assertEquals(1, merged.size)
        val legacy = ProviderRouting.legacyIds(merged[0])
        assertTrue(old.all { it.id in legacy }, "legacy " + legacy + " old " + old.map { it.id })
        val book = SubscriptionBook(listOf(SubscriptionSource("s1", "", "https://example.com/s", old)), old[1].id, old[1].id, old[0].id)
            .upsert(SubscriptionSource("s1", "", "https://example.com/s", merged))
        assertEquals(merged[0].id, book.selected)
        assertEquals(merged[0].id, book.wifiSelected)
        assertEquals(merged[0].id, book.mobileSelected)
        assertEquals(listOf(merged[0].id), ProviderRouting.remapFavorites(old.map { it.id }, book))
    }

    @Test fun providerRoutingSettingRoundTripsAndDefaultsOn() {
        val s = ClientSettings()
        assertTrue(s.providerRouting("s1"))
        val off = s.copy(providerRoutingOffSubs = listOf("s1"))
        assertFalse(off.providerRouting("s1")); assertTrue(off.providerRouting("s2"))
        assertEquals(off.providerRoutingOffSubs, ClientSettings.from(off.json()).providerRoutingOffSubs)
        assertTrue(s.needsReconnect(off))
    }
}
