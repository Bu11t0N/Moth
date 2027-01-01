package org.mothvpn.android

import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import org.mothvpn.core.LatencyBand
import org.mothvpn.core.ProbeErrorKind
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.rememberCoroutineScope
import org.mothvpn.core.ClientSettings
import org.mothvpn.core.ServerOrder
import org.mothvpn.core.Favorites
import org.mothvpn.core.SubscriptionQuota
import org.mothvpn.core.TrafficFormat
import org.mothvpn.core.ServerGroups
import org.mothvpn.core.SubscriptionBook
import org.mothvpn.core.SubscriptionRecord
import org.mothvpn.core.SubscriptionSource

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable fun ServersScreen(saved: SavedSubscription?, book: SubscriptionBook?, settings: ClientSettings, network: AccessNetwork, busy: Boolean,
    add: () -> Unit, refresh: () -> Unit, refreshOne: (String) -> Unit, edit: (String, String, String) -> Unit, remove: (String) -> Unit, select: (String, String) -> Unit, probe: (String, List<String>) -> Unit,
    probeGroup: (String, List<String>) -> Unit = { _, _ -> }, cancel: () -> Unit, preferences: (ClientSettings) -> Unit,
    editServer: (String, String) -> Unit = { _, _ -> }, selecting: Boolean = false,
    refreshing: Set<String> = emptySet(), refreshingAll: Boolean = false, cancelRefresh: () -> Unit = {}) {
    // Probe results arrive in bursts; apply at most one update per 250 ms so the list does not recompose constantly.
    var results by remember { mutableStateOf(Diagnostics.results.value) }
    LaunchedEffect(Unit) { Diagnostics.results.collect { results = it; delay(250) } }
    val probing by Diagnostics.running.collectAsState()
    val tunnel by TunnelStatus.state.collectAsState()
    var kind by rememberSaveable { mutableStateOf(network.kind) }
    var search by rememberSaveable { mutableStateOf("") }
    var delete by remember { mutableStateOf<String?>(null) }
    var actionsFor by remember { mutableStateOf<String?>(null) }
    var editFor by remember { mutableStateOf<String?>(null) }
    var changesFor by remember { mutableStateOf<String?>(null) }
    var menuFor by remember { mutableStateOf<org.mothvpn.core.Profile?>(null) }
    var jsonFor by remember { mutableStateOf<org.mothvpn.core.Profile?>(null) }
    var shareFor by remember { mutableStateOf<org.mothvpn.core.Profile?>(null) }
    var filterSheet by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    // Collapsed subscription groups (and favorites), saved across restarts.
    var collapsed by remember { mutableStateOf(CollapsedGroups.load(context)) }
    // Opening / closing groups: rows unfold staggered from under the header (Modifier.unfold); a closing group keeps its rows until
    // they have folded back, then collapses (the content below then slides up).
    var unfolds by remember { mutableStateOf<Map<String, Unfold>>(emptyMap()) }
    val unfoldJobs = remember { HashMap<String, kotlinx.coroutines.Job>() }
    val unfoldScope = rememberCoroutineScope()
    val motion = animationsOn()
    fun saveCollapsed(next: Set<String>) { collapsed = next; CollapsedGroups.save(context, next) }
    fun toggleGroup(key: String, count: Int) {
        unfoldJobs.remove(key)?.cancel()
        val closing = unfolds[key]?.opening == false
        if (!motion) { unfolds = unfolds - key; saveCollapsed(if (key in collapsed) collapsed - key else collapsed + key); return }
        if (key in collapsed || closing) {
            // Open (also a tap while it was still folding back).
            val event = Unfold(opening = true); unfolds = unfolds + (key to event); if (key in collapsed) saveCollapsed(collapsed - key)
            unfoldJobs[key] = unfoldScope.launch { delay(org.mothvpn.core.GroupUnfold.total(count, true) + 50L); if (unfolds[key] == event) unfolds = unfolds - key }
        } else {
            val event = Unfold(opening = false); unfolds = unfolds + (key to event)
            unfoldJobs[key] = unfoldScope.launch { delay(org.mothvpn.core.GroupUnfold.total(count, false).toLong()); if (unfolds[key] == event) { saveCollapsed(collapsed + key); unfolds = unfolds - key } }
        }
    }
    val locked = busy || probing || tunnel in setOf(TunnelState.RUNNING, TunnelState.STARTING, TunnelState.STOPPING)
    // Updating, adding and deleting subscriptions work while connected (the running session keeps its server even if an update removed it).
    val refreshLocked = busy || probing || tunnel in setOf(TunnelState.STARTING, TunnelState.STOPPING)
    val activeId by TunnelStatus.activeProfile.collectAsState()
    // The subscription with the server in use cannot be deleted while connected (or blocked by the kill switch).
    fun inUse(sourceId: String) = tunnel in setOf(TunnelState.RUNNING, TunnelState.BLOCKED) && book?.inUse(sourceId, activeId) == true
    fun deleteLocked(sourceId: String) = refreshLocked || inUse(sourceId)
    // Check buttons stay tappable on the other network's page; a tap there shows a short notice at the top instead of checking.
    val canCheck = saved != null && !busy && !probing && tunnel !in setOf(TunnelState.STARTING, TunnelState.STOPPING)
    // Notices are shown by the app-wide host above the tabs (they survive a tab switch).
    val notices = LocalNotice.current
    fun show(text: String) = notices.show(text)
    fun checkOn(k: String, action: () -> Unit) {
        when {
            !network.available -> show(tr(R.string.nd_checks_no_network))
            k != network.kind -> show(tr(if (k == "mobile") R.string.check_needs_mobile else R.string.check_needs_wifi))
            else -> action()
        }
    }
    val profiles = saved?.profiles.orEmpty()
    // measurable: keyword filter + search, including servers hidden only by "hide unavailable" (those are still pinged).
    // visible: measurable minus failed servers, when that setting is on (they stay hidden until the next check, with no 15-minute timer).
    fun listed(k: String, forDisplay: Boolean) = profiles.filter { p ->
        val r = results["$k:${p.id}"]
        val hide = forDisplay && settings.hideUnavailable && r.unavailable()
        !hide && settings.filterShows(p, k) && (search.isBlank() || p.name.contains(search, true) || p.protocol.contains(search, true))
    }.let { ServerOrder.sort(it, settings.serverSort, { p -> p.name }) { p -> results["$k:${p.id}"]?.latencyMs } }.let { Favorites.first(it, settings.favorites) { p -> p.id } }
    val measurable = remember(profiles, results, settings.hideUnavailable, settings.wifiFilter, settings.mobileFilter, settings.serverSort, settings.favorites, search, kind) {
        listed(kind, forDisplay = false)
    }
    val visible = remember(profiles, results, settings.hideUnavailable, settings.wifiFilter, settings.mobileFilter, settings.serverSort, settings.favorites, search, kind) {
        listed(kind, forDisplay = true)
    }
    @Composable fun KindPage(k: String) {
        val measurableK = remember(profiles, results, settings.hideUnavailable, settings.wifiFilter, settings.mobileFilter, settings.serverSort, settings.favorites, search, k) {
            listed(k, forDisplay = false)
        }
        val visibleK = remember(profiles, results, settings.hideUnavailable, settings.wifiFilter, settings.mobileFilter, settings.serverSort, settings.favorites, search, k) {
            listed(k, forDisplay = true)
        }
        // Subscriptions that still have servers after the keyword filter and the search, even if "hide unavailable" hides all of them:
        // their headers stay, so the subscription can be checked again without turning the filter off.
        val keptK = remember(book, measurableK) { book?.sources.orEmpty().filter { src -> measurableK.any { it.id in src.profiles.map { p -> p.id } } }.map { it.id }.toSet() }
        if (visibleK.isEmpty() && (book == null || keptK.isEmpty())) Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            if (saved != null) Text(tr(R.string.msg_no_servers_found_59))
            if (saved == null) TextButton(enabled = !busy, onClick = add, modifier = Modifier.pressScale(enabled = !busy)) { Text(tr(R.string.msg_add_subscription_16)) }
            else TextButton(onClick = { search = ""; preferences(settings.copy(hideUnavailable = false)) }, modifier = Modifier.pressScale()) { Text(tr(R.string.msg_show_all_60)) }
        } else LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            // Rows fade in/out and the others slide to their new places (expand/collapse, re-sorting after a check, add, delete, filter,
            // favorites moving to the top); see listItemMotion. Nothing with "Remove animations".
            // Favorites first (from every subscription), then one section per subscription.
            val groups = ServerGroups.of(book ?: SubscriptionBook(emptyList()), visibleK, settings.favorites, keptK)
            groups.forEach { group ->
            val groupKey = group.sourceId ?: "favorites"
            // While searching, groups with matches open by themselves (the saved collapsed state returns when the query is cleared).
            val folded = book != null && groupKey in collapsed && search.isBlank()
            if (book != null) item(key = "header:$groupKey") { Box(Modifier.listItemMotion(this)) {
                val source = group.sourceId?.let(book::source)
                val checking = group.profiles.any { results["$k:${it.id}"]?.checking == true } ||
                    measurableK.any { results["$k:${it.id}"]?.checking == true && (if (group.sourceId == null) it.id in settings.favorites else it.id in source?.profiles.orEmpty().map { p -> p.id }) }
                // Check includes this group's servers hidden only by "hide unavailable"; the keyword filter and the search still apply.
                val ids = measurableK.filter { p -> if (group.sourceId == null) p.id in settings.favorites else p.id in source?.profiles.orEmpty().map { it.id } }.map { it.id }
                // Shown / total for this subscription (or the favorites), like the counter above the list.
                val ownerIds = if (group.sourceId == null) settings.favorites.toSet() else source?.profiles.orEmpty().map { it.id }.toSet()
                val shownTotal = visibleK.count { it.id in ownerIds } to (if (group.sourceId == null) profiles.count { it.id in ownerIds } else ownerIds.size)
                NewGroupHeader(source, shownTotal, folded || unfolds[groupKey]?.opening == false, checking, probing, updating = source != null && source.id in refreshing, canRefresh = source != null && !source.local && !refreshLocked, canCheck = canCheck && ids.isNotEmpty(),
                    toggle = { toggleGroup(groupKey, group.profiles.size) }, refresh = { source?.let { refreshOne(it.id) } }, check = { checkOn(k) { probeGroup(k, ids) } }, cancel = cancel,
                    actions = { if (source != null) actionsFor = source.id }, cancelRefresh = cancelRefresh)
            } }
            val unfoldEvent = unfolds[groupKey]
            if (!folded) itemsIndexed(group.profiles, key = { _, p -> p.id }) { index, p ->
                val chosen = p.id == saved?.selection(k)
                val r = results["$k:${p.id}"]?.takeUnless { it.cancelled || it.kind == ProbeErrorKind.CANCELLED } // cancelled checks show no indicator
                Surface(color = if (chosen) NewDesignRow.selectedColor() else NdTone.raised(),
                    border = NewDesignRow.selectedBorder(chosen),
                    shape = MaterialTheme.shapes.medium, modifier = Modifier.listItemMotion(this, fadeIn = unfoldEvent == null).unfold(unfoldEvent, index, group.profiles.size).pressScale().fillMaxWidth().heightIn(min = 64.dp).combinedClickable(onLongClick = { menuFor = p }) { if (!busy && tunnel != TunnelState.STOPPING) select(p.id, k) }
                        .semantics { contentDescription = p.name + if (chosen) tr(R.string.msg_selected_61) else "" }) {
                    Row(Modifier.padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (p.id in settings.favorites) CompositionLocalProvider(LocalContentColor provides (if (isSystemInDarkTheme()) Color(0xFFFF6B8A) else Color(0xFFD81B60))) {
                                    MothIcon("heart", Modifier.padding(end = 6.dp).size(16.dp).semantics { contentDescription = tr(R.string.fav_mark) })
                                }
                                Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
                            }
                            Text(serverSubtitle(p), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (p.description.isNotEmpty()) Text(p.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        val detailed = settings.detailedIcons
                        when {
                            r?.checking == true -> MothLoading(Modifier.padding(start = 10.dp), size = 24.dp) // only actively probed rows; queued rows show nothing
                            r?.latencyMs != null -> {
                                if (detailed && r.method == "TCP") DetailBadge(DetailIcon.TCP_OK, tr(R.string.msg_port_is_reachable_vpn_traffic_has_not_been_ch_65), "TCP")
                                PingDot(r.latencyMs, false, Modifier.padding(start = 10.dp))
                            }
                            r?.error != null -> if (detailed) {
                                val kind = r.kind ?: ProbeErrorKind.FAILED
                                val text = when (kind) {
                                    ProbeErrorKind.DNS_TIMEOUT, ProbeErrorKind.DNS_UNRESOLVED -> Diagnostics.kindText(ProbeErrorKind.DNS_TIMEOUT) + "\n" + Diagnostics.kindText(ProbeErrorKind.DNS_UNRESOLVED)
                                    else -> Diagnostics.kindText(kind)
                                }
                                DetailBadge(DetailIcon.of(kind), text, null)
                            } else PingDot(null, true, Modifier.padding(start = 12.dp))
                        }
                    }
                }
            }
            }
        }
    }
    // Large title (Telegram-style, LargeTitle.kt): at the top of the list the title and its buttons sit lower, within thumb reach;
    // scrolling the list shrinks the header back to the compact bar.
    val largeTitle = rememberLargeTitle()
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().nestedScroll(largeTitle.nestedScrollConnection).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Refresh and check live in each group header; the top bar has Add (+), update all subscriptions and check all servers on this page
        // (cancel while checks run) as direct buttons, no ⋮ menu.
        LargeTitleHeader(largeTitle, tr(R.string.msg_servers_27)) {
            // Adding works while connected; only during checks, a connect/disconnect or another operation the + dims and a tap explains why (top notice).
            IconButton(onClick = { if (refreshLocked) show(tr(R.string.sub_wait_notice)) else add() },
                modifier = Modifier.pressScale().then(Modifier.size(40.dp).graphicsLayer { alpha = if (refreshLocked) 0.45f else 1f }.semantics { contentDescription = tr(R.string.msg_add_subscription_16) })) {
                Icon(androidx.compose.material.icons.Icons.Rounded.Add, contentDescription = null)
            }
            val remote = book?.sources?.count { !it.local } ?: 0
            val updatingTop = refreshingAll || (remote == 1 && refreshing.isNotEmpty())
            if (saved != null && remote > 0) IconButton(onClick = { if (updatingTop) cancelRefresh() else if (refreshLocked) show(tr(R.string.sub_wait_notice)) else refresh() },
                modifier = Modifier.pressScale().then(Modifier.size(40.dp).graphicsLayer { alpha = if (refreshLocked && !updatingTop) 0.45f else 1f }
                    .semantics { contentDescription = if (updatingTop) tr(R.string.sub_cancel_update) else if (remote > 1) tr(R.string.sub_update_all) else tr(R.string.msg_update_subscription_48) })) {
                RefreshGlyph(updatingTop, 28.dp, cancellable = true)
            }
            if (saved != null) {
                if (probing) IconButton(onClick = { cancel() }, modifier = Modifier.pressScale().then(Modifier.size(40.dp).semantics { contentDescription = tr(R.string.msg_cancel_checks_49) })) {
                    Icon(androidx.compose.material.icons.Icons.Rounded.Close, contentDescription = null)
                } else IconButton(onClick = { checkOn(kind) { probe(kind, measurable.map { it.id }) } }, enabled = canCheck && measurable.isNotEmpty(),
                    modifier = Modifier.pressScale(enabled = canCheck && measurable.isNotEmpty()).then(Modifier.size(40.dp).semantics { contentDescription = tr(R.string.servers_check_all) })) {
                    Icon(androidx.compose.material.icons.Icons.Rounded.NetworkCheck, contentDescription = null)
                }
            }
        }
        val pager = rememberPagerState(initialPage = if (kind == "wifi") 0 else 1) { 2 }
        // A pill switch; the filled pill follows the pager while swiping between the Wi-Fi and mobile data pages.
        NdPillSwitch(listOf("Wi-Fi", tr(R.string.msg_mobile_data_21)), pager.currentPage + pager.currentPageOffsetFraction) { kind = if (it == 0) "wifi" else "mobile" }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${visible.size} / ${profiles.size}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            val pageFilter = settings.filterFor(kind).active // switched-on keywords only
            FilterChip(selected = pageFilter.isNotEmpty(), onClick = { filterSheet = true },
                label = { Text(if (pageFilter.isEmpty()) tr(R.string.nd_filter) else tr(R.string.nd_filter_active, pageFilter.size)) },
                leadingIcon = { Icon(androidx.compose.material.icons.Icons.Rounded.FilterList, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.pressScale().then(Modifier.padding(end = 8.dp)))
            FilterChip(selected = settings.hideUnavailable, onClick = { preferences(settings.copy(hideUnavailable = !settings.hideUnavailable)) }, label = { Text(tr(R.string.msg_hide_unavailable_56)) }, modifier = Modifier.pressScale())
        }
        OutlinedTextField(search, { search = it }, singleLine = true, placeholder = { Text(tr(R.string.msg_search_servers_57)) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp))
        // Switching servers, checking them and updating a subscription show no progress bar (updating: the moth on the refresh button) (the selection highlight and the per-server results are enough).
        if (busy && !selecting && !probing && refreshing.isEmpty() && !refreshingAll) LinearProgressIndicator(Modifier.fillMaxWidth())
        // Swipe between the Wi-Fi and mobile data pages; the pill switch follows the pager.
        run {
        LaunchedEffect(pager.currentPage) { kind = if (pager.currentPage == 0) "wifi" else "mobile" }
        LaunchedEffect(kind) { val i = if (kind == "wifi") 0 else 1; if (pager.currentPage != i) pager.animateScrollToPage(i) }
        // Fast snap: while a page is still settling the pager owns the touch and the list cannot scroll yet.
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.Top,
            flingBehavior = PagerDefaults.flingBehavior(pager, snapAnimationSpec = spring(stiffness = Spring.StiffnessHigh))) { KindPage(if (it == 0) "wifi" else "mobile") }
        }
    }
    if (filterSheet) ServerFilterSheet(settings, kind, preferences) { filterSheet = false }
    }
    jsonFor?.let { p -> ServerJsonEditor(p, cancel = { jsonFor = null }) { outbound -> jsonFor = null; editServer(p.id, outbound) } }
    menuFor?.let { p ->
        NdActionSheet(p.name, { menuFor = null }) {
            NdSheetItem(tr(R.string.server_share), androidx.compose.material.icons.Icons.Rounded.Share) { menuFor = null; shareFor = p }
            val favorite = p.id in settings.favorites
            NdSheetItem(tr(if (favorite) R.string.fav_remove else R.string.fav_add), if (favorite) androidx.compose.material.icons.Icons.Rounded.FavoriteBorder else androidx.compose.material.icons.Icons.Rounded.Favorite) { menuFor = null; preferences(settings.copy(favorites = Favorites.toggle(settings.favorites, p.id))) }
            if (settings.editServers) NdSheetItem(tr(R.string.edit_json), androidx.compose.material.icons.Icons.Rounded.Code, enabled = !busy) { menuFor = null; jsonFor = p }
        }
    }
    shareFor?.let { p -> ShareServerDialog(p) { shareFor = null } }
    actionsFor?.let { id -> book?.source(id) }?.let { source ->
        NdActionSheet(source.title(), { actionsFor = null }) {
            NdSheetItem(tr(R.string.sub_edit), androidx.compose.material.icons.Icons.Rounded.Edit, enabled = !busy) { actionsFor = null; editFor = source.id }
            if (!source.local && source.id in refreshing) NdSheetItem(tr(R.string.sub_cancel_update), androidx.compose.material.icons.Icons.Rounded.Close) { actionsFor = null; cancelRefresh() }
            else if (!source.local) NdSheetItem(tr(R.string.sub_update), androidx.compose.material.icons.Icons.Rounded.Refresh, enabled = !refreshLocked) { actionsFor = null; refreshOne(source.id) }
            // Developer option "Subscription changes": servers added, changed and removed by each update.
            if (!source.local && settings.changeHistory) NdSheetItem(tr(R.string.sub_changes), androidx.compose.material.icons.Icons.Rounded.History) { actionsFor = null; changesFor = source.id }
            // This subscription's servers the keyword filter and the search show, including those hidden only as unavailable.
            val ids = measurable.filter { it.id in source.profiles.map { p -> p.id }.toSet() }.map { it.id }
            NdSheetItem(tr(R.string.sub_check), androidx.compose.material.icons.Icons.Rounded.NetworkCheck, enabled = canCheck && ids.isNotEmpty()) { actionsFor = null; checkOn(kind) { probeGroup(kind, ids) } }
            // Dimmed but tappable when locked: the tap closes the sheet and explains why in the top notice.
            NdSheetItem(tr(R.string.sub_delete), androidx.compose.material.icons.Icons.Rounded.Delete, dimmed = deleteLocked(source.id)) {
                actionsFor = null
                when {
                    inUse(source.id) -> show(tr(R.string.sub_delete_in_use))
                    refreshLocked -> show(tr(R.string.sub_wait_notice))
                    else -> delete = source.id
                }
            }
        }
    }
    changesFor?.let { id -> book?.source(id) }?.let { source -> SubscriptionChangesSheet(source) { changesFor = null } }
    editFor?.let { id -> book?.source(id) }?.let { source ->
        var name by remember(source.id) { mutableStateOf(source.name.ifBlank { source.providerName }) }
        var link by remember(source.id) { mutableStateOf(if (source.local) "" else source.url) }
        val nameOk = org.mothvpn.core.SubscriptionSource.validName(name.trim())
        val linkOk = source.local || org.mothvpn.core.ImportInput.classify(link) is org.mothvpn.core.ImportInput.Kind.Subscription
        AlertDialog(onDismissRequest = { editFor = null }, title = { Text(tr(R.string.sub_edit_title)) }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { if (it.length <= org.mothvpn.core.SubscriptionSource.MAX_NAME) name = it.replace("\n", " ") }, label = { Text(tr(R.string.sub_name)) }, singleLine = true, isError = !nameOk, modifier = Modifier.fillMaxWidth())
                // Renaming works while connected (it only changes the label); a new link downloads the servers again, so it waits for a disconnect.
                if (!source.local) OutlinedTextField(link, { link = it }, enabled = !locked, label = { Text(tr(R.string.msg_subscription_link_30)) }, singleLine = true, isError = !linkOk,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri, autoCorrect = false), modifier = Modifier.fillMaxWidth())
                if (!source.local) {
                    val routingOn = settings.providerRouting(source.id)
                    Surface(shape = MaterialTheme.shapes.large, color = NdTone.raised(), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(tr(R.string.sub_provider_routing), style = MaterialTheme.typography.bodyLarge)
                                Text(tr(R.string.sub_provider_routing_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = routingOn, onCheckedChange = { on ->
                                preferences(settings.copy(providerRoutingOffSubs = if (on) settings.providerRoutingOffSubs - source.id else (settings.providerRoutingOffSubs + source.id).distinct()))
                            })
                        }
                    }
                }
            }
        }, confirmButton = { TextButton(enabled = nameOk && linkOk && !busy && (!locked || source.local || link.trim() == source.url), onClick = { editFor = null; edit(source.id, name, if (source.local || locked) source.url else link) }, modifier = Modifier.pressScale(enabled = nameOk && linkOk && !busy && (!locked || source.local || link.trim() == source.url))) { Text(tr(R.string.sub_save)) } },
            dismissButton = { TextButton(onClick = { editFor = null }, modifier = Modifier.pressScale()) { Text(tr(R.string.msg_cancel_32)) } })
    }
    delete?.let { id -> book?.source(id) }?.let { source ->
        AlertDialog(onDismissRequest = { delete = null }, title = { Text(tr(R.string.sub_delete_title, source.title())) },
            text = { Text(if ((book?.sources?.size ?: 0) > 1) tr(R.string.sub_delete_text) else tr(R.string.msg_the_subscription_link_will_need_to_be_added_a_68)) },
            confirmButton = { TextButton(enabled = !deleteLocked(source.id), onClick = { delete = null; remove(source.id) }, modifier = Modifier.pressScale(enabled = !deleteLocked(source.id))) { Text(tr(R.string.msg_remove_69)) } },
            dismissButton = { TextButton(onClick = { delete = null }, modifier = Modifier.pressScale()) { Text(tr(R.string.msg_cancel_32)) } })
    }
}

private enum class DetailIcon {
    TIMEOUT, DNS, PORT, TLS, FAILED, CANCELLED, TCP_OK, INFO;
    companion object {
        fun of(k: ProbeErrorKind) = when (k) {
            ProbeErrorKind.TIMEOUT -> TIMEOUT
            ProbeErrorKind.DNS_TIMEOUT, ProbeErrorKind.DNS_UNRESOLVED -> DNS
            ProbeErrorKind.PORT_CLOSED -> PORT
            ProbeErrorKind.TLS -> TLS
            ProbeErrorKind.FAILED -> FAILED
            ProbeErrorKind.CANCELLED -> CANCELLED
            ProbeErrorKind.UDP_PROTOCOL -> INFO
        }
    }
}

/** Small gray icon (optionally with a short label); a tap shows [text] in a popup. Only used when "Show detailed icons" is on. */
@Composable private fun DetailBadge(icon: DetailIcon, text: String, label: String?) {
    var open by remember { mutableStateOf(false) }
    val gray = Color.Gray.copy(alpha = if (icon == DetailIcon.CANCELLED) 0.55f else 1f)
    Row(Modifier.pressScale().padding(start = 12.dp).clickable { open = true }.semantics { contentDescription = text }, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(22.dp)) {
            val w = size.width; val h = size.height; val sw = 1.8.dp.toPx(); val st = Stroke(sw, cap = StrokeCap.Round)
            fun line(x: Float, y: Float, x2: Float, y2: Float) = drawLine(gray, Offset(w * x, h * y), Offset(w * x2, h * y2), sw, StrokeCap.Round)
            fun ring() = drawCircle(gray, w * .42f, Offset(w / 2, h / 2), style = st)
            when (icon) {
                DetailIcon.TIMEOUT -> { ring(); line(.5f, .25f, .5f, .5f); line(.5f, .5f, .68f, .62f) }
                DetailIcon.DNS -> { ring(); drawOval(gray, Offset(w * .32f, h * .08f), androidx.compose.ui.geometry.Size(w * .36f, h * .84f), style = st); line(.08f, .5f, .92f, .5f); line(.15f, .9f, .85f, .1f) }
                DetailIcon.PORT -> { ring(); line(.2f, .8f, .8f, .2f) }
                DetailIcon.TLS -> { drawRect(gray, Offset(w * .2f, h * .45f), androidx.compose.ui.geometry.Size(w * .6f, h * .45f), style = st); drawArc(gray, 180f, 180f, false, Offset(w * .3f, h * .12f), androidx.compose.ui.geometry.Size(w * .4f, h * .66f), style = st); line(.5f, .56f, .5f, .7f); drawCircle(gray, sw * .6f, Offset(w * .5f, h * .8f)) }
                DetailIcon.FAILED -> { ring(); line(.5f, .26f, .5f, .56f); drawCircle(gray, sw * .6f, Offset(w * .5f, h * .72f)) }
                DetailIcon.CANCELLED -> { ring(); line(.34f, .34f, .66f, .66f); line(.66f, .34f, .34f, .66f) }
                DetailIcon.TCP_OK -> { ring(); line(.3f, .52f, .45f, .67f); line(.45f, .67f, .72f, .35f) }
                DetailIcon.INFO -> { ring(); line(.5f, .45f, .5f, .74f); drawCircle(gray, sw * .6f, Offset(w * .5f, h * .28f)) }
            }
        }
        if (label != null) Text(label, style = MaterialTheme.typography.labelSmall, color = gray, modifier = Modifier.padding(start = 2.dp))
    }
    if (open) androidx.compose.ui.window.Popup(alignment = Alignment.BottomEnd, onDismissRequest = { open = false }) {
        Surface(shape = RoundedCornerShape(8.dp), tonalElevation = 6.dp, shadowElevation = 4.dp, modifier = Modifier.pressScale().clickable { open = false }) {
            Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).widthIn(max = 240.dp))
        }
    }
}

/** The refresh icon, or while that subscription is being updated the flapping moth (like a server check), without a progress strip. */
@Composable private fun RefreshGlyph(updating: Boolean, mothSize: androidx.compose.ui.unit.Dp, cancellable: Boolean = false) {
    // Crossfade places its children at the top start. Every state gets the same 32 dp square with centred content,
    // so the glyph stays in the middle of the button before, during and after the fade.
    androidx.compose.animation.Crossfade(updating, modifier = Modifier.size(32.dp), label = "refreshMoth") { on ->
        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
            if (on) {
                MothFlutter(size = mothSize, busy = true, tappable = false)
                // Like a running server check: the flapping moth, with a small cross saying a tap stops the update.
                if (cancellable) Icon(androidx.compose.material.icons.Icons.Rounded.Close, contentDescription = null, modifier = Modifier.align(Alignment.BottomEnd).size(12.dp))
            } else Icon(androidx.compose.material.icons.Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(24.dp))
        }
    }
}

/** Section title in the server list: a subscription (name, traffic and end date, actions button) or the favorites. */
@Composable private fun NewGroupHeader(source: SubscriptionSource?, count: Pair<Int, Int>, collapsed: Boolean, checking: Boolean, probing: Boolean, updating: Boolean, canRefresh: Boolean, canCheck: Boolean,
    toggle: () -> Unit, refresh: () -> Unit, check: () -> Unit, cancel: () -> Unit, actions: () -> Unit, cancelRefresh: () -> Unit = {}) {
    val title = source?.title() ?: tr(R.string.fav_group)
    val turn by androidx.compose.animation.core.animateFloatAsState(if (collapsed) -90f else 0f, label = "chevron")
    Surface(onClick = toggle, shape = MaterialTheme.shapes.large, color = NdTone.card(),
        modifier = Modifier.pressScale().then(Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 64.dp).semantics { contentDescription = tr(if (collapsed) R.string.group_expand else R.string.group_collapse) + ": " + title })) {
      Column {
        Row(Modifier.padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Icon(androidx.compose.material.icons.Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp).graphicsLayer { rotationZ = turn })
            }
            Column(Modifier.weight(1f).padding(start = 4.dp, end = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(tr(R.string.nd_group_servers_shown, count.first, count.second), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                if (source != null) CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                    SubscriptionQuotaLine(SubscriptionRecord(source.url, source.profiles, "", usedBytes = source.usedBytes, totalBytes = source.totalBytes, expires = source.expires))
                }
            }
            // While this subscription is being updated, its button stays tappable and stops the update (like a running server check).
            if (source != null && !source.local) IconButton(onClick = { if (updating) cancelRefresh() else refresh() }, enabled = updating || canRefresh, modifier = Modifier.pressScale(enabled = updating || canRefresh).then(Modifier.size(48.dp).semantics { contentDescription = tr(if (updating) R.string.sub_cancel_update else R.string.msg_update_subscription_48) })) {
                RefreshGlyph(updating, 28.dp, cancellable = true)
            }
            if (checking) IconButton(onClick = cancel, modifier = Modifier.pressScale().then(Modifier.size(48.dp).semantics { contentDescription = tr(R.string.msg_cancel_checks_49) })) {
                // The flapping moth says "checking"; the small cross in the corner says a tap stops it.
                Box(Modifier.size(32.dp)) {
                    MothFlutter(Modifier.align(Alignment.Center), size = 28.dp, busy = true, tappable = false)
                    Icon(androidx.compose.material.icons.Icons.Rounded.Close, contentDescription = null, modifier = Modifier.align(Alignment.BottomEnd).size(12.dp))
                }
            } else IconButton(onClick = check, enabled = canCheck && !probing, modifier = Modifier.pressScale(enabled = canCheck && !probing).then(Modifier.size(48.dp).semantics { contentDescription = tr(R.string.msg_check_servers_50) })) {
                Icon(androidx.compose.material.icons.Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(24.dp))
            }
            if (source != null) IconButton(onClick = actions, modifier = Modifier.pressScale().then(Modifier.size(48.dp).semantics { contentDescription = tr(R.string.sub_actions) })) {
                Icon(androidx.compose.material.icons.Icons.Rounded.MoreVert, contentDescription = null, modifier = Modifier.size(24.dp))
            }
        }
        // The provider's description of the subscription: a gray section of the same header card.
        val description = source?.links?.shownDescription.orEmpty()
        if (description.isNotEmpty()) {
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(start = 52.dp, end = 16.dp, top = 8.dp, bottom = 12.dp))
        }
      }
    }
}

/** Traffic left and expiry date from the provider's subscription-userinfo header, when it sent them. */
@Composable fun SubscriptionQuotaLine(saved: org.mothvpn.core.SubscriptionRecord) {
    val left = SubscriptionQuota.remaining(saved.usedBytes, saved.totalBytes)
    val expiry = SubscriptionQuota.expiry(saved.expires)
    if (left == null && expiry == null) return
    val locale = AppLanguage.context().resources.configuration.locales[0]
    val units = tr(R.string.notif_units).split("|")
    val parts = listOfNotNull(
        left?.let { tr(R.string.sub_left, TrafficFormat.bytes(it, units, locale), TrafficFormat.bytes(saved.totalBytes, units, locale)) },
        expiry?.let { tr(R.string.sub_expires, java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM, locale).format(java.util.Date(it * 1000))) })
    Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
}

/** Keys of the collapsed groups in the server list (subscription ids, "favorites"); kept in app preferences. */
object CollapsedGroups {
    private const val FILE = "server_list"; private const val KEY = "collapsed_groups"
    fun load(context: android.content.Context): Set<String> = runCatching { context.getSharedPreferences(FILE, 0).getStringSet(KEY, emptySet())!!.toSet() }.getOrDefault(emptySet())
    fun save(context: android.content.Context, keys: Set<String>) { runCatching { context.getSharedPreferences(FILE, 0).edit().putStringSet(KEY, keys).apply() } }
}
