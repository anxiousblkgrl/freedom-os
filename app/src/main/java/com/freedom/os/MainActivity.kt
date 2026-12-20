package com.freedom.os

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("freedom_os", MODE_PRIVATE) }
    private val spaces = mutableListOf<String>()
    private var activeSpace = "Today"
    private lateinit var root: LinearLayout
    private lateinit var spaceBar: LinearLayout
    private lateinit var content: LinearLayout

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
    private fun text(value: String, size: Float, color: Int = Color.WHITE) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color); setPadding(dp(12), dp(9), dp(12), dp(9))
    }

    private fun render() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(26), dp(18), dp(18))
            setBackgroundColor(Color.rgb(8, 20, 43))
        }
        setContentView(root)
        root.addView(text("FREEDOM OS  ✦  CITY POP EDITION", 12f, Color.rgb(91, 226, 235)))
        root.addView(text("Your phone. Your universe.", 26f))
        root.addView(text("A home screen that moves with you.", 14f, Color.rgb(192, 207, 226)))

        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(text("YOUR SPACES", 12f, Color.rgb(255, 145, 127)), LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(Button(this).apply { text = "+ SPACE"; setOnClickListener { addSpace() } })
        root.addView(top)
        spaceBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        root.addView(spaceBar)
        rebuildSpaceBar()

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(Button(this).apply { text = "Rename"; setOnClickListener { renameSpace() } }, LinearLayout.LayoutParams(0, -2, 1f))
        actions.addView(Button(this).apply { text = "Remove"; setOnClickListener { removeSpace() } }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(actions)

        root.addView(text(activeSpace.uppercase(), 20f, Color.rgb(255, 181, 119)))
        root.addView(text("Shortcuts for this space", 13f, Color.rgb(192, 207, 226)))
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(content)
        populateContent()
        root.addView(text("GLOBAL TOOLBAR   •   NOTES  •   MUSIC  •   CAPTURE", 11f, Color.rgb(91, 226, 235)).apply { gravity = Gravity.CENTER })
        root.addView(Button(this).apply { text = "♫  Listening Room"; setOnClickListener { openUrl("https://radio.garden/") } })
    }

    private fun rebuildSpaceBar() {
        spaceBar.removeAllViews()
        spaces.forEach { name ->
            spaceBar.addView(Button(this).apply {
                text = if (name == activeSpace) "✦ $name" else name
                setOnClickListener { activeSpace = name; saveSpaces(); render() }
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
    }

    private fun populateContent() {
        content.removeAllViews()
        val selected = when (activeSpace.lowercase()) {
            "listen", "listening room", "music" -> listOf("Radio Garden", "myNoise", "Poolsuite")
            "read", "reading room", "books" -> listOf("Morning Paper", "Free School")
            "play", "free play", "games" -> listOf("Free Play")
            "create", "writing", "studio" -> listOf("Muse Tarot Academy", "Muse Tarot")
            else -> listOf("Morning Paper", "Muse Tarot", "Muse Tarot Academy", "Free School", "Free Play", "Radio Garden")
        }
        selected.forEach { name ->
            content.addView(Button(this).apply {
                text = "✧   $name"; setOnClickListener { shortcuts[name]?.let { openUrl(it) } }
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(5) })
        }
        content.addView(Button(this).apply { text = "＋  Quick note"; setOnClickListener { quickNote() } })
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
                    spaces[spaces.indexOf(activeSpace)] = name; activeSpace = name; saveSpaces(); render()
                }
            }.setNegativeButton("Cancel", null).show()
    }

    private fun removeSpace() {
        if (spaces.size <= 1) { Toast.makeText(this, "Keep at least one space.", Toast.LENGTH_SHORT).show(); return }
        AlertDialog.Builder(this).setTitle("Remove $activeSpace?")
            .setMessage("This removes the space from Freedom OS. It does not uninstall apps.")
            .setPositiveButton("Remove") { _, _ ->
                spaces.remove(activeSpace); activeSpace = spaces.first(); saveSpaces(); render()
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

    private fun openUrl(url: String) { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}
