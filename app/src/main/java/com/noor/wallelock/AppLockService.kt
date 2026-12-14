package com.noor.wallelock

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo

class AppLockService : AccessibilityService() {

    private var lastLockPkg = ""
    private var lastLockAt = 0L
    private var receiver: BroadcastReceiver? = null

    companion object {
        // Grace window (ms) after an unlock during which a package switch
        // caused by a host app (Game Enhancer, etc.) will not re-lock.
        const val GRACE_MS = 20000L
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                Prefs.unlockedPkg = null // re-lock when the screen turns off
                Prefs.unlockedAt = 0L
            }
        }
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(receiver, filter)
        }
    }

    /**
     * Resolve the package of the app that is actually in the foreground.
     * Inner activities of the same app must resolve to the same package so
     * we never re-lock an app the user already unlocked.
     */
    private fun foregroundPkg(e: AccessibilityEvent): String? {
        try {
            val windows = windows
            if (windows != null) {
                for (w in windows) {
                    if (w.type == AccessibilityWindowInfo.TYPE_APPLICATION && w.isFocused) {
                        val root = w.root ?: continue
                        val p = root.packageName?.toString()
                        if (!p.isNullOrBlank()) return p
                    }
                }
            }
        } catch (_: Exception) {
        }
        return e.packageName?.toString()
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        if (e == null) return
        val t = e.eventType
        // Listen to both window-state and lower-level window changes so a
        // missed event does not let a locked app slip through.
        if (t != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            t != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) return
        val pkg = foregroundPkg(e) ?: return

        if (pkg == packageName || pkg == "com.android.systemui") return
        if (pkg.contains("inputmethod") || pkg.contains("keyboard")) return
        if (pkg.contains("launcher")) return

        // The app currently unlocked and still in the foreground: keep it open.
        if (Prefs.unlockedPkg == pkg) {
            Prefs.unlockedAt = SystemClock.elapsedRealtime()
            return
        }

        // A different app came to the foreground. Some system tools (e.g. Sony's
        // Game Enhancer) host other apps inside their own process, so a package
        // switch right after an unlock is expected. Give a short grace window
        // before deciding the user really left the unlocked app.
        val now = SystemClock.elapsedRealtime()
        if (Prefs.unlockedPkg != null && now - Prefs.unlockedAt < GRACE_MS) {
            return
        }

        if (Prefs.unlockedPkg != null && Prefs.unlockedPkg != pkg) {
            Prefs.unlockedPkg = null
            Prefs.unlockedAt = 0L
        }

        if (pkg in Prefs.locked(this)) {
            showLock(pkg)
        }
    }

    private fun showLock(pkg: String) {
        val now = SystemClock.elapsedRealtime()
        // Debounce: do not spam the lock screen for the same app.
        if (pkg == lastLockPkg && now - lastLockAt < 1200) return
        lastLockPkg = pkg
        lastLockAt = now
        try {
            val i = Intent(this, LockActivity::class.java)
                .putExtra("pkg", pkg)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
            startActivity(i)
        } catch (_: Exception) {
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        try {
            receiver?.let { unregisterReceiver(it) }
        } catch (_: Exception) {
        }
        super.onDestroy()
    }
}
