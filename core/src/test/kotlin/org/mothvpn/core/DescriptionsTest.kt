package org.mothvpn.core

import org.json.JSONObject
import java.util.Base64
import kotlin.test.*

class DescriptionsTest {
    private fun b64(s: String) = Base64.getEncoder().encodeToString(s.toByteArray(Charsets.UTF_8))
    private val vless = "vless://11111111-1111-4111-8111-111111111111@example.com:443?type=tcp&security=tls"
    private val caption = "Для видео 🎬"

    @Test fun shareLinksKeepNameAndStableId() {
        val plain = Subscriptions.parseLink("$vless#First")
        val d = Subscriptions.parseLink("$vless#First?serverDescription=${b64(caption)}")
        assertEquals("First", d.name)
        assertEquals(caption, d.description)
        assertEquals(plain.id, d.id)
        assertEquals("$vless#First", d.link)

        val noName = Subscriptions.parseLink("$vless?serverDescription=${b64(caption)}")
        assertEquals(caption, noName.description)

        val trojan = Subscriptions.parse("trojan://secret@example.com:443?security=tls#Second?serverDescription=${b64("Fast")}").profiles.single()
        assertEquals("Second", trojan.name); assertEquals("Fast", trojan.description)
        val hy = Subscriptions.parseLink("hysteria2://secret@example.com:443#Third?serverDescription=${Base64.getUrlEncoder().withoutPadding().encodeToString(caption.toByteArray())}")
        assertEquals(caption, hy.description)
        assertEquals("Plain text", Subscriptions.parseLink("$vless#First?serverDescription=Plain%20text").description)

        val query = Subscriptions.parseLink("$vless&serverDescription=${b64("Video")}#First")
        assertEquals("Video", query.description); assertEquals(plain.id, query.id)
    }

    @Test fun vmessAndStructuredFormats() {
        val v = JSONObject().put("add", "example.com").put("port", "443").put("id", "11111111-1111-4111-8111-111111111111").put("net", "tcp").put("ps", "V")
            .put("serverDescription", caption)
        assertEquals(caption, Subscriptions.parseLink("vmess://" + b64(v.toString())).description)
        v.remove("serverDescription")
        assertEquals(caption, Subscriptions.parseLink("vmess://" + b64(v.toString()) + "?serverDescription=" + b64(caption)).description)

        val x = XrayJsonFixtures.config("X", XrayJsonFixtures.tcpReality()).put("meta", JSONObject().put("serverDescription", caption))
        assertEquals(caption, Subscriptions.parse(x.toString()).profiles.single().description)
        val group = XrayJsonFixtures.config("G", XrayJsonFixtures.tcpReality("proxy"), XrayJsonFixtures.grpcReality("proxy-2"), balancer = true)
            .put("meta", JSONObject().put("serverDescription", "Auto"))
        assertEquals("Auto", Subscriptions.parse(group.toString()).profiles.single().description)

        val clash = "proxies:\n  - name: C\n    type: trojan\n    server: example.com\n    port: 443\n    password: secret\n    serverDescription: YouTube\n"
        assertEquals("YouTube", Subscriptions.parse(clash).profiles.single().description)

        val sb = """{"outbounds":[{"type":"trojan","tag":"S","server":"example.com","server_port":443,"password":"secret","tls":{"enabled":true},"description":"Games"}]}"""
        assertEquals("Games", Subscriptions.parse(sb).profiles.single().description)
    }

    @Test fun persistenceAndOldSavedLinks() {
        val p = XrayJsonFixtures.config("X", XrayJsonFixtures.tcpReality()).put("meta", JSONObject().put("serverDescription", caption))
        val profile = Subscriptions.parse(p.toString()).profiles.single()
        val saved = SubscriptionRecord("https://example.com/sub", listOf(profile), profile.id).json()
        assertEquals(caption, SubscriptionRecord.from(saved).profiles.single().description)
        val old = saved.getJSONArray("profiles").getJSONObject(0)
        old.remove("description"); old.put("link", "$vless#First?serverDescription=${b64(caption)}")
        assertEquals(caption, SubscriptionRecord.from(saved).profiles.single().description)
    }

    @Test fun subscriptionDescriptions() {
        val h = ProviderLinks.parse({ if (it == "profile-description") "base64:" + b64(caption) else if (it == "announce") "News" else null })
        assertEquals(caption, h.description)
        assertEquals("" + caption + "\nNews", h.shownDescription)
        assertEquals(h, ProviderLinks.from(h.json()))
        assertEquals("Body text", ProviderLinks.parse({ null }, "#profile-description: Body text\n$vless").description)
        assertEquals("News", ProviderLinks.parse({ null }, "#announce: News\n$vless").shownDescription)
        assertEquals("Welcome", ProviderLinks.parse({ if (it == "profile-title") "base64:" + b64("Name\nWelcome") else null }).description)
    }
}
