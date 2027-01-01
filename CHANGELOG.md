# Changelog

Moth versions, newest first. Russian version: [CHANGELOG.ru.md](CHANGELOG.ru.md).

## 1.0.5-beta.3

### Changes

- New: Xray JSON configs with several servers and the provider's routing rules are now one server that keeps those rules.
- New: "Provider routing" in a subscription's settings turns those rules off; on by default.
- The subscription description is now part of the subscription card.
- The version card on the Updates page no longer shifts when an update check starts or ends.

## 1.0.5-beta.2

### Changes

- The subscription update button no longer moves when tapped.
- New: the Servers tab shows the provider's description of each subscription under its header.
- New: servers show the description sent by the provider.

## 1.0.5-beta.1

### Changes

- With the VPN on, apps now see the real network: on Wi-Fi there is no more warning about mobile or limited data, and on mobile data it stays.
- If no server of a subscription answered and Hide unavailable is on, the subscription stays on the Servers tab, so it can be checked again.
- New: each subscription on the Servers tab shows how many of its servers are shown out of all of them.
- A subscription update can be stopped by tapping its update button again, like a server check.
- With no network and the kill switch on, the moth on Home shows that the VPN is on.

## 1.0.4

Released 2026-11-23.

### Changes

- New: the subscription card shows when the subscription last changed, and Updated, Changed and Active until (formerly Subscription until) show the time too when it is known. The Servers tab still shows only the date.
- New: Settings → For developers → Subscription changes adds Changes to a subscription's menu on the Servers tab: which servers each update added, changed and removed, and what exactly changed.
- New: server filter keywords can be switched off and on with a checkbox, without deleting them.
- On the Updates page the version card shows both the installed and the new version, with what is happening under its name. Check for updates turns into Cancel while a check runs.
- The Updates page never scrolls, and its moth is large and never cut off; on a short screen it gets smaller or is hidden.
- The server list on Home hides unavailable servers when Hide unavailable is on in the Servers tab, and says so.
- The provider's logo is in colour and is shown even when the provider sends no link to it: from Telegram or its website.
- Telegram links have Telegram's own paper-plane icon.
- After a manual subscription update, the next automatic one comes about one interval later.
- Combined emoji in the provider's announcement stay one icon.
- Split tunneling has one Show system apps checkbox instead of two.
- The proxy for other devices no longer repeats the port under the port field.
- On devices with a small screen the app stays in portrait; on tablets it can rotate.
- After the VPN is turned on, the internet check shows one caption instead of flashing two different ones.

## 1.0.3

Released 2026-11-13.

### Changes

- While the split-tunneling app list loads, a moth is shown, as on Home and in the changelog.
- Unavailable servers stay hidden until you check again, not for 15 minutes, and they are still measured so they can come back.
- The hint under the server filter is gone.
- The traffic warning is a switch, with a 75–95% slider when it is on.
- Sending HWID to the provider, the active-tunnel check, the proxy for other devices, large titles, and the theme with AMOLED are each one card: turning the switch off hides what belongs to it, and the parts are separated by lines.
- Recently closed connections are those closed in the last 3 minutes.
- Cancelling a server check stops at once and keeps the previous ping, instead of a grey dash.
- The battery optimization status is shown in full, without cutting the text off.

## 1.0.2

Released 2026-11-11.

### Changes

- New: tap a connection to see everything known about it: app, who opened it, site and address, protocol, server, rule, open and close times, and traffic each way.
- New: routing rules can have a name, shown in connection details together with what the rule does.
- Sites and protocols are shown for every connection.
- Simpler rule editor: name, domain or IP, and where to send it. Import and export are in the ⋮ menu.
- Connection groups open and close smoothly, and closing a group also closes everything inside it.
- Closed connections show a short time, e.g. "closed 1m ago".
- Shorter captions on the settings buttons, so they always fit.
- In split tunneling, the app search hides together with the options when you scroll down.
- The loading moth in the changelog is the same size as on Home.

## 1.0.1

Released 2026-11-08.

### Changes

- The VPN starts even without a network and reconnects when it returns.
- New: each subscription can be set to update only through the VPN.
- Simpler choice of which subscriptions get device data: just tick them.
- The server list is always compact.
- Clearer proxy for other devices: each address in its own block with a hint, and short setup steps.
- App traffic shows only what went through the VPN.
- The moth on the Updates screen is the same size as on Home.
- Texts say "device" instead of "phone", so they fit tablets too.

## 1.0.0

Released 2026-11-02.

### Changes

- New first-run screen: a short swipeable tour (connecting, auto-select, split tunneling), one page with the permissions Moth needs and how to keep it from being closed (including HyperOS/MIUI tips), then your subscription link — paste it or scan a QR code. Everything can be skipped.
- Share the VPN with other devices: turn on "Proxy for other devices" (Settings → Connection) and a laptop, TV or another phone on this phone's hotspot or Wi-Fi can use the VPN (HTTP and SOCKS5 on one port). Each address is labeled with its network.
- AmneziaWG servers: wireguard:// links with AmneziaWG settings, .conf files and Amnezia vpn:// keys. Junk packets (Jc, Jmin, Jmax) and I1–I5 are supported; servers that need S1–S4 or custom H1–H4 are not yet.
- Split tunneling moved to the main Settings page under Routing, with two mode cards instead of a dialog and a new "Elevated privileges" option that lists every app.
- Redesigned Updates page: a large moth that keeps one size, one version row that shows the found update, and errors shown in full at the top.
- An available update is marked with a dot on the Settings tab and on the Updates icon.
- Loading indicators are now a flapping moth, and no more progress bars at the top of Servers.
- Device data can be sent to all subscriptions or only to the ones you pick.
- HTTPS check URL: Google, Cloudflare and Apple buttons fill in a ready address.
- The Connections page shows app traffic again, and the VPN notification no longer jumps around.
- Smaller tweaks: softer notices in the theme colours, calmer chart colours, clearer UDP noise explanation, fewer unneeded hints, and the tunnel check timeout is hidden while the check is off.

## 0.8.0

Released 2026-10-29.

### Changes

- Settings redesigned: three groups (General, Data, App), every setting on its own card, and longer explanations behind a small info icon. No settings were removed.
- Large titles on Settings and Servers, so buttons are easier to reach on tall phones. You can turn them off or change their height in Interface.
- New Battery page: how much battery Moth uses and whether Android's battery optimisation is on for it.
- New App data usage page: how much data each app used over Wi-Fi and mobile data.
- New Connections page: live connections through the VPN, grouped by app, with one-tap closing and a list of recently closed ones.
- Redesigned Updates page, with the main button fixed at the bottom of the screen.
- Routing rules: each rule has its own switch, and "Russian sites and IPs directly" is now a default rule.
- With Wi-Fi and mobile data both off, Moth shows "No network" instead of an endless "Reconnecting…".
- Errors now show briefly as a notice at the top of the screen instead of text on the page.
- Smoother theme switching and settings that slide in and out with their switch.
- Smaller tweaks: sorting by ping is now "By latency", info for TLS fragmentation, UDP noise and mux, fewer unneeded hints, and the notification shows speed and traffic by default.

## 0.7.6

Released 2026-10-27.

### Changes

- Lower battery use while connected.
- Tunnel health check: choose the interval (1, 2, 5, 10 or 15 minutes; 5 minutes by default, also for anyone on the old 1-minute default). A scheduled check is skipped while traffic is flowing through the VPN or there is no network.
- Notification: choose which lines it shows: speed, total traffic and connection time (all on by default). While the screen is off it is not updated every second.
- Auto-select: after switching between Wi-Fi and mobile data, recent server check results are reused instead of measuring every server again. Choose how recent (5, 15, 30 or 60 minutes; 30 by default).
- Server ping timeout: 3000 ms by default instead of 5000 ms, also for anyone on the old default.

## 0.7.5

Released 2026-10-24.

### Changes

- Buttons no longer have an outline, like the server bar on the home screen; their colour stays the same.

## 0.7.4

Released 2026-10-24.

### Changes

- Buttons use the colour of the theme with a light outline instead of standing out in light grey or black.
- The server bar on the home screen looks like the cards above it: the same colour and shape, without an outline.
- Split tunneling lists only the apps with an icon on the home screen that use the internet, as before. Moth no longer asks to see all installed apps.
- Split tunneling has two modes: “Selected apps bypass the VPN” (the default, now first) and “Selected apps use the VPN”. The “Off” mode is gone: with no apps selected, every app uses the VPN. Apps selected while the mode was “Off” are cleared.
- Selected apps that are no longer listed are shown with a note and not counted.
- Coming back to Moth after Android closed it in the background opens the settings page you left instead of the main settings list; open sheets and dialogs are closed. If Moth was opened from the Quick Settings tile, the widget, a notification or a link, that action no longer runs again on return, so Moth no longer jumps to the home screen and does not reconnect or ask to import again.

## 0.7.3

Released 2026-10-22.

### Changes

- The server check and the connection check use only the HTTPS address set in Settings; the “Use only this address” switch is gone and there are no built-in backup addresses.
- About: the GitHub link now looks like the other items.
- Auto-select can be turned on separately for Wi-Fi and for mobile data; the setting of the network you are on applies.
- Softer button colours: grey instead of near-white in the dark theme and dark grey instead of black in the light theme; the server bar on the home screen matches them.

## 0.7.2

Released 2026-10-22.

### Changes

- “Check all” and the subscription check measure only the servers your filter shows, fixed when the check starts: changing the filter during a check no longer adds servers.
- Balancers show the best ping among their servers. Auto-select and failover pick only regular servers; a server or balancer you choose by hand stays while it works and is replaced by a working server if it stops answering.
- The line under each server is coloured by protocol and security (Reality green, TLS blue, unencrypted red); VLESS and Trojan without TLS are now marked unencrypted.
- The subscription User-Agent is one setting: Moth (default), v2rayNG, Hiddify, sing-box or INCY in their current versions, or your own value.
- Tapping Settings in the bottom bar always opens the main Settings list; About has a GitHub button.

## 0.7.1

Released 2026-10-21.

### Changes

- Security: Xray updated to v26.10.21, and both cores are rebuilt with Go 1.27.3, which no longer trusts the compromised eMudhra certificates.
- Auto-select and failover no longer drop the VPN while checking servers: the connection stays up on the current server and switches only to a server that answers.
- The TCP server check works while the VPN is on (before, every server showed as failed).
- You can select and switch servers while a check is running, and the last ping of each server stays until you check it again, also after a network change, a VPN restart or an app restart.
- Home: a soft light glows behind the moth (dim when off, warm and pulsing while connecting or checking, bright when on), and speed, session traffic and time share one panel that slides out of the subscription card when you connect.
- While servers are being checked, the moth flaps in the colours of the current state; with the VPN off, “Checking servers…” is shown and a tap stops the check.
- Smoother motion everywhere: groups unfold row by row, lists move into place, settings pages grow out of the item you tap, buttons and cards react to a press, and the bottom bar icons bounce.
- Servers: “Update all” and “Check all” are buttons in the top bar instead of the ⋮ menu; notices at the top stay visible when you switch tabs.
- Switches show a check mark when on and a minus when off.

## 0.7.0

Released 2026-10-20.

### Design

- A new monochrome design, now the only one. The connect button is a moth: it flaps its wings while connecting, moves them slowly while connected and rests when the VPN is off.
- A pure black (AMOLED) option for the dark theme. The themed app icon, the home-screen widget and the VPN notification icon follow the new look and your system colours.
- The home screen shows speed, session traffic and connection time, a highlighted server card and the subscription card, and fits short screens and large fonts.
- Menus open from the bottom of the screen; short notices appear at the top.

### Servers and subscriptions

- The server list opens from the bottom of the home screen. The Servers tab has a Wi-Fi / mobile data switch, a group per subscription with its own update and check buttons, and search that opens groups with matches.
- The ⋮ menu updates all subscriptions and checks all servers; the add button is in the top bar.
- A keyword filter hides matching servers or shows only them, separately for Wi-Fi and mobile data. Auto-select and failover never pick hidden servers.
- Subscriptions can be added, updated, renamed and deleted while the VPN is on. The connection stays on its server even if an update removed it; only the subscription with the server in use can’t be deleted until you disconnect.
- The subscription card shows traffic as a ring, the provider’s logo (or its website icon or Telegram avatar), support, news and website buttons, and announcements.
- Ping measures latency on an open connection, like most clients; “Full latency” and “TCP” are in Settings. The speed test has been removed.

### Connection and settings

- Connection settings and split tunneling can be changed while the VPN is on.
- Split tunneling lists every app that uses the internet, including apps without a launcher icon, with selected apps first.
- Quick Settings tile: a tap toggles the VPN without closing the shade; a long press opens Moth. The VPN notification stays near the top of the shade.
- The system name, version and device model sent to your provider can be changed in a dialog or reset to the defaults. The Android version is sent by default.
- Statistics show the totals for the day, week and month at the top.
- For developers: a list of the header names a subscription sends.

### Fixes and updates

- The keyboard no longer covers the server JSON editor, and swiping between Wi-Fi and mobile data works again.
- Shorter settings hints and fewer unneeded messages and log lines.
- Updated Xray to 26.10.17.

## 0.6.5

Released 2026-10-17.

### Changes

- The notification shows speed, traffic and connection time right after connecting.

## 0.6.4

Released 2026-10-16.

### Changes

- The home-screen icon is slightly smaller inside its background so the shield is not clipped by the launcher's shape.
- Sharing a server edited with "Edit JSON" now uses its current settings instead of the original link.
- TCP checks recognize WireGuard as a UDP protocol and explain that an HTTPS check is needed.
- A background subscription update no longer brings back a deleted subscription or overwrites a link changed while it was downloading.

## 0.6.3

Released 2026-10-16.

### Changes

- New server sorting option "Default": servers are listed the way your provider arranged them. It is used for new installs; your current choice is kept. The other options are now called "By ping" and "By name".
- "By name" ignores flags and emoji at the start of server names, so countries are no longer split into separate groups.

## 0.6.2

Released 2026-10-15.

### Changes

- Disconnect now turns the VPN off right away. Before, the phone could stay without internet for up to a minute after Disconnect, and the notification could stay on screen.
- Russian interface: the app is called Мотылёк everywhere, and the remaining English buttons and messages are translated.

## 0.6.1

Released 2026-10-15.

### Changes

- Updated Xray core (used for XHTTP servers).
- Better protection: apps excluded by split tunneling cannot use the VPN, also with XHTTP servers.
- Certificates you installed on the phone are now trusted for XHTTP servers too.
- The server list shows each server's type in one style, for example "VLESS · TCP · Reality" or "Hysteria2", plus the subscription format (JSON, Clash, sing-box) where it applies.
- For developers: the "Edit servers" option adds "Edit JSON" to a server's long-press menu to change its settings by hand. Changes are replaced on the next subscription update.

## 0.6.0

### Changes

- Add a subscription or a server by opening a link. Moth accepts its own import links and those of v2rayNG, Happ, Hiddify and sing-box, as well as server links (VLESS, VMess, Trojan, Shadowsocks, Hysteria2, TUIC, AnyTLS, SOCKS, WireGuard). Moth always asks before adding anything.
- New server types: AnyTLS, SOCKS5 and HTTP(S) proxies with a username and password, WireGuard, SSH, and Shadowsocks with ShadowTLS. Proxies without encryption are marked "Unencrypted".
- More subscription formats: sing-box and Xray configs, and Clash subscriptions that link to other server lists.
- DPI bypass in Settings → Connection: "TLS fragmentation" and "UDP noise" can help when servers are blocked. Off by default.
- "Multiplexing (mux)" in Settings → Connection, for servers that support it. Off by default.
- Home screen widget: shows the server and the VPN state, including "Traffic blocked", with a Connect/Disconnect button.
- Better leak protection: other apps can no longer use Moth's internal connection, and apps excluded by split tunneling can no longer send traffic through the VPN (Android 10+).
- The widget, the quick settings tile and the notification now show "Traffic blocked" (or "Reconnecting…" without the kill switch) when the phone loses its network, and update back when it returns.
- The subscription link field shows the link you paste instead of dots.
- Subscription groups in the server list can be collapsed with a tap on their header; Moth remembers which ones are collapsed.
- "Check servers" in a subscription's menu checks only that subscription. The button at the top still checks all servers.
- With several subscriptions, the subscription button at the bottom of the home screen lists all of them with traffic, end date and last update.
- Certificates you installed on the phone (for example a company certificate) are trusted again, both for servers and for subscription downloads.
- Fixed: after disconnecting, the notification could stay stuck on "Disconnecting…".
- Fixed: tapping the notification, the widget or the tile while Moth was open opened a second copy of the app.
- Fixed: after cancelling an app update, the screen kept saying the update was downloading. Now you can start the update again.
- Updated VPN core.
- AmneziaWG servers are not supported yet.

## 0.5.3

### Changes

- Backup (Settings → Backup): save all subscriptions, servers, favorites, routing rules and settings to one file, optionally protected with a password, and restore them on another phone or after reinstalling.
- Routing rules can be exported to a file and imported from a file or the clipboard, including simple lists of domains.
- The Quick Settings tile shows "Traffic blocked" while the kill switch blocks traffic and "Reconnecting…" while Moth reconnects. Tap it to disconnect and stop blocking.
- Warning when a subscription's traffic is running out (Settings → Subscription: off, 80 %, 90 % or 95 %; 90 % by default), if the provider reports a limit. It is shown once per subscription and billing period.

## 0.5.2

### Changes

- Several subscriptions: add as many as you need, each with its own name. Servers are grouped by subscription, and each subscription has its own traffic, end date, reminder and automatic update. Edit, update or delete a subscription with the menu button next to its name in the server list.
- Routing rules (Settings → Connection): send a website, part of a website name or an IP address through the VPN, directly, or block it. Rules apply in your order.
- When the kill switch is blocking traffic, the home screen shows "Disconnect" and "Traffic blocked". Tap the button to stop blocking and disconnect.
- About → Licenses: license texts of Moth and the components it uses.
- Fixed: subscription providers could see an older Moth version.

## 0.5.1

### Changes

- Traffic statistics (Settings → Statistics): today, this week and this month, plus a chart by day for 7 or 30 days. Tap a bar to see sent and received traffic for that day.
- Reminder before the subscription ends: a notification 3 days before and on the last day, if the provider reports the end date (Settings → Subscription, on by default).
- Settings are organized into sections: Connection, Split tunneling, Routing and DNS, Subscription, Statistics, Interface, Updates, About and For developers. Each shows a short summary.
- Fixed: a cancelled server check no longer shows a red dash as if the server were down.

## 0.5.0

### Changes

- Split tunneling: choose apps that use the VPN only, or apps that bypass it (Settings → Split tunneling).
- "Russian sites and IPs directly": Russian websites open without the VPN. Off by default.
- Automatic subscription update every 1, 2, 3, 6, 12 or 24 hours (Settings → Subscription). Off by default.
- "Auto-select the best server": connects to the fastest server and switches to another one if the internet stops working.
- "Start VPN when the phone turns on". Android's Always-on VPN is also supported.
- Kill switch (Settings → Connection, off by default): if the connection drops, internet is blocked until Moth reconnects or you disconnect.
- Choose another server while connected: Moth switches to it right away.
- Reliable reconnection when switching between Wi-Fi and mobile data, using the server chosen for that network.
- Favorite servers: long-press a server → "Add to favorites". Favorites are marked with a heart and shown at the top.
- The server list shows the traffic left and the subscription end date, if the provider reports them.
- Add a subscription or a server by scanning a QR code or pasting from the clipboard.
- Share any server as a QR code or link (long-press the server).
- DNS settings: choose a DNS server (Cloudflare, Google, Quad9, AdGuard or your own) and turn on DNS leak protection.
- The speed test downloads 10 MB and can be run for any server from its long-press menu.
- The notification icon is now a moth.

## 0.4.7

### Changes

- Servers are checked from top to bottom, in the order of the list.
- A server being checked shows a small spinner; a failed or cancelled check shows a red dash.
- Settings → For developers → "Show detailed icons": small icons instead of the red dash; tap one to see the reason.
- The VPN notification shows the server name, a Disconnect button and the current state.
- While connected, the notification shows the current speed; expanded, it also shows total traffic and connection time.
- The main button is red when disconnected and green when connected.
- A green arrow on the home screen shows that an app update is available; tap it to open Updates.

## 0.4.6

### Changes

- The app version is shown next to the name on the home screen.
- Tap the provider on the home screen to see and copy the subscription link.
- The language has its own row in Settings.
- Updates are checked automatically when you open Updates. Choose the "Release" or "Beta" channel; Beta also offers test versions.
- Updates download and install automatically while Updates is open, with an explanation before Android asks for permission to install apps. An already downloaded update is reused.
- "Sort servers by" name or latency (Settings → Interface); by name by default.
- More useful log for troubleshooting; logging is off by default.
- Smoother transitions between screens and tabs.
- Fixed: duplicate "add subscription" text and scrolling in the server list.

## 0.4.5

### Changes

- New app icon.
- In-app updates (Settings → Updates): Moth checks that the file is genuine before installing.
- Moth 0.4.5 installs as a separate app. Save your subscription link before removing the old version; data is not transferred. Later versions update on top of 0.4.5.

## 0.4.4

### Subscriptions

- Support for Xray subscriptions: each server is added as a separate entry.
- Entries like "Fastest" work as a group: the app picks the best server itself.
- Servers with unsafe or unsupported settings are skipped, and you see how many were skipped.
- Routing rules from providers are not used yet.

## 0.4.3

### Fixes

- Repeated server checks no longer use more and more memory.
- Error messages in check settings are shown in the app language.

## 0.4.2

### Logs and diagnostics

- Settings → For developers: Log and Crash log, to help find problems. Logging is off by default; you can share, save or clear the log. Passwords and server addresses are hidden.

### Server ping

- Fixed server ping.
- Ping is shown next to each server in color: green under 150 ms, yellow under 400 ms, red above.
- Several servers are checked at once; Cancel stops all checks.
- Settings for the number of simultaneous checks and for timeouts.
- Fewer crashes during checks.

### Interface

- Simpler settings: no Back button at the top and no note about screenshots; the language is chosen from a list.
- Swipe between the Wi-Fi and Mobile data tabs.
- The HWID field has a show/hide button.
- The bottom bar blends with the background.
- Changelog in Settings, in the app language.

### Fixes

- Subscription providers now see the correct app version.

## 0.4.1

### New features

- Choose the app language: system, English or Russian (Settings → Interface). On Android 13+ the system language setting for apps also works.
- Russian app name: Мотылёк.
- Quick Settings tile to turn the VPN on and off with the server chosen for the current network. On Android 13+ it can be added from Settings → Interface.

### Interface

- The interface, errors and notifications are translated.

## 0.4.0

### New features

- Choose how servers are checked: HTTPS to several addresses, HTTPS to your own address, or a simple port check. The port check does not prove the VPN works and does not suit Hysteria and TUIC. Checks are cancelled when the network changes.
- Choose the DNS server used to find server addresses.
- Separate server lists for Wi-Fi and mobile data: each network remembers its own server.

### Interface

- Three tabs at the bottom: Home, Servers, Settings.
- Home shows the connection, the selected server and the provider: name, end date and traffic, if the provider reports them. Update the subscription once after installing to load them.
- The selected server is highlighted.
- Buttons on the Servers tab to add, update, check, test speed and delete.
- Settings apply automatically; wrong values show an error and are not saved.

### Performance and size

- The home screen stays smooth while servers are being checked.
- Much smaller download: about 18 MB instead of 209 MB.

## 0.3.0

### Interface

- New home screen with a round connect button.
- Search servers by name and protocol; compact list by default.
- Subscription actions and checks are in the "⋮" menu.
- The speed test explains what it does before it starts.
- Settings are split into five categories.

### New features

- "Hide unavailable": hides servers that failed a check in the last 15 minutes.

### Fixes

- Screen sharing works again. The subscription link and HWID are hidden on screen.

### Compatibility

- Installs over 0.2.0.

## 0.2.0

### New features

- Settings for theme, DNS over HTTPS, IPv6, MTU and timeouts.
- New protocols: VLESS, VMess and Trojan with XHTTP, Hysteria, Hysteria2 and TUIC v5.
- Clash subscriptions.
- Device ID (HWID) for providers, and an optional device model and Android version.
- Server latency check for one or all servers, with cancel and sorting by latency.
- Regular check that the internet works through the VPN.
- Speed test through the selected server.

### Compatibility

- Android 8.0 or newer.
- Not supported yet: Clash subscriptions that link to other lists, TUIC v4 and Shadowsocks plugins.

## 0.1.0

### New features

- First preview of Moth, a free open-source VPN client.
- Add a subscription by link.
- Server list and manual server selection.
- Connect and disconnect the VPN.
- Update and delete the subscription manually.
- Your subscription is stored encrypted on the phone.

### Interface

- Russian interface and a notification with a Disconnect button.

### Compatibility

- Android 8.0 or newer. Supported protocols: VLESS (including REALITY), VMess, Trojan and Shadowsocks.
- Not supported yet: automatic server selection, automatic subscription updates, XHTTP, Clash subscriptions, Hysteria and TUIC.
