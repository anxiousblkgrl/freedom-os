package com.freedom.os

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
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
        "Poolsuite" to "https://poolsuite.net/"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        spaces.addAll(prefs.getString("spaces", "Today|Create|Read|Listen|Play").orEmpty().split("|").filter { it.isNotBlank() })
        if (spaces.isEmpty()) spaces.addAll(listOf("Today", "Create", "Read", "Listen", "Play"))
        activeSpace = prefs.getString("active_space", spaces.first()) ?: spaces.first()
        if (activeSpace !in spaces) activeSpace = spaces.first()
        render()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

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

    private fun sectionTitle(value: String): TextView = label(value.uppercase(Locale.getDefault()), 11f, Color.rgb(125, 222, 231), true).apply {
        letterSpacing = 0.14f
        setPadding(0, dp(22), 0, dp(10))
    }

    private fun render() {
        val scroll = ScrollView(this).apply { fillViewport = true }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(28))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(7, 17, 39), Color.rgb(16, 31, 65), Color.rgb(37, 25, 66))
            )
        }
        scroll.addView(root)
        setContentView(scroll)

        val masthead = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        masthead.addView(label("✦  FREEDOM", 14f, Color.rgb(105, 231, 235), true), LinearLayout.LayoutParams(0, -2, 1f))
        masthead.addView(label(SimpleDateFormat("EEE  •  MMM d", Locale.getDefault()).format(Date()).uppercase(Locale.getDefault()), 10f, Color.rgb(184, 199, 223), true))
        root.addView(masthead)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(20))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(20, 83, 119), Color.rgb(94, 45, 105), Color.rgb(190, 83, 91))
            ).apply { cornerRadius = dp(24).toFloat() }
        }
        val greeting = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning."
            in 12..17 -> "Good afternoon."
            else -> "Good evening."
        }
        hero.addView(label(greeting, 13f, Color.rgb(235, 242, 255)))
        hero.addView(label("Your phone.\nYour universe.", 30f, Color.WHITE, true).apply {
            setPadding(0, dp(5), 0, dp(5))
            setLineSpacing(dp(1).toFloat(), 1f)
        })
        hero.addView(label("A little more room to be all of you.", 13f, Color.rgb(239, 222, 232)))
        root.addView(hero, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18) })

        val spaceHeading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        spaceHeading.addView(sectionTitle("Your spaces"), LinearLayout.LayoutParams(0, -2, 1f))
        spaceHeading.addView(actionText("+ CREATE", Color.rgb(255, 166, 143)) { addSpace() })
        root.addView(spaceHeading)

        val horizontal = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        spaceBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        horizontal.addView(spaceBar)
        root.addView(horizontal)
        rebuildSpaceBar()

        val manage = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        manage.addView(actionText("EDIT SPACE", Color.rgb(172, 192, 220)) { renameSpace() })
        manage.addView(label("  ·  ", 12f, Color.rgb(100, 120, 155)))
        manage.addView(actionText("REMOVE", Color.rgb(172, 192, 220)) { removeSpace() })
        root.addView(manage)

        root.addView(sectionTitle("Now entering"))
        root.addView(label(activeSpace, 25f, Color.WHITE, true))
        root.addView(label(spaceSubtitle(), 12f, Color.rgb(174, 193, 219)).apply { setPadding(0, dp(3), 0, dp(12)) })

        content = GridLayout(this).apply { columnCount = 2; useDefaultMargins = false }
        root.addView(content)
        populateContent()

        root.addView(sectionTitle("Always within reach"))
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = shape(Color.rgb(20, 35, 66), 18, Color.rgb(54, 80, 119))
            setPadding(dp(6), dp(7), dp(6), dp(7))
        }
        toolbar.addView(toolbarAction("♫", "Listen") { openUrl("https://radio.garden/") }, LinearLayout.LayoutParams(0, -2, 1f))
        toolbar.addView(toolbarAction("✎", "Notes") { quickNote() }, LinearLayout.LayoutParams(0, -2, 1f))
        toolbar.addView(toolbarAction("◎", "Capture") { captureInfo() }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(toolbar)
        root.addView(label("MADE TO MOVE WITH YOU  ✦  VERSION 0.2", 9f, Color.rgb(103, 132, 170)).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(22), 0, 0)
            letterSpacing = 0.12f
        })
    }

    private fun actionText(value: String, color: Int, action: () -> Unit): TextView =
        label(value, 10f, color, true).apply {
            letterSpacing = 0.08f
            setPadding(dp(8), dp(12), dp(8), dp(12))
            setOnClickListener { action() }
        }

    private fun spaceSubtitle(): String = when (activeSpace.lowercase(Locale.getDefault())) {
        "today" -> "Your daily landing place. Start anywhere."
        "create" -> "Make things, collect ideas, follow the thread."
        "read" -> "A quiet corner for pages, lessons and rabbit holes."
        "listen" -> "Soundtracks, radio and a change of atmosphere."
        "play" -> "Games, experiments and unapologetic fun."
        else -> "Your space, your rules. Make it yours."
    }

    private fun rebuildSpaceBar() {
        spaceBar.removeAllViews()
        spaces.forEach { name ->
            val selected = name == activeSpace
            val chip = TextView(this).apply {
                text = if (selected) "✦  $name" else name
                textSize = 12f
                typeface = Typeface.create("sans-serif", if (selected) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(if (selected) Color.rgb(8, 25, 48) else Color.rgb(211, 222, 240))
                gravity = Gravity.CENTER
                setPadding(dp(15), dp(11), dp(15), dp(11))
                background = shape(if (selected) Color.rgb(105, 231, 235) else Color.rgb(27, 43, 75), 30,
                    if (selected) Color.rgb(105, 231, 235) else Color.rgb(57, 78, 113))
                setOnClickListener { activeSpace = name; saveSpaces(); render() }
            }
            spaceBar.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(8); bottomMargin = dp(8) })
        }
    }

    private fun populateContent() {
        content.removeAllViews()
        val selected = when (activeSpace.lowercase(Locale.getDefault())) {
            "listen", "listening room", "music" -> listOf("Radio Garden", "myNoise", "Poolsuite")
            "read", "reading room", "books" -> listOf("Morning Paper", "Free School")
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
            "Poolsuite" to "Poolside internet radio"
        )
        val symbols = mapOf("Morning Paper" to "✷", "Muse Tarot" to "☾", "Muse Tarot Academy" to "✧", "Free School" to "▤", "Free Play" to "⌁", "Radio Garden" to "♫", "myNoise" to "◉", "Poolsuite" to "☼")
        selected.forEachIndexed { index, name ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(14), dp(12), dp(14))
                background = shape(if (index % 3 == 0) Color.rgb(27, 49, 83) else Color.rgb(25, 39, 72), 18,
                    Color.rgb(54, 78, 117))
                setOnClickListener { shortcuts[name]?.let { openUrl(it) } }
                isClickable = true
                isFocusable = true
            }
            tile.addView(label(symbols[name] ?: "✦", 22f, when (index % 3) {
                0 -> Color.rgb(255, 164, 143)
                1 -> Color.rgb(111, 231, 229)
                else -> Color.rgb(222, 174, 255)
            }, true))
            tile.addView(label(name, 14f, Color.WHITE, true).apply { setPadding(0, dp(7), 0, dp(2)) })
            tile.addView(label(descriptions[name] ?: "Open your space", 10f, Color.rgb(169, 190, 219)))
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = dp(116)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            }
            content.addView(tile, params)
        }
        val noteTile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = shape(Color.rgb(50, 39, 76), 18, Color.rgb(113, 83, 142))
            setOnClickListener { quickNote() }
        }
        noteTile.addView(label("＋", 24f, Color.rgb(255, 174, 147), true))
        noteTile.addView(label("Quick note", 13f, Color.WHITE, true))
        noteTile.addView(label("Catch it before it goes", 10f, Color.rgb(196, 181, 220)))
        content.addView(noteTile, GridLayout.LayoutParams().apply {
            width = 0; height = dp(116); columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            setMargins(dp(4), dp(4), dp(4), dp(4))
        })
    }

    private fun toolbarAction(symbol: String, title: String, action: () -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(5), dp(4), dp(5))
            addView(label(symbol, 20f, Color.rgb(107, 225, 232), true))
            addView(label(title, 10f, Color.rgb(222, 230, 244), true))
            setOnClickListener { action() }
        }

    private fun saveSpaces() {
        prefs.edit().putString("spaces", spaces.joinToString("|")).putString("active_space", activeSpace).apply()
    }

    private fun addSpace() {
        val input = EditText(this).apply { hint = "Name your space" }
        AlertDialog.Builder(this).setTitle("Create a space").setView(input)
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
                } else if (name == activeSpace) {
                    Toast.makeText(this, "No change made.", Toast.LENGTH_SHORT).show()
                }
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
            .setMessage("Screen recording and screenshot shortcuts need Android's system capture permissions. We'll add those controls in the next pass.")
            .setPositiveButton("Got it", null).show()
    }

    private fun openUrl(url: String) {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
