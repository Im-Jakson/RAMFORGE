# RAMFORGE
**Android System Manager · v1.0.0**

RAMFORGE is an Android utility focused on RAM visibility, installed-app review, storage settings shortcuts, and Shizuku connection status.

## Current v1.0.0 scope
- Device-wide available/used RAM estimate.
- RAM availability indicator: Very Comfortable (40% or more), Moderate (20–39%), Critical (below 20%).
- Installed application list with user/system labels.
- Opens Android App Info for per-app review.
- Opens Android storage and app-management settings.
- Shizuku service and permission status check.
- Quick guide and safety notes.

## Important limitations
- Android's memory manager controls process reclamation. Repeatedly force-stopping apps is not a reliable way to improve performance.
- Per-app RAM attribution is not exposed consistently on modern Android; the current monitor reports device-wide memory.
- v1.0.0 does not bulk-clear cache/data and does not yet execute package disable/enable commands through Shizuku.
- Clearing app data may erase accounts, settings, downloads, and game saves. Review each app in Android Settings.
- Do not disable system packages unless you know their purpose and have a recovery path.

## Build
GitHub Actions builds a debug APK on pushes to main and on manual workflow dispatch.
Artifact name: RAMFORGE-debug-v1.0.0.

## Requirements
- Android 8.0+ (API 26+)
- JDK 17 for building
- Shizuku app is optional; install and start it separately to use the connection-status screen.

## Privacy
RAMFORGE does not upload installed-app lists or RAM readings. It does not require an account.
