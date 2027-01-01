package org.mothvpn.core

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/** An in-flight refresh must not recreate a deleted subscription or overwrite an edited link. */
class StaleSubscriptionRefresh : IllegalStateException("Subscription changed while downloading")

/** One subscription (or the local list of servers added from links): its own link, name, servers and provider info. */
data class SubscriptionSource(val id: String, val name: String, val url: String, val profiles: List<Profile>,
    val providerName: String = "", val expires: Long = 0, val usedBytes: Long = 0, val totalBytes: Long = 0, val updatedAt: Long = 0,
    /** Support / web page / news links from the provider's headers (never logged). */
    val links: ProviderLinks = ProviderLinks(),
    /** Last time provider content changed (servers, expiry, traffic total, name or announcement); not used traffic. */
    val changedAt: Long = 0) {
    val local get() = url == SubscriptionRecord.LOCAL_URL
    /** Name to show: the user's name, else the provider's profile-title, else the host of the link. */
    fun title(): String = name.ifBlank { providerName }.ifBlank { runCatching { java.net.URI(url).host }.getOrNull().orEmpty() }
    /** Whether provider content changed compared to [previous], ignoring used traffic and the user's own name for the subscription. */
    fun contentChanged(previous: SubscriptionSource?): Boolean {
        if (previous == null) return true
        return profiles.map { it.id to it.outbound } != previous.profiles.map { it.id to it.outbound } ||
            expires != previous.expires || totalBytes != previous.totalBytes ||
            providerName != previous.providerName || links.announceText != previous.links.announceText
    }
    /** Copy with [updatedAt] = [now] and [changedAt] only advanced when provider content changed. */
    fun withRefreshTimes(previous: SubscriptionSource?, now: Long): SubscriptionSource {
        val at = if (contentChanged(previous)) now else previous!!.changedAt.takeIf { it > 0 } ?: previous.updatedAt
        return copy(updatedAt = now, changedAt = at)
    }
    fun json(): JSONObject = SubscriptionRecord(url, profiles, "", providerName = providerName, expires = expires, usedBytes = usedBytes,
        totalBytes = totalBytes, updatedAt = updatedAt).json().put("id", id).put("name", name).apply {
            remove("selected"); remove("wifiSelected"); remove("mobileSelected")
            if (links.stored) put("providerLinks", links.json())
            if (changedAt > 0) put("changedAt", changedAt)
        }
    companion object {
        const val LOCAL_ID = "local"
        fun from(j: JSONObject): SubscriptionSource {
            val r = SubscriptionRecord.from(JSONObject(j.toString()).put("selected", ""))
            val links = if (r.local) ProviderLinks() else ProviderLinks.from(j.optJSONObject("providerLinks"))
            val changedAt = if (j.has("changedAt")) j.optLong("changedAt") else r.updatedAt
            return SubscriptionSource(j.getString("id"), j.optString("name", ""), r.url, r.profiles, r.providerName, r.expires, r.usedBytes, r.totalBytes, r.updatedAt,
                links, changedAt)
        }
        fun newId(url: String, now: Long): String = MessageDigest.getInstance("SHA-256").digest("$url|$now|${System.nanoTime()}".toByteArray())
            .joinToString("") { "%02x".format(it) }.take(16)
        const val MAX_NAME = 80
        fun validName(name: String) = name.length <= MAX_NAME && name.none { it.isISOControl() }
    }
}

/**
 * All saved subscriptions plus the selected server (shared, per network). Servers of all subscriptions form one list;
 * a server id found in several subscriptions belongs to the first one.
 * Stored as JSON with "version": 2 and "sources"; the flattened [record] fields are kept at the top level as well so an
 * older app version still finds its single-subscription format.
 */
data class SubscriptionBook(val sources: List<SubscriptionSource>, val selected: String = "", val wifiSelected: String = selected, val mobileSelected: String = selected) {
    val profiles: List<Profile> get() = sources.flatMap { it.profiles }.distinctBy { it.id }
    fun source(id: String) = sources.firstOrNull { it.id == id }
    /** Resolve under the store's update lock, after downloading. Only a new import may create an entry. */
    fun refreshTarget(sourceId: String?, url: String, expectedUrl: String = url): SubscriptionSource? {
        if (sourceId == null) return sources.firstOrNull { !it.local && it.url == url }
        return source(sourceId)?.takeIf { !it.local && it.url == expectedUrl } ?: throw StaleSubscriptionRefresh()
    }
    /** The subscription a server belongs to (the first one that contains it). */
    fun sourceOf(profileId: String) = sources.firstOrNull { s -> s.profiles.any { it.id == profileId } }
    /** True when [sourceId] contains the server the VPN is using now ([activeId], empty when not connected): it cannot be deleted then. */
    fun inUse(sourceId: String, activeId: String): Boolean = activeId.isNotEmpty() && source(sourceId)?.profiles?.any { it.id == activeId } == true
    /** Selection fixed up so that each choice points at an existing server. */
    fun normalized(): SubscriptionBook {
        val ids = profiles.map { it.id }.toHashSet()
        val first = profiles.firstOrNull()?.id.orEmpty()
        val sel = selected.takeIf { it in ids } ?: first
        return copy(selected = sel, wifiSelected = wifiSelected.takeIf { it in ids } ?: sel, mobileSelected = mobileSelected.takeIf { it in ids } ?: sel)
    }
    /** The flattened single-list view used by the tunnel, the tile and the selection code; null when there are no servers. */
    fun record(): SubscriptionRecord? {
        val all = profiles
        if (all.isEmpty()) return null
        val n = normalized()
        val only = sources.singleOrNull()
        return SubscriptionRecord(only?.url ?: "", all, n.selected, n.wifiSelected, n.mobileSelected,
            only?.providerName.orEmpty(), only?.expires ?: 0, only?.usedBytes ?: 0, only?.totalBytes ?: 0, sources.maxOfOrNull { it.updatedAt } ?: 0)
    }
    /** Adds [source] or replaces the one with the same id (keeping its position). */
    fun upsert(source: SubscriptionSource): SubscriptionBook {
        val i = sources.indexOfFirst { it.id == source.id }
        val next = if (i < 0) sources + source else sources.toMutableList().apply { set(i, source) }
        return ProviderRouting.remapSelection(copy(sources = next)).normalized()
    }
    fun remove(id: String): SubscriptionBook = copy(sources = sources.filter { it.id != id }).normalized()
    fun rename(id: String, name: String): SubscriptionBook = copy(sources = sources.map { if (it.id == id) it.copy(name = name.trim()) else it })
    fun withSelection(record: SubscriptionRecord): SubscriptionBook = copy(selected = record.selected, wifiSelected = record.wifiSelected, mobileSelected = record.mobileSelected).normalized()
    fun json(): JSONObject = (record()?.json() ?: JSONObject()).put("version", 2)
        .put("selected", selected).put("wifiSelected", wifiSelected).put("mobileSelected", mobileSelected)
        .put("sources", JSONArray().apply { sources.forEach { put(it.json()) } })
    companion object {
        const val MIGRATED_ID = "main"
        /** Reads both formats: version 2 ("sources") and the single subscription saved by 0.5.1 and earlier. */
        fun from(j: JSONObject): SubscriptionBook {
            val list = j.optJSONArray("sources") ?: return migrate(SubscriptionRecord.from(j))
            val sources = (0 until list.length()).map { SubscriptionSource.from(list.getJSONObject(it)) }.distinctBy { it.id }
            val sel = j.optString("selected", "")
            return SubscriptionBook(sources, sel, j.optString("wifiSelected", sel), j.optString("mobileSelected", sel)).normalized()
        }
        /** The old single subscription becomes the first entry; servers, selections and provider info are kept. */
        fun migrate(old: SubscriptionRecord): SubscriptionBook {
            val id = if (old.local) SubscriptionSource.LOCAL_ID else MIGRATED_ID
            val name = if (old.local) old.providerName else ""
            return SubscriptionBook(listOf(SubscriptionSource(id, name, old.url, old.profiles, if (old.local) "" else old.providerName,
                old.expires, old.usedBytes, old.totalBytes, old.updatedAt, changedAt = old.updatedAt)), old.selected, old.wifiSelected, old.mobileSelected).normalized()
        }
    }
}

/** Server list sections: favorites first (across all subscriptions), then one group per subscription in the saved order. */
object ServerGroups {
    data class Group(val sourceId: String?, val profiles: List<Profile>)
    /**
     * [keep]: subscription ids that stay listed even with no visible server (all of their servers are hidden as unavailable),
     * so the subscription can still be checked again. Favorites are not kept this way.
     */
    fun of(book: SubscriptionBook, ordered: List<Profile>, favorites: Collection<String>, keep: Set<String> = emptySet()): List<Group> {
        val fav = favorites.toHashSet()
        val shown = ordered.mapTo(HashSet()) { it.id }
        val owner = HashMap<String, String>()
        book.sources.forEach { s -> s.profiles.forEach { owner.putIfAbsent(it.id, s.id) } }
        val out = mutableListOf<Group>()
        ordered.filter { it.id in fav }.takeIf { it.isNotEmpty() }?.let { out += Group(null, it) }
        val rest = ordered.filter { it.id !in fav }
        book.sources.forEach { s ->
            val own = rest.filter { owner[it.id] == s.id }
            // Kept only when none of its servers is visible, not even one shown in the favorites group.
            if (own.isNotEmpty() || (s.id in keep && s.profiles.none { it.id in shown })) out += Group(s.id, own)
        }
        return out
    }
}
