package com.rvx.galeria

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AlbumActivity : AppCompatActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val items = Session.albumItems
        if (items.isEmpty()) { finish(); return }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK); fitsSystemWindows = true }
        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(8), dp(12), dp(8), dp(8)) }
        head.addView(actionBtn("←") { finish() })
        head.addView(TextView(this).apply { text = Session.albumTitle; textSize = 22f; setTextColor(Color.WHITE) })
        root.addView(head)
        val rv = RecyclerView(this)
        val overlay = Prefs.bool(this, "overlay", false)
        rv.layoutManager = GridLayoutManager(this, Prefs.str(this, "cols", "4").toInt())
        rv.adapter = CellAdapter(
            items.map { Cell(it.uri, null, if (it.isVideo) "▶" else null, if (overlay) "${it.name}\n${it.w}×${it.h}" else null) }, false
        ) { pos ->
            Session.list = items
            startActivity(Intent(this, ViewerActivity::class.java).putExtra("pos", pos))
        }
        root.addView(rv, LinearLayout.LayoutParams(MATCH, 0, 1f))
        setContentView(root)
    }
}
