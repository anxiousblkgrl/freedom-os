package com.freedom.os

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.pm.PackageManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("freedom_os", MODE_PRIVATE) }
    private val spaces = mutableListOf<String>()
    private var activeSpace = "Today"
    private lateinit var root: LinearLayout
    private lateinit var spaceBar: LinearLayout
    private lateinit var content: GridLayout

    private val shortcuts = linkedMapOf(
        "Morning Paper" to "https://freedoms-morning-paper.netlify.app/",
        "Muse Tarot" to "https://musetarot.netlify.app/",
        "Muse Tarot Academy" to "https://muse-tarot-flow.base44.app",
        "Free School" to "https://free-school.itsfreedom.chatgpt.site",
        "Free Play" to "https://free-play-freedom-games.itsfreedom.chatgpt.site",
        "Radio Garden" to "https://radio.garden/",
        "myNoise" to "https://mynoise.net/",
        "Poolsuite" to "https://poolsuite.net/",
        "Bookshelf" to "https://archive.org/details/texts",
        "Project Gutenberg" to "https://www.gutenberg.org/",
        "LibriVox" to "https://librivox.org/"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(246, 242, 230)
        window.navigationBarColor = Color.rgb(246, 242, 230)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        spaces.addAll(prefs.getString("spaces", "Today|Create|Read|Listen|Play").orEmpty().split("|").filter { it.isNotBlank() })
        if (spaces.isEmpty()) spaces.addAll(listOf("Today", "Create", "Read", "Listen", "Play"))
        activeSpace = prefs.getString("active_space", spaces.first()) ?: spaces.first()
        if (activeSpace !in spaces) activeSpace = spaces.first()
        render()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private val ink = Color.rgb(22, 43, 58)
    private val muted = Color.rgb(100, 119, 126)
    private val coral = Color.rgb(242, 111, 91)
    private val aqua = Color.rgb(73, 174, 174)
    private val cream = Color.rgb(246, 242, 230)

    private fun shape(color: Int, radius: Int = 18, stroke: Int = Color.TRANSPARENT): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
        }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
            includeFontPadding = true
        }

    private fun sectionTitle(value: String): TextView = label(value, 17f, ink, true).apply {
        setPadding(0, dp(22), 0, dp(10))
    }

    private fun render() {
        val scroll = ScrollView(this)
        scroll.setFillViewport(true)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(15), dp(20), dp(24))
            setBackgroundColor(cream)
        }
        scroll.addView(root)
        setContentView(scroll)

        val masthead = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        masthead.addView(label("freedom os", 22f, ink, true), LinearLayout.LayoutParams(0, -2, 1f))
        masthead.addView(label(SimpleDateFormat("EEE  ·  MMM d", Locale.getDefault()).format(Date()), 11f, muted, true))
        root.addView(masthead)
        root.addView(label("YOUR SPACE. YOUR WAY.", 9f, aqua, true).apply {
            letterSpacing = 0.18f
            setPadding(0, dp(2), 0, dp(13))
        })

        val hero = FrameLayout(this).apply {
            background = shape(Color.WHITE, 22)
            clipToOutline = true
        }
        hero.addView(SunsetScene(this), FrameLayout.LayoutParams(-1, dp(188)))
        val heroText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(15), dp(17), dp(10))
        }
        val greeting = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "A fresh little start."
            in 12..17 -> "Make room for the good stuff."
            else -> "The day is still yours."
        }
        heroText.addView(label(greeting, 12f, Color.WHITE, true))
        heroText.addView(label("Your phone.\nYour universe.", 27f, Color.WHITE, true).apply {
            setShadowLayer(dp(4).toFloat(), 0f, dp(2).toFloat(), Color.rgb(28, 50, 72))
            setPadding(0, dp(5), 0, dp(5))
        })
        heroText.addView(label("A little space to do life your way.", 11f, Color.WHITE))
        hero.addView(heroText, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))
        root.addView(hero, LinearLayout.LayoutParams(-1, dp(188)).apply { bottomMargin = dp(4) })

        val heading = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        heading.addView(sectionTitle("Your spaces"), LinearLayout.LayoutParams(0, -2, 1f))
        heading.addView(actionText("APPS", aqua) { showAppLibrary() })
        heading.addView(actionText("+ make a space", coral) { addSpace() })
        root.addView(heading)

        val horizontal = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        spaceBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        horizontal.addView(spaceBar)
        root.addView(horizontal)
        rebuildSpaceBar()

        val editRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        editRow.addView(actionText("EDIT", muted) { renameSpace() })
        editRow.addView(actionText("REMOVE", muted) { removeSpace() })
        root.addView(editRow)

        root.addView(sectionTitle("Now entering"))
        root.addView(label(activeSpace, 24f, ink, true))
        root.addView(label(spaceSubtitle(), 12f, muted).apply { setPadding(0, dp(2), 0, dp(10)) })

        content = GridLayout(this).apply { columnCount = 2; useDefaultMargins = false }
        root.addView(content)
        populateContent()

        root.addView(sectionTitle("The little helpers"))
        val helperRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = shape(Color.rgb(255, 255, 255), 18, Color.rgb(222, 217, 202))
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }
        helperRow.addView(helper("♫", "Listen") { openUrl("https://radio.garden/") }, LinearLayout.LayoutParams(0, -2, 1f))
        helperRow.addView(helper("✎", "Notes") { quickNote() }, LinearLayout.LayoutParams(0, -2, 1f))
        helperRow.addView(helper("▣", "Capture") { captureInfo() }, LinearLayout.LayoutParams(0, -2, 1f))
        helperRow.addView(helper("☼", "Focus") { Toast.makeText(this, "Focus tools are coming in a future update.", Toast.LENGTH_SHORT).show() }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(helperRow)
        root.addView(label("COLLECT MOMENTS. FOLLOW CURIOSITY. REPEAT.", 9f, muted, true).apply {
            gravity = Gravity.CENTER
            letterSpacing = 0.08f
            setPadding(0, dp(20), 0, 0)
        })
    }

    private fun actionText(value: String, color: Int, action: () -> Unit): TextView =
        label(value, 10f, color, true).apply {
            setPadding(dp(8), dp(12), dp(8), dp(12))
            setOnClickListener { action() }
        }

    private fun spaceSubtitle(): String = when (activeSpace.lowercase(Locale.getDefault())) {
        "today" -> "A landing place for whatever kind of day this is."
        "create" -> "Ideas, experiments, words and works in progress."
        "read" -> "Books, lessons, articles and rabbit holes."
        "listen" -> "Soundtracks, radio and a change of atmosphere."
        "play" -> "Games, experiments and unapologetic fun."
        else -> "A little world, arranged exactly how you like it."
    }

    private fun rebuildSpaceBar() {
        spaceBar.removeAllViews()
        val accents = listOf(Color.rgb(242, 111, 91), Color.rgb(76, 170, 177), Color.rgb(235, 178, 90), Color.rgb(139, 128, 177), Color.rgb(92, 145, 117))
        val symbols = listOf("☼", "✳", "▤", "♫", "▦", "✦", "◈")
        spaces.forEachIndexed { index, name ->
            val selected = name == activeSpace
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(13), dp(10), dp(13), dp(10))
                background = shape(if (selected) Color.rgb(255, 255, 255) else Color.rgb(237, 232, 218), 15,
                    if (selected) accents[index % accents.size] else Color.rgb(226, 219, 201))
                setOnClickListener { activeSpace = name; saveSpaces(); render() }
            }
            val icon = label(symbols[index % symbols.size], 23f, accents[index % accents.size], true)
            icon.gravity = Gravity.CENTER
            tile.addView(icon)
            tile.addView(label(name, 11f, ink, selected).apply { gravity = Gravity.CENTER; setPadding(0, dp(4), 0, 0) })
            spaceBar.addView(tile, LinearLayout.LayoutParams(dp(83), dp(82)).apply { rightMargin = dp(8); bottomMargin = dp(6) })
        }
    }

    private fun populateContent() {
        content.removeAllViews()
        val selected = when (activeSpace.lowercase(Locale.getDefault())) {
            "listen", "listening room", "music" -> listOf("Radio Garden", "myNoise", "Poolsuite")
            "read", "reading room", "books" -> listOf("Bookshelf", "Project Gutenberg", "LibriVox", "Morning Paper", "Free School")
            "play", "free play", "games" -> listOf("Free Play")
            "create", "writing", "studio" -> listOf("Muse Tarot Academy", "Muse Tarot")
            else -> listOf("Morning Paper", "Muse Tarot", "Free School", "Free Play", "Muse Tarot Academy", "Radio Garden")
        }
        val descriptions = mapOf(
            "Morning Paper" to "Your daily editorial",
            "Muse Tarot" to "Cards, reflection & insight",
            "Muse Tarot Academy" to "Learn the language of tarot",
            "Free School" to "Your own learning lounge",
            "Free Play" to "Games & new worlds",
            "Radio Garden" to "Radio from everywhere",
            "myNoise" to "Build your soundscape",
            "Poolsuite" to "Poolside internet radio",
            "Bookshelf" to "Browse free ebooks & texts",
            "Project Gutenberg" to "Free classic ebooks",
            "LibriVox" to "Free public-domain audiobooks"
        )
        val symbols = mapOf("Morning Paper" to "✷", "Muse Tarot" to "☾", "Muse Tarot Academy" to "✧", "Free School" to "▤", "Free Play" to "▦", "Radio Garden" to "♫", "myNoise" to "◉", "Poolsuite" to "☼", "Bookshelf" to "▤", "Project Gutenberg" to "✧", "LibriVox" to "♫")
        val colors = listOf(Color.rgb(250, 224, 205), Color.rgb(211, 235, 229), Color.rgb(235, 226, 199), Color.rgb(226, 218, 239))
        selected.forEachIndexed { index, name ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(12), dp(12))
                background = shape(colors[index % colors.size], 16)
                setOnClickListener { shortcuts[name]?.let { openWindow(name, it) } }
                isClickable = true
                isFocusable = true
            }
            tile.addView(label(symbols[name] ?: "✦", 25f, if (index % 2 == 0) coral else aqua, true))
            tile.addView(label(name, 14f, ink, true).apply { setPadding(0, dp(5), 0, dp(2)) })
            tile.addView(label(descriptions[name] ?: "Open your space", 10f, muted))
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = dp(108)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            }
            content.addView(tile, params)
        }
        val noteTile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(12), dp(12))
            background = shape(Color.rgb(36, 61, 76), 16)
            setOnClickListener { quickNote() }
        }
        noteTile.addView(label("＋", 24f, Color.rgb(255, 190, 143), true))
        noteTile.addView(label("Quick note", 14f, Color.WHITE, true))
        noteTile.addView(label("Catch it before it goes", 10f, Color.rgb(213, 226, 222)))
        content.addView(noteTile, GridLayout.LayoutParams().apply {
            width = 0; height = dp(108); columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            setMargins(dp(4), dp(4), dp(4), dp(4))
        })
    }

    private fun helper(symbol: String, title: String, action: () -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(3), dp(7), dp(3), dp(7))
            addView(label(symbol, 20f, coral, true))
            addView(label(title, 10f, ink, true))
            setOnClickListener { action() }
        }

    private fun saveSpaces() {
        prefs.edit().putString("spaces", spaces.joinToString("|")).putString("active_space", activeSpace).apply()
    }

    private fun addSpace() {
        val input = EditText(this).apply { hint = "Name your space" }
        AlertDialog.Builder(this).setTitle("Make it yours").setView(input)
            .setPositiveButton("Create") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty() && name !in spaces) { spaces.add(name); activeSpace = name; saveSpaces(); render() }
            }.setNegativeButton("Cancel", null).show()
    }

    private fun renameSpace() {
        val input = EditText(this).apply { setText(activeSpace) }
        AlertDialog.Builder(this).setTitle("Rename space").setView(input)
            .setPositiveButton("Save") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty() && name !in spaces) {
                    spaces[spaces.indexOf(activeSpace)] = name
                    activeSpace = name
                    saveSpaces()
                    render()
                } else if (name == activeSpace) Toast.makeText(this, "No change made.", Toast.LENGTH_SHORT).show()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun removeSpace() {
        if (spaces.size <= 1) {
            Toast.makeText(this, "Keep at least one space.", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this).setTitle("Remove $activeSpace?")
            .setMessage("This removes the space from Freedom OS. It does not uninstall apps.")
            .setPositiveButton("Remove") { _, _ ->
                spaces.remove(activeSpace)
                activeSpace = spaces.first()
                saveSpaces()
                render()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun quickNote() {
        val input = EditText(this).apply { hint = "Catch the thought before it escapes…" }
        AlertDialog.Builder(this).setTitle("Quick note").setView(input)
            .setPositiveButton("Save") { _, _ ->
                val old = prefs.getString("notes", "").orEmpty()
                prefs.edit().putString("notes", (old + "\n" + input.text.toString().trim()).trim()).apply()
                Toast.makeText(this, "Note saved on this phone.", Toast.LENGTH_SHORT).show()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun captureInfo() {
        AlertDialog.Builder(this).setTitle("Capture")
            .setMessage("Screen recording and screenshot shortcuts need Android's system capture permissions. We'll add those controls in a future update.")
            .setPositiveButton("Got it", null).show()
    }

    private fun openUrl(url: String) { openWindow("Web app", url) }

    private fun openWindow(title: String, url: String) {
        val dialog = Dialog(this)
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = shape(Color.rgb(250, 248, 240), 18, Color.rgb(73, 174, 174))
            clipToOutline = true
        }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(13), dp(9), dp(8), dp(9))
            setBackgroundColor(Color.rgb(22, 43, 58))
        }
        bar.addView(label("▣  $title", 13f, Color.WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(label("−", 23f, Color.rgb(255, 190, 143), true).apply {
            setPadding(dp(12), 0, dp(12), 0)
            setOnClickListener { dialog.dismiss(); Toast.makeText(this@MainActivity, "$title minimized. Reopen it from your space.", Toast.LENGTH_SHORT).show() }
        })
        bar.addView(label("×", 23f, Color.WHITE, true).apply {
            setPadding(dp(10), 0, dp(5), 0)
            setOnClickListener { dialog.dismiss() }
        })
        val web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            loadUrl(url)
        }
        shell.addView(bar, LinearLayout.LayoutParams(-1, dp(48)))
        shell.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        dialog.setContentView(shell)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.setOnDismissListener { web.destroy() }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * .94f).toInt(), (resources.displayMetrics.heightPixels * .78f).toInt())
    }

    private fun showAppLibrary() {
        val pm = packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launcher, PackageManager.MATCH_ALL)
            .filter { it.activityInfo.packageName != packageName }
            .distinctBy { it.activityInfo.packageName }
            .sortedBy { it.loadLabel(pm).toString().lowercase(Locale.getDefault()) }
        val names = apps.map { it.loadLabel(pm).toString() }.toTypedArray()
        if (apps.isEmpty()) {
            AlertDialog.Builder(this).setTitle("App library").setMessage("No launchable apps were found on this phone.")
                .setPositiveButton("Close", null).show()
            return
        }
        AlertDialog.Builder(this).setTitle("Your app library").setItems(names) { _, which ->
            val launch = pm.getLaunchIntentForPackage(apps[which].activityInfo.packageName)
            if (launch != null) startActivity(launch)
        }.setNegativeButton("Close", null).show()
    }

    private inner class SunsetScene(context: Activity) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            paint.shader = LinearGradient(0f, 0f, w, h, intArrayOf(Color.rgb(245, 173, 139), Color.rgb(117, 174, 183), Color.rgb(41, 89, 112)), null, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null
            paint.color = Color.rgb(255, 220, 157)
            canvas.drawCircle(w * .78f, h * .34f, h * .23f, paint)
            paint.color = Color.rgb(243, 157, 132)
            for (i in 0..3) canvas.drawRect(w * .61f, h * (.28f + i * .045f), w * .95f, h * (.30f + i * .045f), paint)
            paint.color = Color.rgb(41, 85, 105)
            val buildings = listOf(0.02f to .48f, .13f to .36f, .24f to .43f, .36f to .29f, .49f to .40f, .59f to .33f, .88f to .42f, .96f to .31f)
            buildings.forEachIndexed { i, pair ->
                val x = w * pair.first
                val top = h * pair.second
                val bw = w * if (i % 3 == 0) .075f else .055f
                canvas.drawRect(x, top, x + bw, h * .76f, paint)
                paint.color = Color.rgb(255, 221, 169)
                for (row in 0..3) for (col in 0..1) {
                    val wx = x + bw * (.2f + col * .43f)
                    val wy = top + h * (.05f + row * .065f)
                    canvas.drawRect(wx, wy, wx + dp(2), wy + dp(3), paint)
                }
                paint.color = Color.rgb(41, 85, 105)
            }
            paint.color = Color.rgb(29, 100, 119)
            canvas.drawRect(0f, h * .77f, w, h, paint)
            paint.color = Color.rgb(121, 203, 197)
            for (i in 0..9) {
                val x = w * (i / 10f)
                canvas.drawRect(x, h * (.82f + (i % 3) * .035f), x + w * .07f, h * (.83f + (i % 3) * .035f), paint)
            }
            paint.color = Color.rgb(24, 70, 83)
            canvas.drawRect(w * .06f, h * .62f, w * .075f, h * .86f, paint)
            for (i in 0..5) {
                val angle = i * .52f
                val sx = w * .067f
                val sy = h * .64f
                paint.strokeWidth = dp(3).toFloat()
                canvas.drawLine(sx, sy, sx + kotlin.math.cos(angle) * w * .11f, sy - h * (.10f + (i % 2) * .04f), paint)
            }
        }
    }
}
