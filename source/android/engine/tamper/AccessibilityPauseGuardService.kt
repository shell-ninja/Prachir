package com.prachir.engine.tamper

import com.prachir.BlockerAccessibilityService
import com.prachir.ClayAndroidDrawable
import com.prachir.FocusEnforcer
import com.prachir.OemPackageResolver
import com.prachir.ProtectionStateCache
import com.prachir.R
import com.prachir.ScopedTamperGuard
import com.prachir.SystemExemptions

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class AccessibilityPauseGuardService : Service() {

    companion object {
        private const val CHANNEL_ID = "blocker_pause_uninstall_guard"
        private const val NOTIFICATION_ID = 4041
        private const val ALERT_CHANNEL_ID = "blocker_pause_expiry_alert"
        private const val EXPIRY_NOTIF_ID = 4042
        private const val EXTRA_TRIGGER_EXPIRY = "extra_trigger_expiry"
        private const val EXTRA_FORCE_LOCKDOWN = "extra_force_lockdown"

        fun start(
            context: Context,
            triggerExpiryPrompt: Boolean = false,
            forceLockdownNow: Boolean = false
        ) {
            val intent = Intent(context, AccessibilityPauseGuardService::class.java).apply {
                putExtra(EXTRA_TRIGGER_EXPIRY, triggerExpiryPrompt)
                putExtra(EXTRA_FORCE_LOCKDOWN, forceLockdownNow)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (t: Throwable) {
                if (android.os.Build.VERSION.SDK_INT >= 31 && t is android.app.ForegroundServiceStartNotAllowedException) {
                    // Ignored on Android 12-15+ when OS restricts background FGS start
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.cancel(EXPIRY_NOTIF_ID)
                context.stopService(Intent(context, AccessibilityPauseGuardService::class.java))
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var watchdogJob: Job? = null

    @Volatile
    private var currentForegroundPkg: String? = null
    @Volatile
    private var currentForegroundCls: String? = null
    private var lastUsageQueryMs: Long = 0L
    private var lastHomeKickElapsedMs: Long = 0L
    private var lastForcedLockdownElapsedMs: Long = 0L

    private fun isUnexpectedA11yLossLockActive(): Boolean {
        val a11yEnabled = AccessibilityPauseController.isAccessibilityServiceEnabled(
            this,
            BlockerAccessibilityService::class.java
        )
        if (a11yEnabled) return false
        return ProtectionStateCache.isProtectionActiveNow(this) ||
            FocusEnforcer.isAnyFocusActiveNowFast(this)
    }

    private fun isExplicitTamperClass(cls: String?): Boolean {
        val c = cls.orEmpty().lowercase(Locale.ROOT)
        if (c.isEmpty()) return false
        return c.contains("deviceadmin") ||
            c.contains("installedappdetails") ||
            c.contains("applicationdetails") ||
            c.contains("packageinstaller") ||
            c.contains("uninstall") ||
            c.contains("manageapplications") ||
            c.contains("spaactivity") ||
            c.contains("appinfo")
    }

    private fun isExplicitAccessibilitySettingsClass(cls: String?): Boolean {
        val c = cls.orEmpty().lowercase(Locale.ROOT)
        if (c.isEmpty() || isExplicitTamperClass(c)) return false
        return c.contains("accessibility")
    }

    private var activeOverlayView: View? = null
    private var currentOverlayMode: OverlayMode = OverlayMode.NONE

    private enum class OverlayMode { NONE, SETTINGS_BLOCKED, REENABLE_REQUIRED }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        promoteToForeground()
        lastUsageQueryMs = System.currentTimeMillis() - 5_000L
        startWatchdogLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteToForeground()
        val snap = AccessibilityPauseState.load(this)

        // If Accessibility already reconnected, clean up immediately
        if (AccessibilityPauseController.isAccessibilityServiceEnabled(
                this,
                BlockerAccessibilityService::class.java
            )
        ) {
            AccessibilityPauseState.clearAllOnAccessibilityReconnected(this)
            removeOverlayOnMain()
            stopSelf()
            return START_NOT_STICKY
        }

        val unexpectedLoss = !snap.isGuardRequired() && isUnexpectedA11yLossLockActive()
        if (!snap.isGuardRequired() && !unexpectedLoss) {
            removeOverlayOnMain()
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent?.getBooleanExtra(EXTRA_FORCE_LOCKDOWN, false) == true) {
            lastForcedLockdownElapsedMs = SystemClock.elapsedRealtime()
            showOverlayOnMain(OverlayMode.SETTINGS_BLOCKED)
            sendToHomeScreen()
        } else if (intent?.getBooleanExtra(EXTRA_TRIGGER_EXPIRY, false) == true) {
            postExpiryHighPriorityNotification()
            if (!AccessibilityPauseState.isInsideReEnableSettingsWindow()) {
                showOverlayOnMain(OverlayMode.REENABLE_REQUIRED)
            }
        }

        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (AccessibilityPauseState.load(this).isGuardRequired() || isUnexpectedA11yLossLockActive()) {
            start(this)
        }
    }

    override fun onDestroy() {
        watchdogJob?.cancel()
        serviceScope.cancel()
        removeOverlayOnMain()
        super.onDestroy()
    }

    private fun promoteToForeground() {
        val snap = AccessibilityPauseState.load(this)
        val contentText = when {
            snap.isAwaitingReEnable -> "10-minute pause ended. Tap to re-enable Accessibility."
            snap.isGuardRequired() -> "Accessibility paused (10m) — Settings & Uninstall Shield Active"
            else -> "Accessibility turned off while active — Settings & Uninstall Shield Active"
        }

        val reEnableIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pi = PendingIntent.getActivity(
            this, 101, reEnableIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shield_cyber)
            .setContentTitle("Prachir Uninstall Shield Active")
            .setContentText(contentText)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pi)
            .build()

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notif)
            }
        }
    }

    private fun startWatchdogLoop() {
        if (watchdogJob?.isActive == true) return
        watchdogJob = serviceScope.launch {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

            while (isActive) {
                val nowMs = System.currentTimeMillis()
                val snap = AccessibilityPauseState.load(this@AccessibilityPauseGuardService)

                // 1. Check if Accessibility reconnected
                if (AccessibilityPauseController.isAccessibilityServiceEnabled(
                        this@AccessibilityPauseGuardService,
                        BlockerAccessibilityService::class.java
                    )
                ) {
                    AccessibilityPauseState.clearAllOnAccessibilityReconnected(
                        this@AccessibilityPauseGuardService
                    )
                    removeOverlayOnMain()
                    stopSelf()
                    return@launch
                }

                // 2. Check if 10-minute timer just expired (backup to AlarmManager)
                if (snap.pauseUntilEpochMs > 0L && nowMs >= snap.pauseUntilEpochMs) {
                    AccessibilityPauseState.markPauseExpiredAwaitingReEnable(
                        this@AccessibilityPauseGuardService
                    )
                    val autoDone = AccessibilityPauseController.tryAutoReEnableAccessibility(
                        this@AccessibilityPauseGuardService,
                        BlockerAccessibilityService::class.java
                    )
                    if (autoDone) {
                        AccessibilityPauseState.clearAllOnAccessibilityReconnected(
                            this@AccessibilityPauseGuardService
                        )
                        removeOverlayOnMain()
                        stopSelf()
                        return@launch
                    } else {
                        postExpiryHighPriorityNotification()
                        promoteToForeground()
                    }
                }

                val updatedSnap = AccessibilityPauseState.load(this@AccessibilityPauseGuardService)
                val guardPaused = updatedSnap.isGuardRequired(nowMs)
                val unexpectedLoss = !guardPaused && isUnexpectedA11yLossLockActive()
                if (!guardPaused && !unexpectedLoss) {
                    removeOverlayOnMain()
                    stopSelf()
                    return@launch
                }

                // 3. Only poll UsageStats when screen is ON
                if (pm.isInteractive) {
                    updateForegroundPackage(usm, nowMs)
                    val fgPkg = currentForegroundPkg?.lowercase(Locale.ROOT)
                    val fgCls = currentForegroundCls
                    val inReEnableWindow = AccessibilityPauseState.isInsideReEnableSettingsWindow()
                    val allowA11yRestoreScreen = unexpectedLoss && isExplicitAccessibilitySettingsClass(fgCls)

                    val isAlwaysBlockedUninstallPkg = (fgPkg != null && isHardBlockedInstallerOrStore(fgPkg)) ||
                        isExplicitTamperClass(fgCls)
                    val isFocusSettingsLocked = FocusEnforcer.isAnyFocusActiveNowFast(this@AccessibilityPauseGuardService)
                    val isSettingsBlockedNow = fgPkg != null && isSettingsOrSecurityPkg(fgPkg) &&
                        !inReEnableWindow && !allowA11yRestoreScreen &&
                        (guardPaused || isFocusSettingsLocked)
                    val holdingForcedLockdown = unexpectedLoss &&
                        (SystemClock.elapsedRealtime() - lastForcedLockdownElapsedMs) < 1_500L

                    when {
                        isAlwaysBlockedUninstallPkg || isSettingsBlockedNow -> {
                            showOverlayOnMain(OverlayMode.SETTINGS_BLOCKED)
                            val elapsed = SystemClock.elapsedRealtime()
                            if (elapsed - lastHomeKickElapsedMs >= 250L) {
                                lastHomeKickElapsedMs = elapsed
                                sendToHomeScreen()
                            }
                        }
                        holdingForcedLockdown -> {
                            // Keep forced tamper lockdown overlay visible briefly after DeviceAdmin/FGS trigger even without UsageStats
                            showOverlayOnMain(OverlayMode.SETTINGS_BLOCKED)
                        }
                        updatedSnap.isAwaitingReEnable && !inReEnableWindow -> {
                            // Timer expired & user hasn't tapped Re-Enable -> show mandatory re-enable lock
                            showOverlayOnMain(OverlayMode.REENABLE_REQUIRED)
                        }
                        else -> {
                            if (currentOverlayMode != OverlayMode.NONE && !updatedSnap.isAwaitingReEnable) {
                                removeOverlayOnMain()
                            }
                        }
                    }
                }

                delay(100L)
            }
        }
    }

    private fun updateForegroundPackage(usm: UsageStatsManager, nowMs: Long) {
        val startMs = (lastUsageQueryMs - 500L).coerceAtLeast(nowMs - 60_000L)
        runCatching {
            val events = usm.queryEvents(startMs, nowMs)
            val event = UsageEvents.Event()
            var latestPkg: String? = null
            var latestCls: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val isResumed = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                    @Suppress("DEPRECATION") (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
                if (isResumed && !event.packageName.isNullOrBlank()) {
                    latestPkg = event.packageName
                    latestCls = event.className
                }
            }
            if (latestPkg != null) {
                currentForegroundPkg = latestPkg
                currentForegroundCls = latestCls
            } else if (currentForegroundPkg == null) {
                val stats = usm.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    nowMs - 120_000L,
                    nowMs
                )
                currentForegroundPkg = stats?.maxByOrNull { it.lastTimeUsed }?.packageName
            }
        }
        lastUsageQueryMs = nowMs
    }

    private fun isHardBlockedInstallerOrStore(pkg: String): Boolean {
        return ScopedTamperGuard.isVerifiedInstallerPackage(pkg) ||
            SystemExemptions.isAppStorePackage(pkg) ||
            pkg.contains("packageinstaller") ||
            pkg == "com.android.vending" ||
            pkg == "com.bbk.appstore" ||
            pkg == "com.vivo.appstore" ||
            pkg == "com.vivo.packageinstaller" ||
            pkg == "com.miui.securitycenter" ||
            pkg == "com.xiaomi.market" ||
            pkg == "com.xiaomi.mipicks" ||
            pkg == "com.samsung.android.lool" ||
            pkg == "com.sec.android.app.samsungapps" ||
            pkg == "com.coloros.safecenter" ||
            pkg == "com.oplus.safecenter" ||
            pkg == "com.oplus.appdetail" ||
            pkg == "com.coloros.appdetail" ||
            pkg == "com.heytap.market" ||
            pkg == "com.oppo.market" ||
            pkg == "com.iqoo.secure" ||
            pkg == "com.vivo.permissionmanager" ||
            pkg == "com.vivo.safecenter" ||
            pkg == "com.huawei.appmarket" ||
            pkg == "com.hihonor.appmarket" ||
            pkg == "com.huawei.systemmanager" ||
            pkg == "com.hihonor.systemmanager" ||
            pkg == "com.transsion.phonemaster" ||
            pkg == "com.transsion.phonemanager" ||
            pkg == "com.transsion.himanager" ||
            pkg == "com.transsion.appmarket"
    }

    private fun isSettingsOrSecurityPkg(pkg: String): Boolean {
        return pkg == "com.android.settings" ||
            ScopedTamperGuard.isVerifiedSettingsPackage(pkg) ||
            OemPackageResolver.isSettingsPackage(this, pkg)
    }

    private fun sendToHomeScreen() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        runCatching { startActivity(home) }
    }

    private fun showOverlayOnMain(mode: OverlayMode) {
        if (currentOverlayMode == mode && activeOverlayView != null) return
        mainHandler.post {
            if (!Settings.canDrawOverlays(this)) return@post
            removeOverlayInternal()
            val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val view = buildLockdownOverlayView(mode)
            val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_FULLSCREEN or
                    WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER
            }
            runCatching {
                wm.addView(view, params)
                activeOverlayView = view
                currentOverlayMode = mode
            }
        }
    }

    private fun removeOverlayOnMain() {
        mainHandler.post { removeOverlayInternal() }
    }

    private fun removeOverlayInternal() {
        val existing = activeOverlayView ?: return
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        runCatching { wm.removeViewImmediate(existing) }
        activeOverlayView = null
        currentOverlayMode = OverlayMode.NONE
    }

    private fun buildLockdownOverlayView(mode: OverlayMode): View {
        val dp = { v: Int ->
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
            ).toInt()
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(ClayAndroidDrawable.DIALOG_DIM_SCRIM)
            setPadding(dp(24), dp(32), dp(24), dp(32))
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(26), dp(22), dp(24))
            background = ClayAndroidDrawable.createClayCardDrawable(
                cornerRadiusPx = dp(24).toFloat(),
                density = resources.displayMetrics.density,
                isWarningAccent = false
            )
        }

        val titleText = TextView(this).apply {
            text = if (mode == OverlayMode.REENABLE_REQUIRED) {
                "10-Minute Pause Ended"
            } else {
                "Settings & Uninstall Protection Active"
            }
            setTextColor(Color.parseColor("#F8F6FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val isExplicitPause = AccessibilityPauseState.load(this).isGuardRequired()
        val bodyText = TextView(this).apply {
            text = when {
                mode == OverlayMode.REENABLE_REQUIRED ->
                    "Your 10-minute Accessibility pause has finished. Tap below to turn Prachir Accessibility back ON and restore full protection."
                isExplicitPause ->
                    "System Settings, Play Store, and App Uninstallation are strictly locked while Accessibility is paused for Banking apps."
                else ->
                    "Prachir Accessibility was turned off while Protection or Focus Mode is active. Settings tamper and uninstallation are locked. Tap below to turn Accessibility back ON."
            }
            setTextColor(Color.parseColor("#E7DEFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(0x66090417)
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1).coerceAtLeast(1), 0x2EB89BFF)
            }
        }

        val primaryBtn = TextView(this).apply {
            text = if (mode == OverlayMode.REENABLE_REQUIRED || !isExplicitPause) {
                "Re-enable Accessibility Now"
            } else {
                "End Pause & Re-enable"
            }
            setTextColor(Color.parseColor("#F8F6FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            maxLines = 1
            setPadding(dp(18), dp(14), dp(18), dp(14))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#5B32C7"), Color.parseColor("#43209E"))
            ).apply {
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1).coerceAtLeast(1), 0x3DB89BFF)
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener {
                removeOverlayInternal()
                AccessibilityPauseController.openAccessibilitySettingsForReEnable(
                    this@AccessibilityPauseGuardService
                )
            }
        }

        card.addView(titleText)
        card.addView(
            bodyText,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
                bottomMargin = dp(20)
            }
        )
        card.addView(primaryBtn)

        if (mode == OverlayMode.SETTINGS_BLOCKED) {
            val homeBtn = TextView(this).apply {
                text = "Return to Home"
                setTextColor(Color.parseColor("#E7DEFF"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding(dp(18), dp(12), dp(18), dp(12))
                background = GradientDrawable().apply {
                    setColor(0x26A882FF)
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1).coerceAtLeast(1), 0x3DB89BFF)
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(10) }
                setOnClickListener {
                    sendToHomeScreen()
                    removeOverlayInternal()
                }
            }
            card.addView(homeBtn)
        }

        root.addView(
            card,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        return root
    }

    private fun postExpiryHighPriorityNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pi = PendingIntent.getActivity(
            this, 202, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shield_cyber)
            .setContentTitle("10-Minute Pause Ended")
            .setContentText("Tap to re-enable Prachir Accessibility protection.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setOngoing(true)
            .setContentIntent(pi)
            .build()
        runCatching { nm.notify(EXPIRY_NOTIF_ID, notif) }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Uninstall Shield (Accessibility Pause)",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    ALERT_CHANNEL_ID,
                    "Accessibility Pause Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
        }
    }
}