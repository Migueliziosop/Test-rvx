package com.rvx.galeria

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {
    private lateinit var rv: RecyclerView
    private lateinit var tabPhotos: TextView
    private lateinit var tabAlbums: TextView
    private var tab = 1
    private var items: List<Item> = emptyList()

    private val perms: Array<String> = when {
        Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
        Build.VERSION.SDK_INT >= 29 -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }
    private val req = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { load() }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK); fitsSystemWindows = true }
        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(20), dp(20), dp(8), dp(4)) }
        head.addView(TextView(this).apply {
            text = "Galería"; textSize = 32f; setTextColor(Color.WHITE); typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }, LinearLayout.LayoutParams(0, WRAP, 1f))
        head.addView(TextView(this).apply {
            text = "⋮"; textSize = 26f; setTextColor(Color.WHITE); setPadding(dp(14), dp(6), dp(14), dp(6))
            setOnClickListener { v ->
                PopupMenu(this@MainActivity, v).apply {
                    menu.add(0, 1, 0, "Ocultar/mostrar álbumes"); menu.add(0, 2, 1, "Ajustes")
                    setOnMenuItemClickListener {
                        if (it.itemId == 1) hideDialog() else startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
                        true
                    }
                    show()
                }
            }
        })
        root.addView(head)
        val tabs = LinearLayout(this).apply { setPadding(dp(12), 0, dp(12), dp(4)) }
        tabPhotos = TextView(this).apply { text = "Fotos"; textSize = 17f; setPadding(dp(8), dp(8), dp(16), dp(8)); setOnClickListener { tab = 0; render() } }
        tabAlbums = TextView(this).apply { text = "Álbumes"; textSize = 17f; setPadding(dp(8), dp(8), dp(16), dp(8)); setOnClickListener { tab = 1; render() } }
        tabs.addView(tabPhotos); tabs.addView(tabAlbums)
        root.addView(tabs)
        rv = RecyclerView(this)
        root.addView(rv, LinearLayout.LayoutParams(MATCH, 0, 1f))
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        if (perms.all { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }) load()
        else req.launch(perms)
    }

    private fun load() {
        Thread {
            val l = Media.load(this)
            runOnUiThread { items = l; render() }
        }.start()
    }

    private fun visible(): List<Item> {
        val hidden = if (Prefs.bool(this, "showHidden", false)) emptySet() else Prefs.hidden(this)
        return items.filter { it.bucketId !in hidden }
    }

    private fun render() {
        tabPhotos.setTextColor(if (tab == 0) Color.WHITE else GRAY)
        tabAlbums.setTextColor(if (tab == 1) Color.WHITE else GRAY)
        val vis = visible()
        if (tab == 0) {
            val cols = Prefs.str(this, "cols", "4").toInt()
            val overlay = Prefs.bool(this, "overlay", false)
            rv.setPadding(0, 0, 0, 0)
            rv.layoutManager = GridLayoutManager(this, cols)
            rv.adapter = CellAdapter(
                vis.map { Cell(it.uri, null, if (it.isVideo) "▶" else null, if (overlay) "${it.name}\n${it.w}×${it.h}" else null) }, false
            ) { pos ->
                Session.list = vis
                startActivity(Intent(this, ViewerActivity::class.java).putExtra("pos", pos))
            }
        } else {
            val albums = vis.groupBy { it.bucketId }.map { Album(it.key, it.value[0].bucket, it.value) }
                .sortedByDescending { it.items[0].date }
            rv.layoutManager = GridLayoutManager(this, 2)
            rv.setPadding(dp(8), 0, dp(8), 0)
            rv.adapter = CellAdapter(albums.map { Cell(it.items[0].uri, it.name, null, "${it.items.size}") }, true) { pos ->
                Session.albumTitle = albums[pos].name
                Session.albumItems = albums[pos].items
                startActivity(Intent(this, AlbumActivity::class.java))
            }
        }
    }

    private fun hideDialog() {
        val groups = items.groupBy { it.bucketId }.values.sortedBy { it[0].bucket.lowercase() }
        val ids = groups.map { it[0].bucketId }
        val names = groups.map { "${it[0].bucket} (${it.size})" }.toTypedArray()
        val hidden = Prefs.hidden(this)
        val checked = BooleanArray(ids.size) { ids[it] in hidden }
        AlertDialog.Builder(this).setTitle("Álbumes ocultos (marcados)")
            .setMultiChoiceItems(names, checked) { _, i, b -> checked[i] = b }
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Aplicar") { _, _ ->
                Prefs.setHidden(this, ids.filterIndexed { i, _ -> checked[i] }.toSet())
                render()
            }.show()
    }
}
