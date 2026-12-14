package com.noor.wallelock

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat

class MainActivity : AppCompatActivity() {

    private class Row(val pkg: String, val label: String, val icon: Drawable)
    private class Holder(val icon: ImageView, val name: TextView, val lock: CheckBox, val mask: CheckBox)

    private val all = mutableListOf<Row>()
    private val shown = mutableListOf<Row>()
    private val adapter = Ad()

    private lateinit var root: LinearLayout
    private lateinit var statusText: TextView
    private var lastActive = 0L
    private var gateShowing = false
    private var query = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        loadApps()
    }

    override fun onStart() {
        super.onStart()
        if (gateShowing) return
        val now = System.currentTimeMillis()
        if (!Prefs.hasPin(this)) {
            root.visibility = View.INVISIBLE
            showSetPin()
        } else if (now - lastActive > 30_000) {
            root.visibility = View.INVISIBLE
            showGate()
        } else {
            root.visibility = View.VISIBLE
        }
    }

    override fun onStop() {
        lastActive = System.currentTimeMillis()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    // ---------- PIN dialogs ----------

    private fun askPin(title: String, exitOnCancel: Boolean, onOk: (String) -> Unit) {
        val et = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "PIN (4+ digits)"
            gravity = Gravity.CENTER
            setTextColor(WColors.GOLD)
            setHintTextColor(0x88FFC72C.toInt())
        }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(et)
            .setCancelable(false)
            .setPositiveButton("OK") { _, _ -> onOk(et.text.toString()) }
            .setNegativeButton(if (exitOnCancel) "Exit" else "Cancel") { _, _ ->
                if (exitOnCancel) finish()
            }
            .show()
    }

    private fun unlocked() {
        gateShowing = false
        lastActive = System.currentTimeMillis()
        root.visibility = View.VISIBLE
    }

    private fun showGate() {
        gateShowing = true
        askPin("Enter PIN", true) { pin ->
            if (Prefs.checkPin(this, pin)) {
                unlocked()
            } else {
                Toast.makeText(this, "Wrong PIN", Toast.LENGTH_SHORT).show()
                showGate()
            }
        }
    }

    private fun showSetPin() {
        gateShowing = true
        askPin("Create a PIN (4+ digits)", true) { pin ->
            if (pin.length >= 4) {
                Prefs.setPin(this, pin)
                unlocked()
            } else {
                Toast.makeText(this, "At least 4 digits", Toast.LENGTH_SHORT).show()
                showSetPin()
            }
        }
    }

    private fun changePin() {
        askPin("Current PIN", false) { old ->
            if (!Prefs.checkPin(this, old)) {
                Toast.makeText(this, "Wrong PIN", Toast.LENGTH_SHORT).show()
            } else {
                askPin("New PIN (4+ digits)", false) { pin ->
                    if (pin.length >= 4) {
                        Prefs.setPin(this, pin)
                        Toast.makeText(this, "PIN changed", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "At least 4 digits", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    // ---------- UI ----------

    private fun buildUi() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(WColors.SPACE)
            fitsSystemWindows = true
        }

        val eye = HushLogoView(this)
        root.addView(eye, LinearLayout.LayoutParams(-1, dp(120)).apply { topMargin = dp(8) })

        val title = TextView(this).apply {
            text = "HUSH"
            setTextColor(WColors.GOLD)
            textSize = 26f
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD)
            letterSpacing = 0.4f
        }
        root.addView(title, LinearLayout.LayoutParams(-1, -2))

        statusText = TextView(this).apply {
            setTextColor(WColors.CREAM)
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }
        root.addView(statusText, LinearLayout.LayoutParams(-1, -2))

        val b1 = wButton("1. Accessibility").apply {
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        val b2 = wButton("2. Notifications").apply {
            setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        }
        val b3 = wButton("3. Overlay").apply {
            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                )
            }
        }
        val b4 = wButton("Change PIN").apply { setOnClickListener { changePin() } }
        root.addView(btnRow(b1, b2))
        root.addView(btnRow(b3, b4))

        val search = EditText(this).apply {
            hint = "Search apps"
            setTextColor(WColors.CREAM)
            setHintTextColor(0x88F3E3C3.toInt())
            setSingleLine(true)
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = rounded(0x33FFFFFF, dp(12).toFloat())
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    query = s?.toString()?.trim()?.lowercase() ?: ""
                    applyFilter()
                }
            })
        }
        root.addView(search, LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(dp(12), dp(8), dp(12), dp(4))
        })

        val list = ListView(this).apply {
            divider = ColorDrawable(0x22FFC72C)
            dividerHeight = 1
            adapter = this@MainActivity.adapter
        }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))

        val credit = TextView(this).apply {
            text = "Made by Clio"
            setTextColor(0x66F4C542)
            textSize = 11f
            gravity = Gravity.CENTER
            letterSpacing = 0.15f
            setPadding(dp(8), dp(6), dp(8), dp(10))
        }
        root.addView(credit, LinearLayout.LayoutParams(-1, -2))

        setContentView(root)
    }

    private fun btnRow(a: View, b: View): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(12), dp(3), dp(12), dp(3))
            addView(a, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(4) })
            addView(b, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(4) })
        }

    private fun refreshStatus() {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
        val a11y = enabled.contains(packageName) && enabled.contains("AppLockService")
        val notif = NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)
        val overlay = Settings.canDrawOverlays(this)
        fun m(ok: Boolean) = if (ok) "\u2714" else "\u2716"
        statusText.text = "${m(a11y)} Accessibility   ${m(notif)} Notifications   ${m(overlay)} Overlay"
    }

    // ---------- App list ----------

    private fun loadApps() {
        Thread {
            val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val pkgs = packageManager.queryIntentActivities(q, 0)
                .map { it.activityInfo.packageName }
                .distinct()
                .filter { it != packageName }
            val rows = pkgs.mapNotNull {
                try {
                    val info = packageManager.getApplicationInfo(it, 0)
                    Row(it, packageManager.getApplicationLabel(info).toString(), packageManager.getApplicationIcon(info))
                } catch (e: Exception) {
                    null
                }
            }.sortedBy { it.label.lowercase() }
            runOnUiThread {
                all.clear()
                all.addAll(rows)
                applyFilter()
            }
        }.start()
    }

    private fun applyFilter() {
        shown.clear()
        shown.addAll(if (query.isEmpty()) all else all.filter { it.label.lowercase().contains(query) })
        adapter.notifyDataSetChanged()
    }

    private fun makeRow(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        val icon = ImageView(this)
        row.addView(icon, LinearLayout.LayoutParams(dp(40), dp(40)))
        val name = TextView(this).apply {
            setTextColor(WColors.CREAM)
            textSize = 15f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(12), 0, dp(8), 0)
        }
        row.addView(name, LinearLayout.LayoutParams(0, -2, 1f))
        val lock = CheckBox(this).apply {
            text = "Lock"
            setTextColor(WColors.GOLD)
            buttonTintList = ColorStateList.valueOf(WColors.GOLD)
        }
        val mask = CheckBox(this).apply {
            text = "Mask"
            setTextColor(WColors.EVE)
            buttonTintList = ColorStateList.valueOf(WColors.EVE)
        }
        row.addView(lock, LinearLayout.LayoutParams(-2, -2))
        row.addView(mask, LinearLayout.LayoutParams(-2, -2))
        row.tag = Holder(icon, name, lock, mask)
        return row
    }

    private inner class Ad : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(position: Int): Any = shown[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val v = convertView ?: makeRow()
            val h = v.tag as Holder
            val r = shown[position]
            val ctx = this@MainActivity

            h.icon.setImageDrawable(r.icon)
            h.name.text = r.label

            h.lock.setOnCheckedChangeListener(null)
            h.mask.setOnCheckedChangeListener(null)
            h.lock.isChecked = r.pkg in Prefs.locked(ctx)
            h.mask.isChecked = r.pkg in Prefs.masked(ctx)

            h.lock.setOnCheckedChangeListener { _, on ->
                Prefs.setLocked(ctx, r.pkg, on)
                if (!on && h.mask.isChecked) h.mask.isChecked = false
            }
            h.mask.setOnCheckedChangeListener { _, on ->
                Prefs.setMasked(ctx, r.pkg, on)
                if (on && !h.lock.isChecked) h.lock.isChecked = true
            }
            return v
        }
    }
}
