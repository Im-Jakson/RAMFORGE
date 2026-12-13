# RAMFORGE
**Android System Manager · v1.6.2**

RAMFORGE is a lightweight Android utility for device-wide RAM monitoring, installed-app discovery, storage review, and optional Shizuku connectivity.

## Features in the current build
- **Live RAM dashboard:** refreshes device-wide available memory every 2.5 seconds while Home or RAM Monitor is open.
- **Availability status:** Very Comfortable (40%+ available), Moderate (20–39%), Critical (below 20%).
- **Visual memory meter:** percentage, progress indicator, available memory and estimated used memory.
- **Application analyzer:** search by app name or package name; filter All, User, and System apps; sort alphabetically or by recorded foreground use; display installed app icons and open Android App Info.
- **Per-app usage detail:** optionally shows approximate foreground time over the last seven days when Usage Access is enabled.
- **App list summary and refresh:** displays user/system app counts and lets you refresh the installed-app list.
- **Smart App Review:** optional Usage Access report for launchable user apps with under one minute of recorded foreground use in the last seven days, with app icons for easier identification. Suggestions are manual-review only.
- **Storage manager:** visual used-space meter, plus a user-selected folder scanner that reports largest and older files without deleting anything. Android folder-access restrictions apply.
- **Shizuku diagnostics and process PSS estimates:** uses the supported Shizuku UserService flow to request a read-only `dumpsys meminfo` report with an 8-second execution timeout and extract top process PSS estimates when permission is granted. ADB/shell access is not root; results depend on Android and Shizuku.
- **Device overview:** manufacturer, model, Android release and API level.
- **Quick guide:** built-in feature and safety overview.
- **Dark glass interface:** redesigned dashboard with a live circular RAM gauge, essential Android component guide, and Indonesian / English labels, translucent cards, device/storage summaries, recommendations, feature shortcuts, and floating bottom navigation.
- **Android 15 layout handling:** applies system-bar insets so content and navigation remain clear of status and gesture/navigation areas.
- **Settings fallback handling:** unsupported Android settings screens show a message instead of crashing the app.

## Important technical notes
- RAM readings are device-wide estimates from Android's ActivityManager.MemoryInfo. The 4 GB marketing capacity and memory reported by Android may differ because some memory is reserved.
- Per-app RAM attribution is not reliably available to ordinary apps on every Android version.
- The complete installed-app analyzer uses `QUERY_ALL_PACKAGES` so it can list user and system apps. This permission is needed for the core all-app inventory; distribution through Google Play would be subject to its package-visibility policy.
- Smart App Review requires the user to enable Android Usage Access manually. Usage records can be incomplete; low usage is not proof an app is unnecessary.
- Storage review opens Android Settings. RAMFORGE does not bulk-delete cache or app data.
- Shizuku is currently used for connection and permission status only. Direct package disable/enable is not included in this build.
- No aggressive background-process killer is provided. Android's memory manager already reclaims memory; repeated force-stopping can make apps reload and use more battery.

## Safe usage
1. Open Home or RAM to review available memory.
2. Use App Analyzer to search an app and inspect its Android App Info.
3. Optionally enable Usage Access and open Smart App Review. Treat every result as a suggestion to investigate, not an instruction to uninstall.
4. Review cache and app data separately in Android Settings. Clearing data can remove accounts, settings, downloads, and game progress.
5. If using Shizuku, install and start its official app separately, then grant RAMFORGE permission only if desired.
6. Do not disable unfamiliar system packages or core phone services.

## Build
GitHub Actions builds a debug APK on pushes to `main` and on manual workflow dispatch.

Latest artifact: `RAMFORGE-debug-v1.6.2`.
See [GitHub Actions](https://github.com/Im-Jakson/RAMFORGE/actions) and open the latest successful run to download the APK artifact.

## File scan limitations
- The file scanner uses Android's system folder picker and can inspect only the folder tree the user explicitly selects.
- On Android 11+, the system may block selecting storage roots, Downloads, `Android/data`, and `Android/obb`. The scanner is read-only and does not delete or modify files.

## Testing
See [TESTING.md](TESTING.md) for installation, feature checks, optional Usage Access testing, and safety expectations.

## Requirements
- Android 8.0+ (API 26+)
- JDK 17 for building
- Shizuku is optional

## Privacy
RAMFORGE does not upload installed-app lists or RAM readings and does not require an account.
