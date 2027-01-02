# Prachir Release Notes

> [!IMPORTANT]
> ## **⚠️ IMPORTANT UPGRADE NOTICE: APP & PACKAGE RENAMED (`com.blocker` → `com.prachir`)**
>
> **Blocker is now Prachir, and its Android package ID has changed from `com.blocker` to `com.prachir`.**
>
> **Because the package ID changed, Android will NOT overwrite or upgrade your existing `com.blocker` installation automatically — installing this APK without removing the old app will leave TWO separate blocker apps on your phone and cause conflicts.**
>
> ### **Follow these 4 steps to upgrade safely without losing your settings:**
> 1. **BACK UP YOUR SETTINGS FIRST:** Open your existing **Blocker (`com.blocker`)** app → **Settings → Backup & Restore → Backup**, and save the `.json` backup file.
> 2. **TURN OFF PROTECTION & UNINSTALL THE OLD APP (`com.blocker`):** Complete any active lock/cooldown, disable **Device Admin** and **Accessibility** (if **Device Owner** was enabled, run `adb shell dpm remove-active-admin com.blocker/.BlockerDeviceAdminReceiver`), then **uninstall the old `com.blocker` app**.
> 3. **INSTALL PRACHIR (`com.prachir`):** Install the new `Prachir-release-1.0.8.0.apk`.
> 4. **RESTORE & RE-GRANT PERMISSIONS:** Open **Prachir**, re-grant Android permissions (**Accessibility**, **Overlay**, **Usage Access**, **Battery Optimization**, etc.), then go to **Settings → Backup & Restore → Restore** to load your saved `.json` backup.  
> *(Note: Optional ADB permission commands now use `com.prachir`, e.g. `adb shell pm grant com.prachir android.permission.WRITE_SECURE_SETTINGS` and `adb shell dpm set-device-owner com.prachir/.BlockerDeviceAdminReceiver`.)*

---

This document contains release notes, changelogs, and notable changes for all releases of Prachir (formerly Blocker).

---

## v1.0.8.0 (Current Production Release — Prachir Rebrand & Vivo/Cross-OEM Hardening)

**Version:** 1.0.8.0  
**Build:** `versionCode`: `1008316` debug / `1108316` release (`versionName`: `"1.0.8.0"`)  
**Platform:** Android 7.0+ (`minSdk 24` / `targetSdk 34`)  
**Package ID:** `com.prachir` *(migrated from `com.blocker` — see the **Important Upgrade Notice** at the top before installing)*  
**Release APK SHA-256:** `2c4b80a6b3c90ea930387530df226f63cfaabba1637ad4206ffb1909610471c0` (`5.36 MB`)

### Release Highlights:
- **Rebranded & Migrated Package ID to Prachir (`com.prachir`):**
  - Migrated Android `applicationId`, `namespace`, Kotlin/JNI packages, manifest components, build scripts, and documentation from `com.blocker` to **`com.prachir`**, alongside the visible app name (`Prachir`), wordmark (`P R A C H I R`), notifications, overlays, updater repository URLs (`shell-ninja/Prachir`), and support email subject.
- **LUNA Matte-Satin 3D Clay Theme:**
  - Migrated Dark and Light Clay design tokens to the **LUNA** palette (`#A7EBF2` Ice Cyan, `#54ACBF` Teal, `#26658C` Steel Blue, `#023859` Deep Ocean, `#011C40` Midnight Navy) while preserving the zero-blur matte-satin 3D Clay aesthetic and semantic status colors.
- **New Fortified-Shield App Icon + Adaptive Icons:**
  - Generated crisp Adaptive Icons (`ic_launcher_foreground.webp`, `ic_launcher_background.xml`, `ic_launcher_monochrome.xml`) plus legacy fallback mipmaps and in-app logo from `assets/prachir.png`.
- **Pre-Blockable Popular Games & Reels Catalog (with Exact Icons):**
  - Added a curated catalog (`PopularAppCatalog`) in the **Apps** screen with dedicated **Games** and **Reels** filter pills, displaying popular titles even when not installed so users can pre-block them before installing from Play Store without blocking the entire store.
  - Bundled 39 exact Play Store WebP icons (`ic_catalog_*.webp`) for popular games (PUBG MOBILE, BGMI, PUBG KR, Free Fire, Free Fire MAX, Mobile Legends, Call of Duty: Mobile, Roblox, Brawl Stars, Clash of Clans, Clash Royale, eFootball, EA SPORTS FC Mobile, Dream League Soccer, Genshin Impact, Minecraft, Among Us, Subway Surfers, Candy Crush Saga, 8 Ball Pool, Carrom Pool, Ludo King, Stumble Guys, Honor of Kings) and short-form/Reels apps (TikTok, TikTok Lite, Likee, Likee Lite, SnackVideo, Kwai, Snapchat, Moj, ShareChat, Josh, Chingari, rednote, VK Clips, Instagram, Facebook, YouTube).
  - Pre-blocked packages persist across restarts and backups, auto-sync to Device Owner suspension on install (`ACTION_PACKAGE_ADDED`), and show readable app names on blocked popups.
- **Stability & False "Settings App" Block Fixes:**
  - Removed `PermissionController` (`com.android.permissioncontroller`, `com.google.android.permissioncontroller`), `storagemanager`, and `managedprovisioning` from generic Settings-lock matching so runtime permission dialogs in games and video players no longer trigger `"Settings Locked"` kicks.
  - Tightened `OemPackageResolver`, `TamperKickDispatcher`, `AccessibilityService`, and C++ `blocker_engine.cpp` to stop matching generic substrings (`"settings"`, `"freezer"`, `"lool"`, `"scorpio"`) and restrict `MATCH_ALL` Settings discovery to system apps only.
  - Prevented transient OEM **Game Turbo / Game Assistant / Video Toolbox** overlay events (`miui.securitycenter`, `coloros.safecenter`, `oplus.safecenter`, `vivo.safecenter`, `iqoo.secure`, `transsion.phonemaster`) from kicking users out of foreground games or video streaming apps.
  - Stopped `appBlockWatchdog` and `appLimitWatchdog` from re-posting while the screen is off, eliminated duplicate screen-on watchdog chains, fixed stale `lastSettingsWindowClass` clearing order, replaced the shared unsynchronized `reusableCharBuffer` (`4096`) with a thread-safe `ThreadLocal<CharArray>(MAX_SCAN_CHARS)`, and fixed a thread leak in `BlockerStore.syncBinaryBlocklist`.
- **Keyword Accuracy (`cam`, `facial`, `nudealy`) & Performance:**
  - Retired bare standalone `"cam"` and `"facial"` triggers (fixing false positives on *"Open Cam"*, *"Facial unlock"*, *"Facial cleanser"*, etc.) while keeping explicit adult compounds active (`"sex cam"`, `"porn cam"`, `"camgirl"`, `"cum facial"`, `"facial abuse"`, `"sendnudes"`).
  - Added `"nude"` and other ambiguous short roots to `SUBSTRING_AMBIGUOUS_TOKENS` and enforced the same guard in host slug matching so benign names/words like `"nudealy"`, `"denude"`, `"nudealy.com"`, and `"facialcare.example"` are allowed while genuine adult terms stay blocked.
  - Added clean-screen content signature caching in `scanScreen`, cached compiled safe-compound regexes, and switched app/catalog icon loading to lazy on-demand `Dispatchers.IO` decoding with LRU caching (`AppIconCache`).
- **Vivo / iQOO `1m` Focus Timer & Accessibility Stability Fixes:**
  - Removed the duplicate foreground service notification ID `1001` collision from `BlockerAccessibilityService` (`BlockerForegroundService` now exclusively owns FGS notification `1001`) and replaced adaptive-icon `R.mipmap.ic_launcher` / `ic_lock_lock` small icons across all background, focus, device-admin, and watchdog notifications with monochrome 24dp vector `ic_shield_cyber` — preventing OEM SystemUI crashes that forced Accessibility off on Vivo/iQOO.
  - Replaced `finishAndRemoveTask()` in `MainActivity` background callbacks with `moveTaskToBack(true)` so leaving Prachir immediately after starting a Focus session does not trigger Vivo `com.vivo.pem` / `iManager`, ColorOS `Athena`, or MIUI task-reaper process kills.
  - Added clean `scanChannel` and `engineScope` re-initialization on Accessibility service rebind and introduced zero-disk-I/O volatile snapshot reads (`RuleSnapshotHolder.getFastInMemorySnapshot`) for `FocusEnforcer.evaluateMainThreadFastPath`, eliminating main-thread Binder/SharedPreferences stalls during focus transitions.
  - Added a multi-layer **Accessibility-Loss Anti-Uninstall Fallback** across `BlockerDeviceAdminReceiver` (`onDisableRequested` / `onDisabled`), `BlockerForegroundService` (`300ms` fast UsageStats + top-activity guard), and `AccessibilityPauseGuardService` to immediately lock down `PackageInstaller`, Vivo V-Appstore (`com.bbk.appstore`, `com.vivo.appstore`), Play Store, `DeviceAdminAdd`, App Info, and OEM Security Centers if Accessibility is ever disabled while Protection or Focus Mode is active (while preserving normal `Settings -> Accessibility` restoration).
- **Older Vivo & Android 7.0–15 Installation Compatibility (`minSdk 24`, v1+v2 Signing, Legacy Packaging):**
  - Lowered `minSdkVersion` from `26` (Android 8.0) to **`24` (Android 7.0 Nougat)** with `coreLibraryDesugaring` (`desugar_jdk_libs:2.0.4`) and added API `< 26` `TYPE_PHONE` overlay fallbacks (`TamperCurtainOverlay`, `AccessibilityPauseGuardService`).
  - Configured APK signing to **v1 + v2** (`enableV3Signing false`), enabled legacy native `.so` packaging (`useLegacyPackaging = true` -> `extractNativeLibs="true"`), excluded `META-INF/*.version` metadata, and removed Android 14 `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` tags from `BlockerAccessibilityService` so older Vivo Funtouch OS and legacy OEM package installers install cleanly.
- **Cross-OEM Hardening (Samsung One UI, Xiaomi HyperOS/MIUI, Oppo/Realme/OnePlus ColorOS, Huawei/Honor, Transsion XOS/HiOS):**
  - Expanded `PermissionFlowTracker.isAllowedGrantScreen` to allow OEM Device Care / Battery / AutoStart setup hosts (`com.samsung.android.lool`, `com.samsung.android.sm`, `com.coloros.safecenter`, `com.oplus.safecenter`, `com.coloros.oppoguardelf`, `com.iqoo.secure`, `com.vivo.permissionmanager`, `com.huawei.systemmanager`, `com.transsion.phonemaster`, etc.) during battery/autostart onboarding without weakening anti-tamper guards.
  - Expanded `ScopedTamperGuard.VERIFIED_INSTALLER_PACKAGES`, `SystemExemptions.APP_STORE_PACKAGES_LOWER`, `AccessibilityPauseGuardService`, and `BlockerNotificationListenerService.ESSENTIAL_EXEMPT_PACKAGES` across all major OEM package installers, app stores, dialers, clocks, SMS, and system security alerts.
- **Additional Fixes Included in v1.0.8.0:**
  - Added a **Prachir for PC (Linux & Windows)** card in **Settings** linking directly to [`github.com/shell-ninja/prachir-pc`](https://github.com/shell-ninja/prachir-pc) (with clipboard fallback).
  - Scoped anti-tamper protections strictly to `com.prachir` so the legacy `Blocker` app and other unrelated apps can be inspected and uninstalled cleanly.
  - Synced the blocked popup card (`BlockedFullPageOverlay`) directly with Prachir's in-app Light / Dark Luna Clay theme preference.
  - Added a strict Facebook Story Composer & Music Picker exemption (`FacebookReelsDetector`) so previewing music while creating a Story no longer triggers Reels blocking.

---

## v1.0.7.3

**Release Date:** December 24, 2026  
**Version:** 1.0.7.3  
**Build:** `versionCode`: `1007487` debug / `1107487` release (`versionName`: `"1.0.7.3"`)  
**Release SHA-256:** `c78c94781641bbe13dc61dc02de0c2b8836cd18f67b6b465e0d2283f8fb694b0`

### Release Highlights:
- **OriginOS 5 / Android 15 False-Positive Tamper Fixes (`ScopedTamperGuard`, `BlockerAccessibilityService`):**
  - Removed `com.android.systemui` from text-based tamper scanning and explicitly ignored `com.vivo.upslide`, `com.vivo.gamecube`, `com.vivo.gamespace`, IME/keyboard windows, `SeekBar` / brightness / volume sliders, and `TYPE_NOTIFICATION_STATE_CHANGED`.
  - Added `!PowerManager.isInteractive`, `KeyguardManager.isKeyguardLocked`, and 20-second post-boot grace gates, and required `rootInActiveWindow` to belong to an allowed Settings/Installer package.
- **Single-Interaction Multi-Stage Escalation Prevention (`AccessibilityPenaltyController`):**
  - Enforced a minimum **15-second** cooldown between strike increments and required leaving and re-entering a verified tamper target before escalating to a higher penalty stage or Stage 4 Total Focus Mode.
- **Hard-Whitelisted Phone, Contacts & Telecom (`OemPackageResolver`, `SystemExemptions`):**
  - Added `EMERGENCY_AND_COMMS_ALLOWLIST` (dynamic default dialer, `ACTION_DIAL`, `ContactsContract.Contacts.CONTENT_URI`, plus Stock & Vivo/iQOO OriginOS fallbacks) across Focus Mode, Stage 4 Total Focus Mode, Accessibility blocking, and `UsageStatsManager` fallback.
- **Tamper Diagnostic History (Settings UI + Export):**
  - Persists the last 50 tamper detections/penalties locally and adds a **Tamper Diagnostic History** card in Settings with one-tap **Copy Diagnostics** (device brand/model, Android SDK, `v1.0.7.3`).
- **Customizable Blocked Popup Message & Synced Countdown (`BlockedFullPageOverlay`, `SettingsScreen`):**
  - Added **Blocked Popup Message** settings: **Islamic Messages** (default) or **Custom Message** (custom heading up to 60 chars + custom body up to 200 chars with religion-neutral fallbacks `"Stay Focused"` / `"This app or content is blocked."`), plus configurable duration (`2s`–`30s`, default `5s`).
  - Synchronized both the popup progress bar and seconds countdown to a single monotonic clock (`33 ms` tick) dismissing only when `remainingMs <= 0L`.
- **Vivo/iQOO Play Store Focus Guard:**
  - Enforced `com.android.vending` detection in both `BlockerAccessibilityService` and `BlockerForegroundService` (`UsageStatsManager` fallback) during Focus Mode on Vivo/iQOO devices, activating the 15-minute `com.android.settings` lock and triggering `AccessibilityAutoRestoreWatchdog`.
- **Custom URL Daily Usage Limits (`SiteUsageLimit`, `BlocklistScreen`, `BlockerAccessibilityService`):**
  - Added a **Site Usage Limits** card on the **Web** page to cap daily time on specific allowed domains or paths (e.g., `wikipedia.org`, `reddit.com/r/linux`) with `15m` / `30m` / `1h` presets, live progress bars, `Active` / `Blocked Today` badges, and automatic local-midnight reset.
  - Tracks active browser time via `SystemClock.elapsedRealtime()` (pausing and flushing on navigation, app switch, or screen-off) with normalized scheme-less subdomain matching (`wikipedia.org` -> `en.wikipedia.org`, `en.m.wikipedia.org`), locks active timers against editing/deletion/subdomain-conflict overwrites, and blocks the site for the rest of the day once the limit is reached.
  - Added a persisted **24-hour timed delete** button (confirmation dialog, live countdown badge, **Cancel** button, and automatic deletion on expiry) while keeping the limit enforced during the countdown.
- **Unconditional System Settings Lock During Focus Mode:**
  - Hard-locks `com.android.settings` (and Vivo/iQOO settings/permission packages) across both `BlockerAccessibilityService` and `UsageStatsManager` fallback during **any** active Focus Mode session, ignoring user allowlist exclusions and marking Settings as **System Locked** in the Focus Mode app pickers.
  - Preserves the Vivo/iQOO Play Store guard (`maxOf(focusEndTimeMillis, now + 15m)` Settings lock + `AccessibilityAutoRestoreWatchdog`) and `EMERGENCY_AND_COMMS_ALLOWLIST` (Phone, Dialer, Contacts, InCallUI, SOS).
- **Halfway Notification Toast for Custom URL Limits (`SiteLimitHalfwayToastOverlay`):**
  - Displays a non-blocking, auto-dismissing (`4s`) top-of-screen `TYPE_ACCESSIBILITY_OVERLAY` toast pill once per day when active browsing reaches 50% of a custom URL's daily limit (e.g., `"Halfway on wikipedia.org • 30s left today"`), resetting automatically at local midnight.
- **Direct Boot Post-Reboot Protection & Thin Startup (`DirectBootState`, `BootReceiver`, `MainApplication`):**
  - Added `android:directBootAware="true"` to `BlockerAccessibilityService`, `BootReceiver`, and `ProtectionWatchdogService` with a Device-Protected Storage mirror (`DirectBootState`) for minimal lock flags, safe `LOCKED_BOOT_COMPLETED` / `USER_UNLOCKED` / `BOOT_COMPLETED` handling, `ForegroundServiceStartNotAllowedException` guards, and thin cold-start initialization on `Dispatchers.IO`.
  - Removed the 20-second post-boot suppression of verified Settings/Installer tamper checks (while keeping `com.android.systemui`, Keyguard, and screen-off ignored) and added a compact, dismissible **Background Reliability Warning** card in Settings with one-tap **Unrestricted Battery** and **OEM Autostart** actions.
- **3D Clay Gradient Bottom Navigation & Email Support (`BlockerAppRoot`, `SettingsScreen`):**
  - Replaced monochrome bottom navigation bar icons with crisp, un-tinted 24dp multi-stop 3D clay gradient `VectorDrawable` XMLs (`1.0f` active / `0.72f` inactive alpha).
  - Replaced WhatsApp contact with **Email Support** (`shellninja.sh@gmail.com`), featuring a 3D clay coral-red envelope icon (`ic_mail_3d.xml`), pre-filled `ACTION_SENDTO` `mailto:` intent with device/Android/app version info, and safe clipboard fallback.
- **50% & 75% Non-Blocking URL Warnings (`SiteUsageLimit`, `SiteLimitHalfwayToastOverlay`):**
  - Added `seventyFiveNotifiedToday` (default `false`, reset at local midnight) and non-blocking top `TYPE_ACCESSIBILITY_OVERLAY` toast alerts at both **50%** and **75%** of a custom URL's daily limit without stacking on the same tick.
- **Local Weekly Insights (`WeeklyInsightsStore`, `HomeScreen`):**
  - Added rolling 7-day local insights tracking (`blocksPrevented`, `siteLimitHits`, `focusSessionCompleted`, time-of-day buckets, `focusStreakDays`, `peakRiskTime`).
  - Added a **Weekly Insights** clay card on Home with 3 KPI tiles (`Blocks (7d)`, `Focus Streak`, `Peak Risk Time`), **Top 3 Limited Sites**, and **Blocked Attempts by Time of Day** horizontal progress bars.
- **Persistent Light / Dark / System Theme & Compact Health Strip (`BlockerTheme`, `SettingsScreen`, `HomeScreen`):**
  - Added a persistent **Appearance** (`Light` | `Dark` | `System`) segmented toggle in Settings plus a sun/moon quick toggle in `BrandTopBar`, syncing edge-to-edge system bars and zero-blur Light/Dark 3D clay surfaces.
  - Consolidated the Home health strip into one horizontal pill row (`Accessibility`, `Battery`, `Autostart`, `Overlay`) collapsing into **All Protections Active** when all 4 are active.

---