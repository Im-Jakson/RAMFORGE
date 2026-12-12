# RAMFORGE Development Roadmap

## Current verified baseline — v1.4.0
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
- [ ] Add app list sorting (name, most used, least used).
- [ ] Show per-app recorded foreground time when Usage Access is enabled.
- [ ] Show total/user/system app counts.
- [ ] Add an explicit refresh action for the installed-app list.
- [ ] Keep search/filter/sort selections stable while refreshing.
- [ ] Verify Android build and inspect uploaded APK artifact.

## Final readiness
- [ ] Review permission declarations and Android 15 compatibility.
- [ ] Remove duplicate documentation and verify README against actual behavior.
- [ ] Verify all navigation and settings shortcuts.
- [ ] Run a clean GitHub Actions build and confirm APK artifact exists.
- [ ] Publish a concise test guide and known limitations.

## Safety scope
RAMFORGE is a monitoring and review utility. It does not bulk-clear app data/cache, force-stop processes, or disable/uninstall packages. Low app usage is only a prompt for manual review, never proof that an app is unnecessary.
