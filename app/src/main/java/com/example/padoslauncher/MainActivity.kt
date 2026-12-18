package com.example.padoslauncher

import android.app.Activity
import android.app.AlertDialog
import android.app.SearchManager
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.MotionEvent
import android.view.animation.Animation
import android.view.animation.RotateAnimation
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private data class LaunchApp(val title: String, val packageName: String, val info: ResolveInfo)
    private val allApps = mutableListOf<LaunchApp>()
    private lateinit var grid: GridView
    private lateinit var search: EditText
    private lateinit var adapter: AppsAdapter
    private lateinit var dock: LinearLayout
    private var currentApps = mutableListOf<LaunchApp>()
    private var editMode = false
    private val holdHandler = Handler(Looper.getMainLooper())
    private lateinit var editActions: LinearLayout
    private val prefs by lazy { getSharedPreferences("pados_settings", MODE_PRIVATE) }
    private var appearance: String
        get() = prefs.getString("appearance", "default") ?: "default"
        set(value) { prefs.edit().putString("appearance", value).apply() }
    private var iconScale: String
        get() = prefs.getString("icon_scale", "default") ?: "default"
        set(value) { prefs.edit().putString("icon_scale", value).apply() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(18, 29, 58)
        window.navigationBarColor = Color.rgb(18, 29, 58)
        window.decorView.systemUiVisibility = 0
        loadApps()
        buildHome()
    }

    private fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val found = packageManager.queryIntentActivities(intent, 0)
        allApps.clear()
        found.mapNotNull { ri ->
            val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == packageName) return@mapNotNull null
            LaunchApp(ri.loadLabel(packageManager).toString(), pkg, ri)
        }.distinctBy { it.packageName }.sortedBy { it.title.lowercase(Locale.getDefault()) }
            .forEach { allApps.add(it) }
    }

    private fun buildHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(18), dp(24), dp(10))
            background = homeBackground()
        }
        attachLongPressEdit(root)

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "   PadOS"
            textSize = 20f; setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD)
        }
        top.addView(brand, LinearLayout.LayoutParams(0, dp(42), 1f))
        val date = TextView(this).apply {
            text = SimpleDateFormat("EEEE, d MMMM", Locale.ENGLISH).format(Date())
            textSize = 13f; setTextColor(0xFFE3E9FF.toInt()); gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(date)
        val plus = TextView(this).apply {
            text = "+"; textSize = 28f; setTextColor(Color.WHITE)
            gravity = Gravity.CENTER; setPadding(dp(12), 0, dp(4), 0)
            setOnClickListener { showPlusMenu() }
        }
        attachLongPressEdit(plus)
        top.addView(plus, LinearLayout.LayoutParams(dp(48), dp(42)))
        root.addView(top)
        editActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END or Gravity.CENTER_VERTICAL
            visibility = View.GONE
        }
        val customize = TextView(this).apply {
            text = "Customize"; textSize = 14f; setTextColor(Color.WHITE)
            setPadding(dp(16), dp(8), dp(16), dp(8)); background = rounded(0x55FFFFFF, 20)
            setOnClickListener { showCustomizeDialog() }
        }
        editActions.addView(customize)
        root.addView(editActions, LinearLayout.LayoutParams(-1, dp(42)))

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(10), dp(8), dp(12))
        }
        val clock = TextView(this).apply {
            text = SimpleDateFormat("h:mm", Locale.getDefault()).format(Date())
            textSize = 54f; setTextColor(Color.WHITE); setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL))
            gravity = Gravity.CENTER
        }
        hero.addView(clock)
        val subtitle = TextView(this).apply {
            text = SimpleDateFormat("EEEE, MMMM d", Locale.ENGLISH).format(Date())
            textSize = 15f; setTextColor(0xFFE0E7FF.toInt()); gravity = Gravity.CENTER
        }
        hero.addView(subtitle)
        root.addView(hero)
        attachLongPressEdit(hero)

        search = EditText(this).apply {
            hint = "Search apps"
            setHintTextColor(0xFFDFE5F5.toInt()); setTextColor(Color.WHITE)
            textSize = 15f; singleLine = true
            setPadding(dp(18), 0, dp(18), 0)
            background = rounded(0x35FFFFFF, 28)
            compoundDrawablePadding = dp(8)
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(46)).apply { bottomMargin = dp(12) })
        attachLongPressEdit(search)

        grid = GridView(this).apply {
            numColumns = if (resources.configuration.orientation == 2) 6 else 4
            horizontalSpacing = dp(8); verticalSpacing = dp(10)
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            selector = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
        }
        currentApps = allApps.toMutableList()
        adapter = AppsAdapter(currentApps)
        grid.adapter = adapter
        grid.setOnItemClickListener { _, _, position, _ -> launch(currentApps[position]) }
        attachLongPressEdit(grid)
        root.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))

        val dockCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = rounded(0x55FFFFFF, 30)
        }
        dock = dockCard
        attachLongPressEdit(dockCard)
        buildDock()
        root.addView(dockCard, LinearLayout.LayoutParams(-1, dp(76)).apply {
            topMargin = dp(10); bottomMargin = dp(4)
        })
        val hint = TextView(this).apply {
            text = "Hold the screen for 2–3 seconds to edit  •  ${allApps.size} apps"
            textSize = 11f; setTextColor(0xBFFFFFFF.toInt()); gravity = Gravity.CENTER
        }
        root.addView(hint, LinearLayout.LayoutParams(-1, dp(22)))
        setContentView(root)

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim()?.lowercase(Locale.getDefault()).orEmpty()
                currentApps.clear()
                currentApps.addAll(allApps.filter { it.title.lowercase(Locale.getDefault()).contains(q) })
                adapter.notifyDataSetChanged()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun buildDock() {
        dock.removeAllViews()
        val pinned = allApps.take(5)
        if (pinned.isEmpty()) return
        pinned.forEach { app ->
            val item = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
            val icon = ImageView(this).apply {
                setImageDrawable(app.info.loadIcon(packageManager)); scaleType = ImageView.ScaleType.FIT_CENTER
                applyIconAppearance(this)
                setOnClickListener { launch(app) }
            }
            item.addView(icon, LinearLayout.LayoutParams(dp(42), dp(42)))
            if (editMode) startWiggle(item)
            dock.addView(item, LinearLayout.LayoutParams(0, -1, 1f))
        }
    }

    private inner class AppsAdapter(private val items: MutableList<LaunchApp>) : BaseAdapter() {
        override fun getCount() = items.size
        override fun getItem(position: Int) = items[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val app = items[position]
            val cell = (convertView as? LinearLayout) ?: LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(3), dp(5), dp(3), dp(5))
            }
            cell.removeAllViews()
            val icon = ImageView(this@MainActivity).apply {
                setImageDrawable(app.info.loadIcon(packageManager)); scaleType = ImageView.ScaleType.FIT_CENTER
                applyIconAppearance(this)
            }
            val iconSize = when (iconScale) { "small" -> 46; "large" -> 64; else -> 54 }
            cell.addView(icon, LinearLayout.LayoutParams(dp(iconSize), dp(iconSize)))
            val label = TextView(this@MainActivity).apply {
                text = app.title; textSize = 11.5f; setTextColor(Color.WHITE)
                gravity = Gravity.CENTER; maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END
                setShadowLayer(3f, 0f, 1f, 0x99000000.toInt())
            }
            cell.addView(label, LinearLayout.LayoutParams(-1, dp(34)))
            if (editMode) startWiggle(cell)
            return cell
        }
    }

    private fun launch(app: LaunchApp) {
        val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName)
        if (launchIntent != null) try { startActivity(launchIntent) } catch (_: Exception) {
            Toast.makeText(this, "Couldn't open ${app.title}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun attachLongPressEdit(view: View) {
        var pending: Runnable? = null
        view.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val task = Runnable { enterEditMode() }
                    pending = task
                    holdHandler.postDelayed(task, 2200L)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    pending?.let { holdHandler.removeCallbacks(it) }
                    pending = null
                }
            }
            false
        }
    }

    private fun applyIconAppearance(icon: ImageView) {
        when (appearance) {
            "dark" -> icon.setColorFilter(0xFFF4F5FA.toInt(), android.graphics.PorterDuff.Mode.SRC_IN)
            "tinted" -> icon.setColorFilter(0xFFB9A5FF.toInt(), android.graphics.PorterDuff.Mode.SRC_IN)
            "clear" -> { icon.clearColorFilter(); icon.alpha = 0.82f }
            else -> { icon.clearColorFilter(); icon.alpha = 1f }
        }
    }

    private fun homeBackground(): android.graphics.drawable.Drawable {
        val colors = when (appearance) {
            "clear" -> intArrayOf(0x663B4B68, 0x553A4963, 0x44202D45)
            "dark" -> intArrayOf(0xFF090A0F.toInt(), 0xFF171923.toInt(), 0xFF08090D.toInt())
            "tinted" -> intArrayOf(0xFF5A3D83.toInt(), 0xFF315E87.toInt(), 0xFF243B66.toInt())
            else -> intArrayOf(0xFF162752.toInt(), 0xFF434E8F.toInt(), 0xFF1E345E.toInt())
        }
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, colors)
    }

    private fun enterEditMode() {
        if (editMode) return
        editMode = true
        editActions.visibility = View.VISIBLE
        adapter.notifyDataSetChanged()
        buildDock()
        Toast.makeText(this, "Home Screen Editing • Tap + to customize", Toast.LENGTH_SHORT).show()
    }

    private fun exitEditMode() {
        editMode = false
        editActions.visibility = View.GONE
        adapter.notifyDataSetChanged()
        buildDock()
    }

    private fun startWiggle(view: View) {
        val anim = RotateAnimation(-1.7f, 1.7f, Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f).apply {
            duration = 115; repeatMode = Animation.REVERSE; repeatCount = Animation.INFINITE
        }
        view.startAnimation(anim)
    }

    private fun showPlusMenu() {
        AlertDialog.Builder(this).setTitle("Add to Home Screen")
            .setItems(arrayOf("Customize", "Add widget", "Done")) { _, which ->
                when (which) {
                    0 -> { if (!editMode) enterEditMode(); showCustomizeDialog() }
                    1 -> showWidgetChoices()
                    2 -> exitEditMode()
                }
            }.show()
    }

    private fun showWidgetChoices() {
        AlertDialog.Builder(this).setTitle("Add a widget")
            .setItems(arrayOf("Clock widget", "Calendar widget", "Weather widget (coming soon)")) { _, which ->
                val msg = when (which) {
                    0 -> "Clock widget option selected"
                    1 -> "Calendar widget option selected"
                    else -> "Weather widget is not available yet"
                }
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            }.show()
    }

    private fun showCustomizeDialog() {
        val options = arrayOf(
            "Default — original appearance",
            "Clear — translucent glass appearance",
            "Dark — dark appearance",
            "Tinted — colorful tinted appearance",
            "Icon Size — Small / Default / Large"
        )
        AlertDialog.Builder(this).setTitle("Customize")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> applyAppearance("default")
                    1 -> applyAppearance("clear")
                    2 -> applyAppearance("dark")
                    3 -> applyAppearance("tinted")
                    4 -> showIconSizeDialog()
                }
            }.setNegativeButton("Close", null)
            .setPositiveButton("Done") { _, _ -> exitEditMode() }.show()
    }

    private fun applyAppearance(value: String) {
        appearance = value
        editMode = false
        buildHome()
        Toast.makeText(this, "${value.replaceFirstChar { it.uppercase() }} appearance applied", Toast.LENGTH_SHORT).show()
    }

    private fun showIconSizeDialog() {
        val options = arrayOf("Small", "Default", "Large")
        val selected = when (iconScale) { "small" -> 0; "large" -> 2; else -> 1 }
        AlertDialog.Builder(this).setTitle("Icon Size")
            .setSingleChoiceItems(options, selected) { dialog, which ->
                iconScale = when (which) { 0 -> "small"; 2 -> "large"; else -> "default" }
                editMode = false
                dialog.dismiss(); buildHome()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun showAppOptions(app: LaunchApp) {
        AlertDialog.Builder(this).setTitle(app.title)
            .setItems(arrayOf("Open app", "App info")) { _, which ->
                if (which == 0) launch(app) else {
                    val i = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    i.data = android.net.Uri.parse("package:${app.packageName}"); startActivity(i)
                }
            }.show()
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), 0x44FFFFFF)
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
