package com.noor.wallelock

import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat

class LockActivity : AppCompatActivity() {

    private lateinit var logo: HushLogoView
    private lateinit var title: TextView
    private lateinit var status: TextView
    private lateinit var pinBox: EditText
    private lateinit var prompt: BiometricPrompt

    private val handler = Handler(Looper.getMainLooper())
    private var target = ""
    private var prompting = false
    private var done = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        target = intent.getStringExtra("pkg") ?: packageName
        buildUi()

        prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    prompting = false
                    success()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    prompting = false
                    if (!done) {
                        logo.setState(HushLogoView.State.IDLE)
                        status.text = "Tap the mark, or enter PIN"
                    }
                }

                override fun onAuthenticationFailed() {
                    logo.setState(HushLogoView.State.FAIL)
                    handler.postDelayed({
                        if (!done && prompting) logo.setState(HushLogoView.State.SCAN)
                    }, 500)
                }
            }
        )

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = leave()
        })
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        target = intent.getStringExtra("pkg") ?: packageName
        done = false
        title.text = "HUSH · " + labelOf(target)
    }

    override fun onResume() {
        super.onResume()
        if (!done && !prompting) {
            // Only prompt once per screen entry; re-prompting on every resume
            // caused the lock screen to reappear while the user was still
            // inside the app.
            handler.postDelayed({
                if (!done && !prompting && !isFinishing) showFingerprint()
            }, 250)
        }
    }

    override fun onPause() {
        super.onPause()
        prompting = false
    }

    private fun labelOf(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) {
        pkg
    }

    private fun showFingerprint() {
        val can = BiometricManager.from(this)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        if (can != BiometricManager.BIOMETRIC_SUCCESS) {
            status.text = "Enter PIN"
            return
        }
        prompting = true
        logo.setState(HushLogoView.State.SCAN)
        status.text = "Touch to unlock"
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("HUSH")
            .setSubtitle(labelOf(target))
            .setNegativeButtonText("Use PIN")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()
        prompt.authenticate(info)
    }

    private fun checkTyped(force: Boolean) {
        val typed = pinBox.text.toString()
        if (typed.length < 4) {
            if (force) fail()
            return
        }
        if (Prefs.checkPin(this, typed)) {
            success()
        } else if (force) {
            fail()
        }
    }

    private fun fail() {
        logo.setState(HushLogoView.State.FAIL)
        status.text = "Wrong PIN"
        pinBox.setText("")
        handler.postDelayed({
            if (!done) {
                logo.setState(HushLogoView.State.IDLE)
                status.text = "Tap the mark, or enter PIN"
            }
        }, 700)
    }

    private fun success() {
        if (done) return
        done = true
        // Mark the app as unlocked immediately so the accessibility service
        // does not re-lock it while we are finishing this screen.
        Prefs.unlockedPkg = target
        Prefs.unlockedAt = android.os.SystemClock.elapsedRealtime()
        logo.setState(HushLogoView.State.OK)
        status.text = "Unlocked"
        handler.postDelayed({
            finish()
        }, 250)
    }

    private fun leave() {
        Prefs.unlockedPkg = null
        Prefs.unlockedAt = 0L
        val home = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(home)
        finish()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(WColors.SPACE, WColors.DARK_RUST)
            )
        }

        title = TextView(this).apply {
            text = "HUSH · " + labelOf(target)
            setTextColor(WColors.CREAM)
            textSize = 16f
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            letterSpacing = 0.12f
        }
        root.addView(title, LinearLayout.LayoutParams(-1, -2))

        logo = HushLogoView(this)
        logo.setOnTouchListener { _, ev ->
            if (ev.action == android.view.MotionEvent.ACTION_DOWN) {
                // Tapping the bird's eye (or anywhere on the mark) opens the
                // fingerprint prompt, exactly like the old Wall-E eye.
                if (!done && !prompting) showFingerprint()
            }
            true
        }
        root.addView(logo, LinearLayout.LayoutParams(dp(240), dp(240)).apply {
            topMargin = dp(20)
            bottomMargin = dp(4)
        })

        status = TextView(this).apply {
            text = "Touch to unlock"
            setTextColor(WColors.GOLD)
            textSize = 18f
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            letterSpacing = 0.1f
        }
        root.addView(status, LinearLayout.LayoutParams(-1, -2))

        pinBox = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "PIN"
            gravity = Gravity.CENTER
            setTextColor(WColors.GOLD)
            setHintTextColor(0x88FFC72C.toInt())
            textSize = 22f
            background = rounded(0x33000000, dp(14).toFloat())
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) = checkTyped(false)
            })
        }
        root.addView(pinBox, LinearLayout.LayoutParams(dp(200), dp(52)).apply {
            topMargin = dp(16)
        })

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val unlock = wButton("UNLOCK").apply { setOnClickListener { checkTyped(true) } }
        val skip = wButton("SKIP").apply { setOnClickListener { leave() } }
        row.addView(unlock, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(8) })
        row.addView(skip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(8) })
        root.addView(row, LinearLayout.LayoutParams(dp(260), -2).apply { topMargin = dp(16) })

        val foot = TextView(this).apply {
            text = "HUSH"
            setTextColor(0x66FFC72C)
            textSize = 11f
            gravity = Gravity.CENTER
            letterSpacing = 0.4f
        }
        root.addView(foot, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(28) })

        setContentView(root)
    }
}
