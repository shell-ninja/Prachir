package com.prachir

/**
 * Pure, framework-free anti-tamper evaluation engine shared by BlockerAccessibilityService
 * and JUnit unit tests. Enforces Rules A-F cleanly with zero debouncing and strict
 * isolation to verified System Settings & PackageInstaller packages.
 */
object ScopedTamperGuard {

    const val EVENT_VIEW_CLICKED = 1
    const val EVENT_VIEW_FOCUSED = 8
    const val EVENT_WINDOW_STATE_CHANGED = 32
    const val EVENT_NOTIFICATION_STATE_CHANGED = 64
    const val EVENT_WINDOW_CONTENT_CHANGED = 2048

    const val WINDOW_TYPE_INPUT_METHOD = 2
    const val WINDOW_TYPE_SYSTEM = 3

    val VERIFIED_SYSTEM_SETTINGS_PACKAGES = setOf(
        "com.android.settings",
        "com.transsion.settings",
        "com.transsion.ossettingsext",
        "com.transsion.appmanager",
        "com.transsion.phonemaster",
        "com.transsion.phonemanager",
        "com.samsung.android.settings",
        "com.miui.settings",
        "com.miui.securitycenter",
        "com.coloros.settings",
        "com.coloros.safecenter",
        "com.oplus.settings",
        "com.oplus.safecenter",
        "com.vivo.settings",
        "com.vivo.safecenter",
        "com.iqoo.secure",
        "com.huawei.settings",
        "com.huawei.systemmanager",
        "com.hihonor.systemmanager",
        "com.oneplus.settings",
        "com.google.android.settings.intelligence"
    )

    val VERIFIED_INSTALLER_PACKAGES = setOf(
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
        "com.samsung.android.packageinstaller",
        "com.miui.packageinstaller",
        "com.vivo.packageinstaller",
        "com.oppo.packageinstaller",
        "com.oneplus.packageinstaller",
        "com.oplus.packageinstaller",
        "com.oplus.appdetail",
        "com.coloros.appdetail",
        "com.huawei.packageinstaller",
        "com.hihonor.packageinstaller",
        "com.transsion.packageinstaller"
    )

    val IGNORED_TAMPER_PACKAGES = setOf(
        "com.android.systemui",
        "com.vivo.upslide",
        "com.vivo.gamecube",
        "com.vivo.gamespace"
    )

    val EXPLICIT_SYSTEM_TAMPER_PACKAGES = setOf(
        "com.android.settings",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.vivo.permissionmanager",
        "com.iqoo.secure"
    ) + VERIFIED_SYSTEM_SETTINGS_PACKAGES + VERIFIED_INSTALLER_PACKAGES

    const val POST_SETUP_GRACE_WINDOW_MS = 20_000L
    const val POST_BOOT_GRACE_WINDOW_MS = 20_000L

    fun hasApkFileReference(textLower: String): Boolean = ".apk" in textLower

    fun isIgnoredTamperEventPure(
        eventType: Int,
        eventPkg: String?,
        rootPkg: String?,
        className: String = "",
        windowType: Int = -1,
        isImeWindow: Boolean = false
    ): Boolean {
        if (eventType == EVENT_NOTIFICATION_STATE_CHANGED) return true
        if (isImeWindow) return true
        if (windowType == WINDOW_TYPE_SYSTEM || windowType == WINDOW_TYPE_INPUT_METHOD) return true
        val e = eventPkg?.trim()?.lowercase().orEmpty()
        val r = rootPkg?.trim()?.lowercase().orEmpty()
        if (e in IGNORED_TAMPER_PACKAGES || r in IGNORED_TAMPER_PACKAGES) return true
        val clsLower = className.lowercase()
        if ("seekbar" in clsLower || "volumeslider" in clsLower || "brightnessslider" in clsLower || "inputmethod" in clsLower) {
            return true
        }
        return false
    }

    fun isExplicitSystemTamperHost(
        eventPkg: String?,
        rootPkg: String?,
        className: String = "",
        textLower: String = ""
    ): Boolean {
        val r = rootPkg?.trim()?.lowercase().orEmpty()
        val e = eventPkg?.trim()?.lowercase().orEmpty()
        if (r in IGNORED_TAMPER_PACKAGES || e in IGNORED_TAMPER_PACKAGES) return false
        val clsLower = className.lowercase()
        if ("seekbar" in clsLower || "volumeslider" in clsLower || "brightnessslider" in clsLower) return false
        val active = if (r.isNotEmpty()) r else e
        if (active.isEmpty() || active !in EXPLICIT_SYSTEM_TAMPER_PACKAGES) return false
        return true
    }

    fun hasActionableTamperControl(textLower: String): Boolean {
        return "uninstall" in textLower ||
            "force stop" in textLower ||
            "deactivate" in textLower ||
            "turn off" in textLower ||
            "disable" in textLower ||
            "clear data" in textLower ||
            "আনইনস্টল" in textLower
    }

    fun isTamperEngineArmedPure(
        isSetupComplete: Boolean,
        isProtectionActive: Boolean,
        hasExitedSettingsSinceConnect: Boolean,
        elapsedSinceConnectMs: Long,
        postSetupGraceWindowMs: Long = POST_SETUP_GRACE_WINDOW_MS,
        @Suppress("UNUSED_PARAMETER") elapsedRealtimeMs: Long = POST_BOOT_GRACE_WINDOW_MS
    ): Boolean {
        if (!isSetupComplete || !isProtectionActive) return false
        return hasExitedSettingsSinceConnect || elapsedSinceConnectMs >= postSetupGraceWindowMs
    }

    enum class TamperRule {
        RULE_A_APP_INFO,
        RULE_B_UNINSTALL,
        RULE_C_ACCESSIBILITY,
        RULE_D_DEVICE_ADMIN,
        RULE_E_DATE_TIME,
        RULE_F_DEBUGGING
    }

    data class TamperEvalInput(
        val isDebugBuild: Boolean,
        val isProtectionActive: Boolean,
        val isDeviceOwnerLocked: Boolean = false,
        val isDeviceAdminActive: Boolean = false,
        val isFilteringPaused: Boolean = false,
        val isAdbSetupWindowActive: Boolean = false,
        val isGrantWindowAllowed: Boolean = false,
        val eventPackage: String,
        val rootPackage: String = eventPackage,
        val eventType: Int = EVENT_WINDOW_STATE_CHANGED,
        val className: String = "",
        val windowTitle: String = "",
        val nodeText: String = "",
        val clickedText: String = "",
        val appPackage: String = "com.prachir",
        val appLabel: String = "Prachir"
    )

    sealed class TamperDecision {
        object Allow : TamperDecision()
        data class Block(val rule: TamperRule) : TamperDecision()

        val isBlocked: Boolean get() = this is Block
    }

    fun isVerifiedSettingsPackage(pkg: String?): Boolean {
        val p = pkg?.trim()?.lowercase().orEmpty()
        if (p.isEmpty()) return false
        return p in VERIFIED_SYSTEM_SETTINGS_PACKAGES
    }

    fun isVerifiedInstallerPackage(pkg: String?): Boolean {
        val p = pkg?.trim()?.lowercase().orEmpty()
        if (p.isEmpty()) return false
        return p in VERIFIED_INSTALLER_PACKAGES
    }

    private fun mentionsSelf(textLower: String, appLabelLower: String, appPkgLower: String): Boolean {
        if (textLower.isEmpty()) return false
        return "prachir" in textLower ||
            "com.prachir" in textLower ||
            "প্রাচীর" in textLower ||
            (appPkgLower.isNotEmpty() && appPkgLower in textLower) ||
            (appLabelLower.isNotEmpty() && appLabelLower in textLower)
    }

    private fun isMainSettingsRootDashboard(nodeTextLower: String, classNameLower: String): Boolean {
        if ("accessibilitysettings" in classNameLower ||
            "toggleaccessibilityservice" in classNameLower ||
            "accessibilitydetails" in classNameLower ||
            "installedservices" in classNameLower ||
            "accessibilityshortcut" in classNameLower ||
            "accessibilityservicewarning" in classNameLower ||
            "togglefeaturepreferencefragment" in classNameLower
        ) {
            return false
        }
        val hasInnerA11yContent = "downloaded apps" in nodeTextLower ||
            "downloaded services" in nodeTextLower ||
            "installed services" in nodeTextLower ||
            "accessibility services" in nodeTextLower ||
            "screen readers" in nodeTextLower ||
            "talkback" in nodeTextLower ||
            "select to speak" in nodeTextLower ||
            "switch access" in nodeTextLower ||
            "color and motion" in nodeTextLower ||
            "interaction controls" in nodeTextLower ||
            "accessibility shortcuts" in nodeTextLower ||
            "more downloaded services" in nodeTextLower ||
            "accessibility menu" in nodeTextLower ||
            "use prachir" in nodeTextLower ||
            "stop prachir" in nodeTextLower ||
            "turn off prachir" in nodeTextLower ||
            "turning off prachir" in nodeTextLower ||
            "প্রাচীর ব্যবহার" in nodeTextLower
        if (hasInnerA11yContent) return false

        var rootCategories = 0
        for (token in listOf(
            "network & internet", "wi-fi", "wifi", "connections", "connected devices",
            "sounds and vibration", "sound & vibration", "notifications", "display",
            "wallpaper", "wallpaper and style", "lock screen", "security & privacy",
            "security and privacy", "device care", "general management", "additional settings",
            "special function", "battery", "storage", "about phone", "about device",
            "my phone", "digital wellbeing", "passwords & accounts"
        )) {
            if (token in nodeTextLower) {
                rootCategories++
                if (rootCategories >= 2) return true
            }
        }
        return "settingshomepageactivity" in classNameLower || "toplevelsettings" in classNameLower ||
            "homepageactivity" in classNameLower
    }

    fun isStopAccessibilityConfirmation(combinedLower: String, appLabelLower: String = "prachir"): Boolean {
        val nameLower = appLabelLower.trim().lowercase().ifEmpty { "prachir" }
        val mentions = "prachir" in combinedLower || "প্রাচীর" in combinedLower || nameLower in combinedLower
        if (!mentions) return false
        return "stop prachir" in combinedLower ||
            "turn off prachir" in combinedLower ||
            "turning off prachir" in combinedLower ||
            "stop $nameLower" in combinedLower ||
            "turn off $nameLower" in combinedLower ||
            "turning off $nameLower" in combinedLower ||
            ("বন্ধ" in combinedLower && ("accessibility" in combinedLower || "অ্যাক্সেসিবিলিটি" in combinedLower)) ||
            "stop service" in combinedLower ||
            (("stop" in combinedLower || "turn off" in combinedLower || "disable" in combinedLower) &&
                ("service" in combinedLower || "accessibility" in combinedLower))
    }

    /**
     * Detects Prachir's own Accessibility detail/toggle page and "Stop Prachir" confirmation dialogs,
     * while NEVER blocking the top-level Accessibility menu, Downloaded apps list, or unrelated apps
     * (including legacy Blocker).
     */
    fun isAccessibilitySettingsPage(
        classNameLower: String,
        titleLower: String,
        nodeTextLower: String,
        appLabelLower: String = "prachir",
        appPkgLower: String = "com.prachir"
    ): Boolean {
        val combined = "$titleLower $nodeTextLower".trim()
        if ("device admin" in combined || "device administrator" in combined || "admin app" in combined) {
            return false
        }
        if (isMainSettingsRootDashboard(nodeTextLower, classNameLower)) {
            return false
        }

        if (isStopAccessibilityConfirmation(combined, appLabelLower)) {
            return true
        }

        if (!mentionsSelf(combined, appLabelLower, appPkgLower)) {
            return false
        }

        if (isAccessibilityMainList(combined, appLabelLower)) {
            return false
        }

        val hasDetailA11yClass = "toggleaccessibilityservice" in classNameLower ||
            "accessibilitydetails" in classNameLower ||
            "accessibilityservicewarning" in classNameLower ||
            "togglefeaturepreferencefragment" in classNameLower

        val nameLower = appLabelLower.trim().lowercase().ifEmpty { "prachir" }
        val hasSelfToggleControl = "use prachir" in combined ||
            "use $nameLower" in combined ||
            "prachir shortcut" in combined ||
            "$nameLower shortcut" in combined ||
            "প্রাচীর ব্যবহার" in combined ||
            "use service" in combined

        val isAppInfoClass = "installedappdetails" in classNameLower ||
            "applicationdetails" in classNameLower ||
            "appinfo" in classNameLower
        if (isAppInfoClass && !hasSelfToggleControl) {
            return false
        }

        val trimmedTitle = titleLower.trim()
        val hasSelfA11yHeader = mentionsSelf(trimmedTitle, appLabelLower, appPkgLower) &&
            ("use " in combined || "shortcut" in combined || "accessibility" in combined || hasDetailA11yClass)

        return hasDetailA11yClass || hasSelfToggleControl || hasSelfA11yHeader
    }

    /**
     * Layer 1 tap-level 0 ms pre-emption: blocks tapping Prachir's row or inline toggle inside
     * Accessibility / Downloaded apps / Installed services, or "Use Prachir" / "Stop Prachir" dialogs,
     * while allowing browsing top-level Accessibility menus and managing unrelated apps (like Blocker).
     */
    fun isBlockedAccessibilityTap(
        clickedTextLower: String,
        windowContextLower: String = "",
        appLabelLower: String = "prachir",
        appPkgLower: String = "com.prachir"
    ): Boolean {
        val raw = clickedTextLower.trim().lowercase()
        if (raw.isEmpty()) return false

        val nameLower = appLabelLower.trim().lowercase().ifEmpty { "prachir" }
        if ("use prachir" in raw || "use $nameLower" in raw ||
            "প্রাচীর ব্যবহার" in raw ||
            isStopAccessibilityConfirmation(raw, nameLower)
        ) {
            return true
        }

        val ctx = windowContextLower.lowercase()
        val inA11yContext = "accessibility" in ctx ||
            "অ্যাক্সেসিবিলিটি" in ctx ||
            "downloaded apps" in ctx ||
            "downloaded services" in ctx ||
            "installed services" in ctx ||
            "accessibilityservices" in ctx ||
            "installedservices" in ctx ||
            "toggleaccessibilityservice" in ctx ||
            "accessibilitydetails" in ctx ||
            "togglefeaturepreferencefragment" in ctx

        return inA11yContext && mentionsSelf(raw, nameLower, appPkgLower)
    }

    private fun isAccessibilityMainList(combinedLower: String, appLabelLower: String = "prachir"): Boolean {
        val nameLower = appLabelLower.trim().lowercase().ifEmpty { "prachir" }
        val hasListHeader = "downloaded apps" in combinedLower ||
            "downloaded services" in combinedLower ||
            "installed apps" in combinedLower ||
            "installed services" in combinedLower ||
            "interaction controls" in combinedLower ||
            "system controls" in combinedLower ||
            "screen readers" in combinedLower ||
            "accessibility shortcuts" in combinedLower ||
            "more downloaded services" in combinedLower ||
            "talkback" in combinedLower ||
            "select to speak" in combinedLower ||
            "switch access" in combinedLower
        val hasDetailControl = "use prachir" in combinedLower ||
            "use $nameLower" in combinedLower ||
            "প্রাচীর ব্যবহার" in combinedLower ||
            isStopAccessibilityConfirmation(combinedLower, nameLower)
        return hasListHeader && !hasDetailControl
    }

    fun isResetAppPreferencesConfirmation(combinedLower: String): Boolean {
        if ("erase all data" in combinedLower || "factory reset" in combinedLower || "reset wi-fi" in combinedLower) {
            return false
        }
        val hasResetPrefsTitle = "reset app preferences" in combinedLower ||
            ("reset apps" in combinedLower && ("preferences" in combinedLower || "disabled" in combinedLower || "background data" in combinedLower || "permission" in combinedLower))
        if (!hasResetPrefsTitle) return false
        return "this will reset" in combinedLower ||
            "all preferences" in combinedLower ||
            "reset apps" in combinedLower ||
            "disabled apps" in combinedLower ||
            "background data" in combinedLower ||
            "cancel" in combinedLower ||
            "reset app preferences?" in combinedLower
    }

    fun isThirdPartyUninstallBlockerDialog(
        combinedLower: String,
        classNameLower: String = "",
        appLabelLower: String = "prachir",
        appPkgLower: String = "com.prachir"
    ): Boolean {
        if (!mentionsSelf(combinedLower, appLabelLower, appPkgLower)) return false
        val isUpdateOrInstall = "do you want to update" in combinedLower ||
            "update this app" in combinedLower ||
            "app installed" in combinedLower ||
            "updating" in combinedLower ||
            "staging" in combinedLower ||
            "আপডেট" in combinedLower
        if (isUpdateOrInstall && "uninstall" !in combinedLower && "আনইনস্টল" !in combinedLower) {
            return false
        }
        val hasExplicitUninstallPrompt = "do you want to uninstall" in combinedLower ||
            "uninstall this app" in combinedLower ||
            
            "uninstall $appLabelLower" in combinedLower ||
            
            
            "আনইনস্টল করতে চান" in combinedLower ||
            (("uninstall" in combinedLower || "আনইনস্টল" in combinedLower) &&
                ("cancel" in combinedLower || "ok" in combinedLower || "confirm" in combinedLower || "dialog" in classNameLower || "alert" in classNameLower))
        return hasExplicitUninstallPrompt
    }

    fun isDeviceAdminDeactivateConfirmation(
        combinedLower: String,
        appLabelLower: String = "prachir",
        appPkgLower: String = "com.prachir"
    ): Boolean {
        if (!mentionsSelf(combinedLower, appLabelLower, appPkgLower)) return false
        return "deactivate this device admin" in combinedLower ||
            "deactivate this device administrator" in combinedLower ||
            "deactivate & uninstall" in combinedLower ||
            
            "deactivate $appLabelLower" in combinedLower ||
            "deactivate admin app" in combinedLower ||
            "remove active admin" in combinedLower ||
            ("deactivate" in combinedLower && ("cancel" in combinedLower || "uninstall" in combinedLower || "confirm" in combinedLower))
    }

    fun isDeviceAdminListContext(contextLower: String): Boolean =
        "deviceadminsettings" in contextLower ||
            "device admin app" in contextLower ||
            "device administrators" in contextLower ||
            "phone administrators" in contextLower

    fun isBlockedDeviceAdminTap(
        clickedTextLower: String,
        windowContextLower: String = "",
        appLabelLower: String = "prachir",
        appPkgLower: String = "com.prachir"
    ): Boolean {
        val clicked = clickedTextLower.trim()
        if (clicked.isEmpty()) return false
        val combined = "$clicked $windowContextLower".trim()
        val hasDeactivateAction = "deactivate this device admin" in clicked ||
            "deactivate this device administrator" in clicked ||
            "deactivate & uninstall" in clicked ||
            "remove active admin" in clicked ||
            clicked == "deactivate" ||
            
            "নিষ্ক্রিয়" in clicked
        if (hasDeactivateAction && mentionsSelf(combined, appLabelLower, appPkgLower)) {
            return true
        }
        return isDeviceAdminListContext(windowContextLower) &&
            mentionsSelf(clicked, appLabelLower, appPkgLower)
    }

    fun isAppInfoDestructiveDialog(
        combinedLower: String,
        appLabelLower: String = "prachir",
        appPkgLower: String = "com.prachir"
    ): Boolean {
        if (!mentionsSelf(combinedLower, appLabelLower, appPkgLower)) return false
        return "force stop?" in combinedLower ||
            "if you force stop an app, it may misbehave" in combinedLower ||
            "if you force stop" in combinedLower ||
            "do you want to uninstall this app" in combinedLower ||
            "do you want to uninstall" in combinedLower ||
            "delete app data" in combinedLower ||
            "clear storage?" in combinedLower ||
            "clear all data?" in combinedLower
    }

    fun isAppInfoListContext(contextLower: String, classNameLower: String): Boolean =
        "all apps" in contextLower ||
            "app info" in contextLower ||
            "app management" in contextLower ||
            "manage apps" in contextLower ||
            "installed apps" in contextLower ||
            "apps & notifications" in contextLower ||
            "manageapplications" in classNameLower ||
            "applicationlist" in classNameLower ||
            ("apps" in contextLower && ("search apps" in contextLower || "see all" in contextLower || "recently opened" in contextLower))

    fun isBlockedAppInfoTap(
        clickedTextLower: String,
        windowContextLower: String = "",
        classNameLower: String = "",
        appLabelLower: String = "prachir",
        appPkgLower: String = "com.prachir"
    ): Boolean {
        val clicked = clickedTextLower.trim()
        if (clicked.isEmpty()) return false
        if (isAccessibilityMainList(windowContextLower, appLabelLower)) return false

        val combined = "$clicked $windowContextLower $classNameLower".trim()
        // Case 1: Tapping Blocker row inside Apps / All apps / Manage apps / App management list
        if (mentionsSelf(clicked, appLabelLower, appPkgLower) &&
            isAppInfoListContext(windowContextLower, classNameLower)
        ) {
            return true
        }
        // Case 2: Tapping Force stop / Uninstall / Storage & cache / Clear storage / Clear data on Blocker App Info
        val hasAppInfoActionTap = "force stop" in clicked ||
            "uninstall" in clicked ||
            "storage & cache" in clicked ||
            "clear storage" in clicked ||
            "clear data" in clicked ||
            "manage space" in clicked ||
            "delete app data" in clicked ||
            clicked == "disable" ||
            "আনইনস্টল" in clicked
        return hasAppInfoActionTap && mentionsSelf(combined, appLabelLower, appPkgLower)
    }

    fun isAppInfoBlockerPage(
        classNameLower: String,
        combinedTextLower: String,
        appLabelLower: String = "prachir",
        appPkgLower: String = "com.prachir"
    ): Boolean {
        if (!mentionsSelf(combinedTextLower, appLabelLower, appPkgLower)) return false
        if (isAppInfoDestructiveDialog(combinedTextLower, appLabelLower, appPkgLower)) return true

        val isKnownAppInfoClass = "installedappdetails" in classNameLower ||
            "installedappdetailstop" in classNameLower ||
            "appinfodashboardfragment" in classNameLower ||
            "applicationsstorageactivity" in classNameLower ||
            "storageuse" in classNameLower ||
            "managepermissionsactivity" in classNameLower ||
            "applicationdetails" in classNameLower ||
            "appinfo" in classNameLower

        val hasStrongDetailControl = "force stop" in combinedTextLower ||
            "uninstall" in combinedTextLower ||
            "disable" in combinedTextLower ||
            "storage & cache" in combinedTextLower ||
            "clear storage" in combinedTextLower ||
            "clear data" in combinedTextLower ||
            "manage space" in combinedTextLower ||
            "mobile data & wi-fi" in combinedTextLower ||
            "open by default" in combinedTextLower ||
            "app battery usage" in combinedTextLower ||
            "delete app data" in combinedTextLower ||
            "clear app data" in combinedTextLower ||
            ("notifications" in combinedTextLower && "permissions" in combinedTextLower) ||
            ("open" in combinedTextLower && "force stop" in combinedTextLower)

        val hasSubPageMarker = hasStrongDetailControl ||
            "app info" in combinedTextLower ||
            ("storage" in combinedTextLower && ("cache" in combinedTextLower || "user data" in combinedTextLower || "total" in combinedTextLower))

        if (isKnownAppInfoClass) {
            return hasSubPageMarker || "subsettings" !in classNameLower
        }

        // Prevent false positive when scrolling past "Blocker" in a general "All apps" / "Manage apps" list
        val isGenericListScreen = isAppInfoListContext(combinedTextLower, classNameLower)
        if (isGenericListScreen && !hasStrongDetailControl) {
            return false
        }

        return hasStrongDetailControl || ("subsettings" in classNameLower && hasSubPageMarker)
    }

    fun isLauncherPopupTargetingSelf(
        popupTexts: List<String>,
        clickedTextLower: String = "",
        appLabelLower: String = "prachir",
        appPkgLower: String = "com.prachir"
    ): Boolean {
        val joined = popupTexts.joinToString(" ") { it.trim().lowercase() }.trim()
        val combined = "$joined $clickedTextLower".trim()
        if (!mentionsSelf(combined, appLabelLower, appPkgLower)) return false
        return "app info" in combined ||
            "app details" in combined ||
            "application info" in combined ||
            "application details" in combined ||
            "uninstall" in combined ||
            "remove" in combined ||
            "অ্যাপের বিবরণ" in combined ||
            "অ্যাপ তথ্য" in combined ||
            "আনইনস্টল" in combined
    }

    fun isDeviceAdminBlockerPage(
        classNameLower: String,
        combinedTextLower: String,
        isDeviceAdminActive: Boolean,
        appLabelLower: String = "prachir",
        appPkgLower: String = "com.prachir"
    ): Boolean {
        val mentions = mentionsSelf(combinedTextLower, appLabelLower, appPkgLower)
        if (!mentions) return false

        val hasDeactivateControl = "deactivate this device admin" in combinedTextLower ||
            "deactivate this device administrator" in combinedTextLower ||
            "deactivate & uninstall" in combinedTextLower ||
            "remove active admin" in combinedTextLower ||
            "deactivate admin app" in combinedTextLower ||
            "নিষ্ক্রিয়" in combinedTextLower ||
            ("deactivate" in combinedTextLower && ("admin" in combinedTextLower || "cancel" in combinedTextLower || "uninstall" in combinedTextLower))

        // Shared Device Admin list (DeviceAdminSettings) shows multiple apps in one list — allow browsing it;
        // row clicks/inline toggles are caught by isBlockedDeviceAdminTap().
        val isListScreen = ("deviceadminsettings" in classNameLower || "adminsettings" in classNameLower ||
            "device admin apps" in combinedTextLower || "device administrators" in combinedTextLower ||
            "phone administrators" in combinedTextLower) &&
            "deviceadminadd" !in classNameLower && !hasDeactivateControl
        if (isListScreen) return false

        val clsMatch = "deviceadminadd" in classNameLower ||
            "deviceadmindetail" in classNameLower ||
            ("deviceadmin" in classNameLower && "deviceadminsettings" !in classNameLower)
        val textMatch = hasDeactivateControl ||
            "device admin app" in combinedTextLower ||
            "device administrator" in combinedTextLower ||
            "phone administrator" in combinedTextLower ||
            ("erase all data" in combinedTextLower && "lock the screen" in combinedTextLower)

        if (!clsMatch && !textMatch) return false

        // Allow genuine initial / recovery activation when admin is inactive and no deactivation control exists
        if (!isDeviceAdminActive && "activate" in combinedTextLower && !hasDeactivateControl) {
            return false
        }
        return true
    }

    fun isFinalDestructiveTamperDialog(
        rule: TamperRule,
        combinedLower: String,
        appLabelLower: String = "prachir",
        appPkgLower: String = "com.prachir"
    ): Boolean = when (rule) {
        TamperRule.RULE_C_ACCESSIBILITY ->
            isStopAccessibilityConfirmation(combinedLower, appLabelLower)
        TamperRule.RULE_D_DEVICE_ADMIN ->
            isDeviceAdminDeactivateConfirmation(combinedLower, appLabelLower, appPkgLower)
        TamperRule.RULE_B_UNINSTALL, TamperRule.RULE_A_APP_INFO ->
            mentionsSelf(combinedLower, appLabelLower, appPkgLower) && (
                "do you want to uninstall" in combinedLower ||
                    "uninstall this app" in combinedLower ||
                    
                    "uninstall $appLabelLower" in combinedLower ||
                    "আনইনস্টল করতে চান" in combinedLower ||
                    (("uninstall" in combinedLower || "আনইনস্টল" in combinedLower) &&
                        ("cancel" in combinedLower || "confirm" in combinedLower || "ok" in combinedLower))
                )
        else -> false
    }

    private fun isSystemPromptPackage(pkgLower: String): Boolean =
        pkgLower == "android"

    @Suppress("UNUSED_PARAMETER")
    fun evaluate(input: TamperEvalInput): TamperDecision {
        if (!input.isProtectionActive) {
            return TamperDecision.Allow
        }

        val evPkg = input.eventPackage.trim().lowercase()
        val rootPkg = input.rootPackage.trim().lowercase()
        if (isIgnoredTamperEventPure(input.eventType, evPkg, rootPkg, input.className)) {
            return TamperDecision.Allow
        }
        if (rootPkg.isNotEmpty() && rootPkg !in EXPLICIT_SYSTEM_TAMPER_PACKAGES && !isSystemPromptPackage(rootPkg)) {
            return TamperDecision.Allow
        }
        val appPkgLower = input.appPackage.trim().lowercase().ifEmpty { "com.prachir" }
        val appNameLower = input.appLabel.trim().lowercase().ifEmpty { "prachir" }

        if (evPkg == appPkgLower || rootPkg == appPkgLower) {
            return TamperDecision.Allow
        }

        val inVerifiedSettings = isVerifiedSettingsPackage(evPkg) || isVerifiedSettingsPackage(rootPkg)
        val inVerifiedInstaller = isVerifiedInstallerPackage(evPkg) || isVerifiedInstallerPackage(rootPkg)

        val clsLower = input.className.lowercase()
        val titleLower = input.windowTitle.lowercase()
        val nodesLower = input.nodeText.lowercase()
        val clickedLower = input.clickedText.lowercase()
        val combinedText = "$titleLower $nodesLower $clickedLower".trim()

        val systemStopPrompt = (isSystemPromptPackage(evPkg) || isSystemPromptPackage(rootPkg)) &&
            mentionsSelf(combinedText, appNameLower, appPkgLower) &&
            (isStopAccessibilityConfirmation(combinedText, appNameLower) || "do you want to uninstall" in combinedText)

        val thirdPartyUninstallPrompt = !input.isDeviceOwnerLocked &&
            !inVerifiedSettings && !inVerifiedInstaller && !systemStopPrompt &&
            isThirdPartyUninstallBlockerDialog(
                combinedLower = combinedText,
                classNameLower = clsLower,
                appLabelLower = appNameLower,
                appPkgLower = appPkgLower
            )

        // Strictly ignore all non-Settings, non-Installer packages unless displaying an explicit Blocker uninstall dialog
        if (!inVerifiedSettings && !inVerifiedInstaller && !systemStopPrompt && !thirdPartyUninstallPrompt) {
            return TamperDecision.Allow
        }

        val selfInWindow = mentionsSelf(combinedText, appNameLower, appPkgLower)
        val selfInClicked = mentionsSelf(clickedLower, appNameLower, appPkgLower)

        if (thirdPartyUninstallPrompt) {
            return TamperDecision.Block(TamperRule.RULE_B_UNINSTALL)
        }

        // Rule C: Block ENTIRE Accessibility Settings pages & 0 ms tap pre-emption (Standard & Device Owner, never bypassed by filtering pause)
        if (inVerifiedSettings || systemStopPrompt) {
            if (isSystemPromptPackage(evPkg) || isSystemPromptPackage(rootPkg)) {
                if (isStopAccessibilityConfirmation(combinedText, appNameLower)) {
                    return TamperDecision.Block(TamperRule.RULE_C_ACCESSIBILITY)
                }
            } else if ((input.eventType == EVENT_VIEW_CLICKED ||
                    (input.eventType == EVENT_VIEW_FOCUSED && clickedLower.isNotEmpty())) &&
                (isStopAccessibilityConfirmation(combinedText, appNameLower) ||
                    isBlockedAccessibilityTap(
                        clickedTextLower = clickedLower.ifEmpty { titleLower },
                        windowContextLower = "$clsLower $titleLower $nodesLower",
                        appLabelLower = appNameLower,
                        appPkgLower = appPkgLower
                    ))
            ) {
                return TamperDecision.Block(TamperRule.RULE_C_ACCESSIBILITY)
            } else if (isAccessibilitySettingsPage(
                    classNameLower = clsLower,
                    titleLower = titleLower,
                    nodeTextLower = "$nodesLower $clickedLower".trim(),
                    appLabelLower = appNameLower,
                    appPkgLower = appPkgLower
                )
            ) {
                return TamperDecision.Block(TamperRule.RULE_C_ACCESSIBILITY)
            }
        }

        // Rule D: Device Admin -> Blocker Lock (mirrors Accessibility Settings across Standard & Device Owner Modes)
        if (inVerifiedSettings || systemStopPrompt) {
            if ((input.eventType == EVENT_VIEW_CLICKED ||
                    (input.eventType == EVENT_VIEW_FOCUSED && clickedLower.isNotEmpty())) &&
                isBlockedDeviceAdminTap(
                    clickedTextLower = clickedLower.ifEmpty { titleLower },
                    windowContextLower = "$clsLower $titleLower $nodesLower",
                    appLabelLower = appNameLower,
                    appPkgLower = appPkgLower
                ) &&
                input.isDeviceAdminActive
            ) {
                return TamperDecision.Block(TamperRule.RULE_D_DEVICE_ADMIN)
            }
            if (isDeviceAdminBlockerPage(
                    classNameLower = clsLower,
                    combinedTextLower = combinedText,
                    isDeviceAdminActive = input.isDeviceAdminActive,
                    appLabelLower = appNameLower,
                    appPkgLower = appPkgLower
                )
            ) {
                return TamperDecision.Block(TamperRule.RULE_D_DEVICE_ADMIN)
            }
        }

        // Rule A: Blocker App Info & Sub-Pages / Dialogs Lock (mirrors Accessibility & Device Admin in Standard & DO Modes)
        if (inVerifiedSettings) {
            val isTapHit = input.eventType == EVENT_VIEW_CLICKED &&
                !input.isGrantWindowAllowed &&
                isBlockedAppInfoTap(
                    clickedTextLower = clickedLower.ifEmpty { titleLower },
                    windowContextLower = "$clsLower $titleLower $nodesLower",
                    classNameLower = clsLower,
                    appLabelLower = appNameLower,
                    appPkgLower = appPkgLower
                )
            if (isTapHit) {
                return TamperDecision.Block(TamperRule.RULE_A_APP_INFO)
            }
            if (!input.isGrantWindowAllowed &&
                isAppInfoBlockerPage(
                    classNameLower = clsLower,
                    combinedTextLower = combinedText,
                    appLabelLower = appNameLower,
                    appPkgLower = appPkgLower
                )
            ) {
                return TamperDecision.Block(TamperRule.RULE_A_APP_INFO)
            }
            if (isResetAppPreferencesConfirmation(combinedText)) {
                return TamperDecision.Block(TamperRule.RULE_A_APP_INFO)
            }
        }

        if (inVerifiedInstaller && selfInWindow && isAppInfoDestructiveDialog(combinedText, appNameLower, appPkgLower)) {
            return TamperDecision.Block(TamperRule.RULE_B_UNINSTALL)
        }

        if (input.isDeviceOwnerLocked) {
            return TamperDecision.Allow
        }

        // Rule B: PackageInstaller Uninstall Lock (APK updates & fresh installs allowed; never trigger on .apk file deletions)
        if (inVerifiedInstaller && selfInWindow && !hasApkFileReference(combinedText)) {
            val hasUninstall = "uninstall" in combinedText ||
                "do you want to uninstall" in combinedText ||
                "remove this app" in combinedText ||
                "আনইনস্টল" in combinedText
            if (hasUninstall) {
                return TamperDecision.Block(TamperRule.RULE_B_UNINSTALL)
            }
            val hasInstallOrUpdate = "update" in combinedText ||
                "do you want to update" in combinedText ||
                "install" in combinedText ||
                "updating" in combinedText ||
                "app installed" in combinedText ||
                "আপডেট" in combinedText ||
                "ইনস্টল" in combinedText
            if (hasInstallOrUpdate) {
                return TamperDecision.Allow
            }
        }

        // Rule E: Inner Date & Time Lock (Parent Settings -> System menu always allowed)
        if (inVerifiedSettings) {
            val isParentSystemMenu = "developer options" in combinedText ||
                "languages" in combinedText ||
                "language & input" in combinedText ||
                "languages & input" in combinedText ||
                "system update" in combinedText ||
                "reset options" in combinedText ||
                "gestures" in combinedText ||
                "backup" in combinedText ||
                "multiple users" in combinedText

            val isDateTimeClass = "datetimesettings" in clsLower ||
                "zonepicker" in clsLower ||
                "datepickerdialog" in clsLower ||
                "timepickerdialog" in clsLower

            val hasInnerDateTimeControls = "set time automatically" in combinedText ||
                "automatic date & time" in combinedText ||
                "auto-set time" in combinedText ||
                "use network-provided time" in combinedText ||
                "set time zone automatically" in combinedText ||
                "automatic time zone" in combinedText ||
                "use 24-hour format" in combinedText ||
                "use locale default" in combinedText ||
                ("set date" in combinedText && "set time" in combinedText)

            if ((isDateTimeClass || hasInnerDateTimeControls) && !isParentSystemMenu) {
                return TamperDecision.Block(TamperRule.RULE_E_DATE_TIME)
            }

            // Rule F: USB / Wireless Debugging & Developer Options Lock
            // Bypassed ONLY during active 15-minute ADB Setup Window while !isDeviceOwner
            if (!input.isAdbSetupWindowActive) {
                val isDevClass = "developmentsettings" in clsLower ||
                    "developeroptions" in clsLower ||
                    "wirelessdebugging" in clsLower ||
                    "adbdialog" in clsLower ||
                    "adbwireless" in clsLower
                val hasDevControls = "usb debugging" in combinedText ||
                    "wireless debugging" in combinedText ||
                    "revoke usb debugging" in combinedText ||
                    ("developer options" in combinedText && !isParentSystemMenu)
                if (isDevClass || hasDevControls) {
                    return TamperDecision.Block(TamperRule.RULE_F_DEBUGGING)
                }
            }
        }

        return TamperDecision.Allow
    }

    const val ACCESSIBILITY_KICK_COOLDOWN_MS = 250L
    const val SETTINGS_PROCESS_KILL_DELAY_MS = 180L
    const val DEBUGGING_SWITCH_CLICK_COOLDOWN_MS = 400L
    const val AUTO_DISABLE_ADB_PASS_TIMEOUT_MS = 8_000L

    val SEARCH_DEV_SUBSTRINGS = listOf("developer option")

    fun isBlockedDevSettingsSearchQuery(queryLower: String): Boolean {
        val norm = queryLower.trim().lowercase()
        return SEARCH_DEV_SUBSTRINGS.any { it in norm }
    }

    fun shouldThrottleAccessibilityKick(nowElapsedMs: Long, lastKickElapsedMs: Long): Boolean {
        return lastKickElapsedMs > 0L && (nowElapsedMs - lastKickElapsedMs) < ACCESSIBILITY_KICK_COOLDOWN_MS
    }

    fun shouldThrottleDebuggingSwitchClick(nowElapsedMs: Long, lastClickElapsedMs: Long): Boolean {
        return lastClickElapsedMs > 0L && (nowElapsedMs - lastClickElapsedMs) < DEBUGGING_SWITCH_CLICK_COOLDOWN_MS
    }

    fun settingsProcessesToKill(
        settingsPkg: String?,
        ownPackage: String,
        dynamicSettingsLower: Set<String> = emptySet()
    ): List<String> = OemPackageResolver.settingsProcessesToKill(
        liveSettingsPkg = settingsPkg,
        ownPackage = ownPackage,
        dynamicSettingsLower = dynamicSettingsLower
    )

    fun executeAccessibilitySettingsKick(
        isStopDialog: Boolean,
        isSubPage: Boolean = true,
        settingsPkg: String?,
        ownPackage: String,
        nowElapsedMs: Long,
        lastKickElapsedMs: Long,
        showCurtain: () -> Unit = {},
        clickStopDialogCancel: () -> Unit,
        performBack: () -> Unit,
        performHome: () -> Unit,
        scheduleBackgroundKill: (delayMs: Long, packagesToKill: List<String>) -> Unit
    ): Long {
        showCurtain()
        if (!isStopDialog && shouldThrottleAccessibilityKick(nowElapsedMs, lastKickElapsedMs)) {
            return lastKickElapsedMs
        }
        if (isStopDialog) {
            clickStopDialogCancel()
            performBack()
            performHome()
        } else {
            if (isSubPage) {
                performBack()
            }
            performHome()
        }
        val targets = settingsProcessesToKill(settingsPkg, ownPackage)
        if (targets.isNotEmpty()) {
            scheduleBackgroundKill(SETTINGS_PROCESS_KILL_DELAY_MS, targets)
        }
        return nowElapsedMs
    }
}
