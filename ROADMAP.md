# RAMFORGE Development Roadmap

## v1.6.0 — Feature expansion
- [x] Add Indonesian / English language preference (initial coverage; remaining screens need localization review).
- [x] Add an unused-app filter based on available seven-day Usage Access records.
- [x] Add a bounded, read-only scan of a folder explicitly selected by the user.
- [x] Align CI artifact names with version 1.6.0.
- [ ] Verify v1.6.0 build, lint, and APK artifacts.
- [ ] Test folder picker and scan on a physical Android 15 device.
- [ ] Complete the glass dashboard redesign to match the supplied visual reference.
- [ ] Implement meaningful Shizuku diagnostics through the supported UserService API.
- [ ] Add safe per-app RAM diagnostics where Android exposes reliable data; clearly label unavailable attribution.
- [ ] Add a categorized overview of essential/system apps with explanatory labels; never disable apps automatically.

## Verified baseline — v1.5.1
- [x] v1.5.1 debug build completed successfully in GitHub Actions.
- [x] Debug APK artifact and Android Lint report confirmed.
- [x] Android 15 system-bar insets and safe Settings fallbacks.
- [x] Manual APK test guide.

## v1.5.0 — Application analyzer refinement
- [x] App sorting, seven-day foreground-use display, user/system counts, and refresh.
- [x] Search by app name/package and All/User/System filters.

## Safety scope
RAMFORGE is a monitoring and review utility. It does not bulk-clear app data/cache, force-stop processes, or disable/uninstall packages. Low app usage is a prompt for manual review, never proof an app is unnecessary. The file scanner is read-only and limited to user-authorized folders.
