# RAMFORGE Development Roadmap

## Verified baseline — v1.5.1
- [x] v1.5.1 debug build completed successfully in GitHub Actions.
- [x] Debug APK artifact `RAMFORGE-debug-v1.5.1` confirmed (about 2.32 MB).
- [x] Android Lint report artifact `RAMFORGE-lint-v1.5.1` confirmed.
- [x] README and test guide aligned with the v1.5.1 artifact name.
- [ ] Install and test on a physical Android device (realme C51 / Android 15).

## v1.5.1 — Android 15 and QA hardening
- [x] Apply system-bar insets for edge-to-edge Android 15 layouts.
- [x] Add safe fallbacks for Android Settings intents.
- [x] Run Android Lint in CI and upload its report.
- [x] Add a manual APK test guide.
- [x] Verify clean v1.5.1 build, APK, and lint report.

## Historical baseline — v1.4.0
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
- [ ] Verify all navigation and settings shortcuts on a physical device.
- [x] Run a clean GitHub Actions build and confirm APK artifact exists.
- [x] Publish a concise test guide and known limitations.

## Safety scope
RAMFORGE is a monitoring and review utility. It does not bulk-clear app data/cache, force-stop processes, or disable/uninstall packages. Low app usage is only a prompt for manual review, never proof that an app is unnecessary.
