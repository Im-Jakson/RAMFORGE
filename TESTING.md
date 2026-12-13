# RAMFORGE — Quick Test Guide

## Install
1. Download the latest debug APK from the GitHub Actions artifact named `RAMFORGE-debug-v1.6.9`.
2. Extract the artifact ZIP and install the APK on an Android 8.0+ device.
3. If Android asks, allow installation from the file manager/browser you used. Only install APKs from this project's GitHub Actions artifact.

## Basic checks
- Open More → Language / Bahasa and switch Indonesian / English. Confirm the selection remains after closing and reopening the app.
- Check RAM and Storage screens in both languages; labels and warnings should match the selected language.
- Open Home and confirm RAM percentage and status are visible and update automatically.
- Open RAM and tap Refresh now.
- Open Apps; search by an app name and by a package name.
- Switch All, User, and System filters.
- Try A–Z, Most used, and Least used sorting.
- Tap Refresh and confirm the list returns without losing the selected search/filter/sort.
- Tap an app and confirm Android App Info opens.
- Open Storage and use Refresh statistics; confirm capacity/free-space values update.
- Test both Android Storage Settings shortcuts.
- Open More → Shizuku diagnostics. Confirm service and authorization status appear even when Shizuku is not installed.
- With Usage Access enabled, verify that launchable user apps with no returned UsageStats entry are treated as zero recorded minutes and appear in the Rarely used filter / Smart App Review. Review the suggestions manually; missing usage records can be incomplete.
- In Apps, select the Rarely used filter with Usage Access disabled. Open Usage Access settings, enable RAMFORGE, return to the app, and confirm the filter refreshes its seven-day records automatically and returns to the Rarely used app list.
- Open Apps → Smart App Review with Usage Access disabled. Open Usage Access settings, enable RAMFORGE, return to the app, and confirm it returns to Smart App Review (not the Rarely used app list) and refreshes its seven-day records.
- Repeat the two permission-return checks with Usage Access left disabled; confirm the correct screen remains visible and still offers the permission explanation.
- In Apps, open Essential device components and confirm recognized Android packages are shown as review-only; no disable action should exist.
- In Apps, open View process RAM usage. With Shizuku active and authorized, run diagnostics and inspect the PSS report. Values are estimates, not reclaimable RAM. If the Android output format differs, confirm a labeled fallback excerpt appears instead of an invented ranking.
- If Shizuku is available, start it and grant RAMFORGE permission. Run read-only diagnostics and confirm a report appears; no app state should be changed.
- Open Storage → choose a folder to scan. Confirm the file picker opens and file totals/largest/older-file lists appear.
- Start a scan on a folder containing many files. Confirm the checked-item counter increases during scanning and the progress indicator is visible; it intentionally does not show a percentage because the total is unknown.
- Tap Cancel scan. Confirm scanning stops and results found so far remain visible; no files are modified.

## Optional Usage Access checks
1. Open Apps → Smart App Review.
2. If desired, open Usage Access settings and enable RAMFORGE.
3. Return to RAMFORGE and re-check the report.
4. Confirm app usage times are presented as approximate recorded foreground time over seven days.
5. Compare the report with Android's own usage dashboard; records may be incomplete or delayed.

## Expected safety behavior
- RAMFORGE does not claim to increase physical RAM.
- It does not force-stop apps, bulk-clear cache/data, disable packages, or uninstall apps.
- Smart App Review results are manual-review suggestions only.
- Clearing app data can remove accounts, settings, downloads, and game progress; review it in Android Settings.
- File scanning is read-only and only inspects the folder tree explicitly authorized by the user.

## Report a problem
Include Android version, device model, RAMFORGE version, the screen/action that failed, and a screenshot if possible. Do not share private app data, account details, or personal notifications.
