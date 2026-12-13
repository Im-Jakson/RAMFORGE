# RAMFORGE
**Android System Manager · v1.7.1**

RAMFORGE is a lightweight Android utility for device-wide RAM monitoring, installed-app discovery, storage review, and optional Shizuku diagnostics.

## Features in the current build

- **Usage permission refresh:** refreshes seven-day Usage Access records when returning from Android settings, so the rarely-used filter and Smart App Review can show updated results without restarting the app.
- **Live RAM dashboard:** refreshes device-wide available memory every 2.5 seconds while Home or RAM Monitor is open.
- **Availability status:** Very Comfortable (40%+ available), Moderate (20–39%), Critical (below 20%).
- **Visual memory meter:** percentage, progress indicator, available memory and estimated used memory.
- **Application analyzer:** search by app name or package name; filter All, User, and System apps; sort alphabetically or by recorded foreground use; display installed app icons and open Android App Info.
- **Per-app usage detail:** optionally shows approximate foreground time over the last seven days when Usage Access is enabled.
- **Smart App Review:** optional Usage Access report for launchable user apps with under one minute of recorded foreground use in the last seven days. Suggestions are manual-review only.
- **Storage manager:** visual used-space meter, manual statistics refresh, and a user-selected folder scanner that reports largest and older files without deleting anything. Long scans show a live item counter and indeterminate progress indicator, can be cancelled, and retain results found so far.
- **Shizuku diagnostics and process PSS estimates:** uses the Shizuku UserService flow to request a read-only `dumpsys meminfo` report and extract process PSS estimates when permission is granted. The parser accepts common K/KB/MB row units and shows a clearly labeled raw excerpt if the Android output format is not recognized. Execution is time-limited; results depend on Android and Shizuku.
- **Device overview:** manufacturer, model, Android release and API level.
- **Quick guide:** built-in feature and safety overview.
- **Custom RAMFORGE launcher icon:** original dark-glass blue processor-and-brush identity, registered as the Android launcher and round icon.
- **Dark glass interface:** glass-style dashboard, floating bottom navigation, essential Android component guide, and Indonesian / English labels.
- **Android 15 layout handling:** applies system-bar insets so content and navigation remain clear of status and gesture/navigation areas.
- **Settings fallback handling:** unsupported Android settings screens show a message instead of crashing the app.

## Important technical notes
- RAM readings use Android's `ActivityManager.MemoryInfo`. They are device-wide estimates; they do not show how much memory can safely be reclaimed.
- Per-app RAM attribution is not reliably available to ordinary apps on every Android version. Shizuku PSS output is an estimate and may vary by Android build.
- The complete installed-app analyzer uses `QUERY_ALL_PACKAGES` so it can list user and system apps. Distribution through Google Play would be subject to its package-visibility policy.
- Smart App Review requires the user to enable Android Usage Access manually. Usage records can be incomplete; low usage is not proof an app is unnecessary.
- The file scanner uses Android's system folder picker and can inspect only a folder tree the user explicitly selects. Android may restrict access to some locations, including `Android/data` and `Android/obb`.
- RAMFORGE does not bulk-delete cache or app data, force-stop apps, or disable/uninstall packages.
- Shizuku is optional. Diagnostics are read-only and require explicit authorization.

## Safe usage
1. Open Home or RAM to review available memory.
2. Use App Analyzer to search an app and inspect its Android App Info.
3. Optionally enable Usage Access and open Smart App Review. Treat every result as a suggestion to investigate, not an instruction to uninstall.
4. Open Storage, refresh statistics, or select a folder for a read-only scan. Cancel a long scan whenever needed.
5. Review cache and app data separately in Android Settings. Clearing data can remove accounts, settings, downloads, and game progress.
6. If using Shizuku, install and start its official app separately, then grant RAMFORGE permission only if desired.

## Build
GitHub Actions builds a debug APK on pushes to `main` and on manual workflow dispatch.

Latest artifact: `RAMFORGE-debug-v1.6.9`.
See [GitHub Actions](https://github.com/Im-Jakson/RAMFORGE/actions) and open the latest successful run to download the APK artifact.

## Testing
See [TESTING.md](TESTING.md) for installation, feature checks, optional Usage Access testing, and safety expectations.

## Requirements
- Android 8.0+ (API 26+)
- JDK 17 for building
- Shizuku is optional

## Privacy
RAMFORGE does not upload installed-app lists or RAM readings and does not require an account.
