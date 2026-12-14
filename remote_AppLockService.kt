package com.noor.wallelock

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent

class AppLockService : AccessibilityService() {

    private var lastLockPkg = ""
    private var lastLockAt = 0L
    private var receiver: BroadcastReceiver? = null
    private val handler = Handler(Looper.getMainLooper())

    companion object {
        // Grace window (ms) after an unlock during which a package switch
        // caused by a host app (Game Enhancer, etc.) will not re-lock.
        const val GRACE_MS = 20000L
        // How often to double-check the foreground app as a safety net.
        const val POLL_MS = 700L
    }

    /** Re-check the foreground app in case an event was missed. */
    private val poller = object : Runnable {
        override fun run() {
            try {
                val pkg = rootInActiveWindow?.packageName?.toString()
                if (pkg != null) {
                    checkPkg(pkg)
                }
            } catch (_: Exception) {
            }
            handler.postDelayed(this, POLL_MS)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                Prefs.unlockedPkg = null // re-lock when the screen turns off
                Prefs.unlockedAt = 0L
                lastLockPkg = ""
            }
        }
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(receiver, filter)
        }
        handler.postDelayed(poller, POLL_MS)
    }

    private fun isIgnored(pkg: String): Boolean =
        pkg == packageName ||
            pkg == "com.android.systemui" ||
            pkg.contains("inputmethod") ||
            pkg.contains("keyboard") ||
            pkg.contains("launcher")

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        if (e == null) return
        // Watch the window-state change; the poller is the safety net for
        // anything this event misses.
        if (e.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = e.packageName?.toString() ?: return
        checkPkg(pkg)
    }

    private fun checkPkg(pkg: String) {
        if (isIgnored(pkg)) return

        // The app currently unlocked and still in the foreground: keep it open.
        if (Prefs.unlockedPkg == pkg) {
            Prefs.unlockedAt = SystemClock.elapsedRealtime()
            return
        }

        val now = SystemClock.elapsedRealtime()

        // A different app came to the foreground. Some system tools (e.g. Sony's
        // Game Enhancer) host other apps inside their own process, so a package
        // switch right after an unlock is expected. Give a short grace window
        // before deciding the user really left the unlocked app.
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
        handler.removeCallbacksAndMessages(null)
        try {
            receiver?.let { unregisterReceiver(it) }
        } catch (_: Exception) {
        }
        super.onDestroy()
    }
}
