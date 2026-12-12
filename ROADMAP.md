# RAMFORGE Development Roadmap

## Verified baseline — v1.5.0\n- [x] v1.4.0 and v1.5.0 debug builds completed successfully; v1.5.0 artifact confirmed.\n- [x] App analyzer sorting, usage time, counts, and refresh.\n\n## v1.5.1 — Android 15 and QA hardening\n- [x] Apply system-bar insets for edge-to-edge Android 15 layouts.\n- [x] Add safe fallbacks for Android Settings intents.\n- [x] Run Android Lint in CI and upload its report.\n- [x] Add a manual APK test guide.\n- [ ] Verify clean v1.5.1 build, APK, and lint report.\n\n## Historical baseline — v1.4.0
- [x] Live device-wide RAM monitor and availability status.
- [x] Installed application analyzer with search by app/package.
- [x] All / User / System application filters.
- [x] App icons and Android App Info shortcut.
- [x] Smart App Review using optional Usage Access.
- [x] Internal storage capacity meter and Android Settings shortcuts.
- [x] Shizuku service/permission status.
- [x] Dark interface and floating navigation.
- [x] GitHub Actions debug APK build verified; artifact: RAMFORGE-debug-v1.4.0.

## v1.5.0 — Application analyzer refinement
- [x] Add app list sorting (name, most used, least used).
- [x] Show per-app recorded foreground time when Usage Access is enabled.
- [x] Show total/user/system app counts.
- [x] Add an explicit refresh action for the installed-app list.
- [x] Keep search/filter/sort selections stable while refreshing.
- [x] Verify Android build and inspect uploaded APK artifact (v1.5.0).

## Final readiness
- [x] Review permission declarations; Android 15 system-bar layout hardening added (device testing still required).
- [x] Remove duplicate documentation and verify README against actual behavior.
- [ ] Verify all navigation and settings shortcuts.
- [ ] Run a clean GitHub Actions build and confirm APK artifact exists.
- [x] Publish a concise test guide and known limitations.

## Safety scope
RAMFORGE is a monitoring and review utility. It does not bulk-clear app data/cache, force-stop processes, or disable/uninstall packages. Low app usage is only a prompt for manual review, never proof that an app is unnecessary.
