# Padavan Control — patched fork

Source copied from the patched fork:

- https://github.com/antoxa78/padavan-control
- Original release: https://github.com/antoxa78/padavan-control/releases/tag/v1.2.3-fixes
- Latest signed release: https://github.com/antoxa78/padavan-control/releases/tag/v1.2.12-fixes
- Previous release: https://github.com/antoxa78/padavan-control/releases/tag/v1.2.11-fixes
- Earlier release: https://github.com/antoxa78/padavan-control/releases/tag/v1.2.10-fixes

## 1.2.12-fixes

Same release key as 1.2.11-fixes, so this installs as an update without clearing data.

- Fixed silent Wireless settings save failure: clicking Apply on a screen whose settings were not loaded for the current page/band now shows an error instead of doing nothing.
- Fixed potential NullPointerException in RetrofitClient when rebuilding the HTTP client without a valid router address.
- Fixed drawer mode detection: Access Point mode now defaults to router mode until the operation mode is read, so WAN/firewall/VPN items are not shown for an AP-mode router if the mode fetch fails.
- Fixed Settings: certificate reset toast now only shows after the operation actually completes, with an error toast on failure.
- Fixed USB menu visibility: default is now hidden until the router confirms USB support, so USB items don't show for routers without USB.

## 1.2.11-fixes

Same release key as 1.2.10-fixes, so this installs as an update without clearing data.

- Wireless General settings: fixed regulatory region display on 5 GHz (added Norway, France and Korea; unknown router codes are preserved instead of showing USA) and aligned the 2.4 GHz/5 GHz option lists with Padavan.
- Added the missing Wireless Mode selector, 5 GHz 160 MHz bandwidth, region-aware channel lists, extension-channel fallback, enterprise/RADIUS authentication options and TKIP encryption. Select-option parsing now handles `selected` regardless of attribute order.
- Main screen: consume system insets so the top bar sits below the status bar; Settings is now a single entry in the hamburger drawer; removed the Chinese language selector and translation table (UI is English-only).
- Router mode filtering: detect operation mode and hide settings that are not valid in AP mode (WAN, firewall, DHCP, VPN, modem, etc.), and show an AP/Router badge on the dashboard.
- Ad Blocking: saving no longer fails because of custom rule fields, the custom rules card was removed, and apply read timeouts were raised for slow Adblock scripts.
- Added regression tests for the wireless General options/parser and drawer mode filtering.

## 1.2.10-fixes

Same release key as 1.2.9-fixes, so this installs as an update without clearing data.

- Wireless settings: switching between 2.4 GHz and 5 GHz now cancels the previous load, ignores stale responses, and refuses to apply a form that was loaded for a different band/page.
- Traffic monitor: upload speed is no longer forced to zero when download bytes are zero; rate calculation uses monotonic elapsed time; interfaces that disappear from a new sample are dropped and selection falls back to WAN or the first available interface.
- Login: rotating or recreating the screen no longer resets the manual-IP form. Credentials are refreshed from secure storage on logout or HTTP 401 instead of on every recomposition, and runtime permissions are requested only on first launch, not on rotation.
- ttyd web shell: navigation is restricted to the terminal's origin and local file/content access is disabled.
- TOFU HTTPS: self-signed certificates must be currently valid, stay bound to the requested host, and are pinned under a shared lock so discovery and API clients cannot race; platform-trusted chains are still validated normally.
- Tooling: Gradle 9.9.4, Kotlin 2.5.0, Mockito 5.25.0, Compose BOM 2026.12.00 and Biometric 1.4.0; lint is clean.
- Added unit regressions for the wireless band switch and traffic calculations, and a rotation regression for the login form; the phone UI login test no longer needs a device-wide permission grant.

## 1.2.9-fixes

Same release key as 1.2.8-ui, so this installs as an update without clearing data.

- Polling now stops when the app is stopped (screen lock or background) and restarts immediately on unlock, so requests no longer time out behind the lock screen and leave a stale “Failed to connect” banner waiting when the app resumes. Live link polling on the LAN Switch screen follows the same rule.
- The branded splash screen now has a one-second minimum display time, so its fade-in finishes instead of flashing past on fast devices.

## 1.2.8-ui

Same release key as 1.2.7-fixes, so this installs as an update without clearing data.

- Added a branded startup screen using the supplied router artwork, recoloured to the app's ArcherTeal/dark palette, with a fade-in and teal loading indicator.
- Android 12+ system splash now uses the matching dark teal background and app icon; status/navigation icons stay light over the splash.
- Splash transitions into the app with a short crossfade.
- Login header now uses a router icon instead of a globe emoji; “Wi-Fi” wording and centered error text were cleaned up, and the duplicate no-router message was removed.
- Removed unused placeholder screen, navigation key, data models, DataStore helpers, legacy Ethernet parser, and dead `LanConfig` field; the splash artwork is stored as compressed WebP.

## 1.2.7-fixes

**Signing change:** this release is signed with the global release key (`CN=Anton B`), not the `CN=Padavan Control` key used by 1.2.6 and older. Android will refuse to install it over 1.2.6 without uninstalling the old app, which clears saved settings and credentials.

- Device Status now shows offline and blocked clients again, so a device that was blocked and then disconnected can be unblocked from the app.
- Shared repositories/stores are owned by an activity-scoped ViewModel, so rotation no longer splits ViewModels between two repositories, cancels WAN page fetching, or loses the in-memory password when Remember Credentials is off.
- Background monitoring requires remembered credentials and warns in Settings when they are disabled. High-temperature and WAN alerts now fire only on state changes, separate notification IDs prevent alerts from overwriting each other, and the monitoring interval (15/30/60 min) is persisted and reschedules WorkManager.
- Router addresses are validated on the login and Settings screens, and Retrofit refuses an invalid address before mutating its cached client.
- Shell commands now poll for a completion marker instead of reading output after a fixed 500 ms, and the Administration internet check no longer claims the firmware is up to date.
- Backup/restore file I/O runs off the main thread; breadcrumbs label Hardware/Web Shell correctly; Wi-Fi switches roll back on failure; the dashboard refreshes router identity after an address change.
- DNS/DoH changes are reverted from the router when a save fails, monitoring retries now wait for the configured interval, discovery still probes HTTPS for hosts that did not answer HTTP when the HTTP results are only weak Basic-auth matches, and firmware/backup uploads stream instead of reading the whole file into memory.
- Low-priority cleanup: breadcrumbs are localized, notification taps open the app, admin file selections survive rotation, DataStore read errors are retried, DNS domain input is validated, DHCP pool ordering is checked, and IPv4-mapped IPv6 addresses are accepted.
- Hardware Info now shows Ethernet ports again by requesting each port through `status_eth_mib.asp?port_id=N` and taking the port count/link state from `status_lanlink.asp`. The Hardware tab also uses a router icon instead of the refresh icon.
- Ethernet Switch Controls now merges the live link state from `status_lanlink.asp` and follows the board's real port count, so it no longer shows every port as “No link” or a phantom LAN4.
- While Ethernet Switch Controls is open, live link badges refresh every 5 seconds without reloading the form, so unsaved speed/flow edits are preserved.
- Android 17 (API 37) builds now request the `ACCESS_LOCAL_NETWORK` runtime permission, without which connections to 192.168.x.x are blocked. Login errors now include the underlying connection message.
- The login screen shows a blocking explanation with “Grant access” and app-settings actions when local-network access is denied; background monitoring skips instead of reporting a false offline alert in that state. A Connect/Next action is resumed automatically after access is granted, and Settings warns when monitoring lacks the permission.
- Client Status falls back to static DHCP lease names when the router reports `*`/empty live hostnames, so named leases are no longer shown as “Unknown Device”.

## Unreleased review fixes

- State-changing requests now include same-origin `Referer`/`Origin` headers. Recent Padavan builds return `403 Cross-origin request rejected` otherwise.
- Wake-on-LAN now uses `POST wol_action.asp`; this firmware returns `405 Method Not Allowed` for GET.
- Block/unblock and advanced MAC-filter changes use the stock group Add/Del plus ` Restart ` flow so the firewall restarts and NVRAM is committed.
- Static routes use the firmware field name `sr_matric_x_0` and a follow-up ` Restart ` without overwriting the enable toggles.
- `applySettings`/`commitFlash`/backup/firmware-upload responses are validated instead of trusting HTTP 200.
- USB Applications is hidden when `state.js` reports no USB/storage support.
- Added a Settings action to reset TOFU HTTPS certificate pins after a router reflash.
- Verified on RM-AC2100 with firmware serving Basic auth on `192.168.1.1`.

## 1.2.6-fixes

- Added a dedicated Ad Blocking screen for the padavan-4 built-in adblock component: status, pause/resume, update schedule, preset and extra sources, custom/allow/wildcard rules, DoH blocking, AP DNS interception and DNS-rebinding protection.
- Added the missing `adblock_dns_redirect` field so AP-mode DNS interception can be enabled from the app.
- Discovery, manual IP and login now detect HTTPS-only router web UIs and save the working `https://` address.
- Fixed the ttyd shell URL when the saved router address includes an `https://` scheme.

## 1.2.5-fixes

- Uptime is now always shown in the dashboard internet card. In AP mode Padavan leaves `wan0_uptime` empty, so the card falls back to the router system uptime.
- DNS entries separated by `<br/>` in the WAN status page are parsed correctly.

## 1.2.4-fixes

- Dashboard internet card now shows live connection details: WAN IP, gateway, DNS, connection type and uptime.
- Dark theme coverage fixed across LAN, WAN, Firewall, USB, Administration, Scripts, VPN and Wireless screens, plus breadcrumbs and dropdown menus.
- Login screen now scrolls on short or landscape screens, so discovered routers and the Connect button stay reachable.
- Fixed locale-dependent time formatting that could send non-Latin digits to the router.
- Updated AndroidX/Kotlin dependencies and moved to compile/target SDK 37.
- Removed unused resources and fixed lint/API warnings.
- This build is signed with the project release key, not the Android debug key.

## Changes

- Scans the phone's local `/24` subnet, so the RM-AC2100 is found even in AP mode.
- Name-agnostic detection: accepts any `/index.asp` with HTTP Basic auth, `Server: httpd`, or known Padavan markers.
- Dashboard reads the real `wifi2.state` / `wifi5.state` from `system_status_data.asp`.
- Dashboard, Settings, and the login screen display the discovered router name and IP correctly.
- Mobile clients are classified correctly as 2.4 GHz / 5 GHz / wireless instead of appearing as LAN cables.
- Port status is derived from the router's own port list, so RM-AC2100 shows 4 ports and Newifi D2 shows 5.
- Remember Credentials now respects the login checkbox and Settings toggle.
- Polling now runs only while a screen is visible, backs off after failures, and caches band-status pages.
- Faster startup: ViewModels are created on demand and regex patterns are cached.
- Gentler `/24` discovery: lower concurrency, jitter, Wi-Fi-only scanning, and no SSDP when a router is already found. This avoids temporary DNS/DHCP disruption on weak routers.
- Fixed action buttons that Padavan was silently ignoring:
  - Wi-Fi radio toggles now send `sid_list=WLANConfig11a/11b`.
  - Device block/unblock now uses the `MFList` group and reject-list mode.
  - Factory reset now posts `RestoreNVRAM`/`RestoreStorage` to `apply.cgi`.
  - Dashboard Save and Commit buttons now use the `CommitFlash` action.
  - Wireless saves now use the real NVRAM field names for SSID, PSK, guest, bridge, RADIUS and MAC-filter settings.
- Fixed radio schedule time-of-day fields so hours/minutes can be typed and edited.
- Fixed numeric wireless inputs (RSSI thresholds, fragmentation, RTS, DTIM, beacon, key rotation, RADIUS port) so backspace and partial input work.
- Fixed Wireless Professional validation blocking saves when opened without visiting General first.
- Fixed HTML parser prefix collisions (`rt_gmode` vs `rt_gmode_protection`, `telnetd` vs `telnetd_port`) that could downgrade 2.4 GHz Wi-Fi to 802.11b.
- Fixed 2.4 GHz extension channel parsing (`rt_HT_EXTCHA_old`).
- Fixed SSIDs and passwords containing `+` being loaded with spaces.
- Fixed admin device name parsing (`computer_name2`) and mapped the timezone dropdown to real Padavan timezone codes.
- Fixed firewall day-of-week schedules being shifted by one day.
- Fixed untranslated section-key comparisons that blanked the WAN Connection screen in non-English languages.
- Manual IP and saved router address still work.

## Build

Requirements: JDK 21, Android SDK 37.2. The local `local.properties` points to `/home/anton/Android/Sdk`.

```sh
cd padavan-control
bash gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Install

- Android 8.0 or newer.
- The included APK is signed with the global release key (`CN=Anton B`). Because it is a different signer than 1.2.6 and older, Android will refuse to install it over those versions; uninstall the old app first. That clears saved settings and credentials.
- Android 17 asks for **Local network access**; grant it or the app cannot reach the router.
- Connect the phone to the router's main Wi-Fi.
- If auto-scan misses the router, use **Set IP Manually** with `192.168.31.10`.

## APK

- `dist/Padavan_Control-1.2.12-fixes.apk`
- SHA256: `5ff324945ebe0239380aeb22907f2e6d83ed7c972df2244eb7487e873028b9d9`
