# RAMFORGE Development Roadmap

## v1.7.1 — Brand and launcher icon
- [x] Add a custom RAMFORGE vector launcher icon for Android launcher and round-icon slots.
- [x] Update app version and artifact labels to v1.7.1.
- [ ] Verify debug APK and Android Lint in GitHub Actions.
- [ ] Check launcher icon appearance on Android 15 / realme UI.


## v1.7.0 — Distinguish missing usage records
- [x] Keep apps without a seven-day UsageStats entry eligible for manual review as zero recorded minutes.
- [x] Clearly label missing usage records separately from an actual UsageStats entry reporting zero foreground time.
- [ ] Verify v1.7.0 debug APK and Android Lint in GitHub Actions.
- [ ] Validate labels and usage-data behavior on a physical Android 15 device.


## v1.6.9 — Include apps with no UsageStats entry in review candidates
- [x] Treat missing seven-day UsageStats entries as zero recorded foreground minutes in the Rarely used filter.
- [x] Apply the same handling to Smart App Review while retaining manual-review-only wording.
- [ ] Verify v1.6.9 debug APK and Android Lint in GitHub Actions.
- [ ] Validate zero-entry handling and permission flow on a physical Android 15 device.

## v1.6.8 — Usage review return routing
- [x] Track which Usage Access screen opened Android settings (unused-app filter or Smart App Review).
- [x] Return to the correct screen and refresh usage records after returning from Android settings.
- [x] Verify v1.6.8 debug APK and Android Lint in GitHub Actions (Actions #136; APK and lint artifacts uploaded).
- [ ] Validate both permission-return paths on a physical Android 15 device.

## v1.6.7 — Usage review refresh and version accuracy
- [x] Refresh Usage Access records when returning from Android permission settings.
- [x] Refresh Smart App Review after permission changes without requiring an app restart.
- [x] Display the actual generated app version in the About screen.
- [x] Verify v1.6.7 debug APK and Android Lint in GitHub Actions (Actions #129).
- [ ] Validate permission return flow and usage data on a physical Android 15 device.
## v1.6.6 — Shizuku report compatibility
- [x] Accept common K, KB, and MB process PSS row units when parsing dumpsys output.
- [x] Avoid showing a misleading process ranking when the output format is unknown; show a labeled read-only excerpt and fallback reason.
- [x] Verify v1.6.6 debug APK and Android Lint in GitHub Actions (Actions #121).
- [ ] Validate PSS parsing against actual Shizuku output on a physical Android 15 device.

## v1.6.5 — Live file-scan feedback
- [x] Add a live item counter during folder scanning, updated in batches to avoid excessive UI work.
- [x] Add an indeterminate progress indicator; no misleading percentage is shown because the total number of files is unknown before traversal.
- [x] Keep scan cancellation, the 4,000-item safety limit, and read-only behavior.
- [ ] Verify v1.6.5 debug APK and Android Lint in GitHub Actions.
- [ ] Test progress updates, cancellation, and navigation during a scan on a physical Android 15 device.

## v1.6.4 — Storage scan control and refresh
- [x] Add a safe cancel option for long folder scans; retain results discovered before cancellation.
- [x] Add manual storage-statistics refresh.
- [x] Verify v1.6.4 debug APK build, Android Lint step, and uploaded APK artifact (Actions #103).
- [x] Update README, test guide, roadmap, and Lint artifact naming (Actions #104–#107).
- [x] Improve per-process memory report parsing with a clear fallback when Android output format differs.
- [ ] Test RAM refresh, Shizuku permission flow, file picker, storage refresh, and scan cancellation on a physical Android 15 device.
- [ ] Audit all Indonesian/English strings and confirm language preference persists after restart on-device.

## v1.6.3 — App review clarity
- [x] Explain the optional Usage Access requirement when the rarely-used filter is selected without permission.
- [x] Localize app counts, recorded-use labels, and App Info error messages.
- [x] Verify v1.6.3 build, lint, and APK artifacts (Actions #98).
- [ ] Test Usage Access prompt and filter on Android 15.

## v1.6.2 — Diagnostics reliability and localization
- [x] Enforce an 8-second Shizuku diagnostics timeout without blocking on pipe reads.
- [x] Correct report line formatting.
- [x] Complete Indonesian translations for RAM, storage, usage review, and safety guide labels.
- [x] Update test guide and artifact naming.
- [x] Verify v1.6.2 build, lint, and APK artifacts (Actions #91).
- [ ] Validate Shizuku diagnostics on a physical Android 15 device.

## v1.6.1 — Refinement and localization
- [x] Add a guide to commonly recognized Android core packages, with review-only wording.
- [x] Add an entry point to per-process RAM diagnostics through Shizuku.
- [x] Improve process summary capture by reading the tail of dumpsys output.
- [x] Expand Indonesian localization across the app analyzer, smart review, navigation, and guide.
- [ ] Validate PSS output and folder scanning on a physical Android 15 device.

## v1.6.0 — Feature expansion
- [x] Add Indonesian / English language preference.
- [x] Add an unused-app filter based on available seven-day Usage Access records.
- [x] Add a bounded, read-only scan of a folder explicitly selected by the user.
- [x] Add Shizuku UserService diagnostics that read dumpsys meminfo and summarize top process PSS estimates.
- [x] Redesign the Home dashboard with a circular live RAM gauge, glass cards, summaries, and feature shortcuts.
- [x] Add safe categorized guidance for essential/system apps; never disable apps automatically.
- [ ] Review full Indonesian/English localization on every screen and validate device behavior.

## Verified baseline — v1.5.1
- [x] v1.5.1 debug build completed successfully in GitHub Actions.
- [x] Debug APK artifact and Android Lint report confirmed.
- [x] Android 15 system-bar insets and safe Settings fallbacks.
- [x] Manual APK test guide.

## v1.5.0 — Application analyzer refinement
- [x] App sorting, seven-day foreground-use display, user/system counts, and refresh.
- [x] Search by app name/package and All/User/System filters.

## Safety scope
RAMFORGE is a monitoring and review utility. It does not bulk-clear app data/cache, force-stop processes, or disable/uninstall packages. Low app usage is a prompt for manual review, never proof an app is unnecessary. The file scanner is read-only and limited to user-authorized folders. Shizuku diagnostics are read-only and require explicit permission. RAM readings do not represent reclaimable memory or a way to increase physical RAM.
