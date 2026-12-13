# RAMFORGE Development Roadmap

## v1.6.3 — App review clarity
- [x] Explain the optional Usage Access requirement when the rarely-used filter is selected without permission.
- [x] Localize app counts, recorded-use labels, and App Info error messages.
- [x] Verify v1.6.3 build, lint, and APK artifacts (Actions #98; debug APK and lint report uploaded).
- [ ] Test Usage Access prompt and filter on Android 15.

## Next — v1.6.4 quality and device validation
- [ ] Add explicit scan progress and a safe cancel option for long folder scans.
- [ ] Refresh storage statistics on demand and when returning to the Storage screen.
- [ ] Improve per-process memory report parsing with clear fallback when Android output format differs.
- [ ] Audit Indonesian/English strings and keep the selected language after app restart.
- [ ] Verify CI build, lint, and APK artifacts.
- [ ] Test RAM refresh, Shizuku permission flow, file picker, and scan behavior on a physical Android 15 device.

## v1.6.2 — Diagnostics reliability and localization
- [x] Enforce an 8-second Shizuku diagnostics timeout without blocking on pipe reads.
- [x] Correct report line formatting.
- [x] Complete Indonesian translations for RAM, storage, usage review, and safety guide labels.
- [x] Update test guide and artifact naming.
- [x] Verify v1.6.2 build, lint, and APK artifacts (Actions #91; debug APK and lint report uploaded).
- [ ] Validate Shizuku diagnostics on a physical Android 15 device.

## v1.6.1 — Refinement and localization
- [x] Add a guide to commonly recognized Android core packages, with review-only wording.
- [x] Add an entry point to per-process RAM diagnostics through Shizuku.
- [x] Improve process summary capture by reading the tail of dumpsys output.
- [x] Expand Indonesian localization across the app analyzer, smart review, navigation, and guide.
- [ ] Verify the v1.6.1 baseline build, lint, and APK artifacts.
- [ ] Validate PSS output and folder scanning on a physical Android 15 device.

## v1.6.0 — Feature expansion
- [x] Add Indonesian / English language preference (initial coverage; review remaining labels during device testing).
- [x] Add an unused-app filter based on available seven-day Usage Access records.
- [x] Add a bounded, read-only scan of a folder explicitly selected by the user.
- [x] Add Shizuku UserService diagnostics that read dumpsys meminfo and summarize top process PSS estimates.
- [x] Redesign the Home dashboard with a circular live RAM gauge, glass cards, summaries, and feature shortcuts.
- [x] Align CI artifact names with version 1.6.0.
- [ ] Verify the v1.6.0 baseline build and lint artifacts.
- [ ] Test Shizuku diagnostics and folder scan on a physical Android 15 device.
- [ ] Review full Indonesian/English localization on every screen.
- [ ] Add safe categorized guidance for essential/system apps; never disable apps automatically.

## Verified baseline — v1.5.1
- [x] v1.5.1 debug build completed successfully in GitHub Actions.
- [x] Debug APK artifact and Android Lint report confirmed.
- [x] Android 15 system-bar insets and safe Settings fallbacks.
- [x] Manual APK test guide.

## v1.5.0 — Application analyzer refinement
- [x] App sorting, seven-day foreground-use display, user/system counts, and refresh.
- [x] Search by app name/package and All/User/System filters.

## Safety scope
RAMFORGE is a monitoring and review utility. It does not bulk-clear app data/cache, force-stop processes, or disable/uninstall packages. Low app usage is a prompt for manual review, never proof an app is unnecessary. The file scanner is read-only and limited to user-authorized folders. Shizuku diagnostics are read-only and require explicit permission.
