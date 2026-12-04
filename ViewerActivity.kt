package com.rvx.galeria

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.format.Formatter
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.exifinterface.media.ExifInterface
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.github.chrisbanes.photoview.PhotoView
import java.text.SimpleDateFormat
import java.util.*

class ViewerActivity : AppCompatActivity() {
    private lateinit var pager: ViewPager2
    private lateinit var title: TextView
    private lateinit var top: View
    private lateinit var bottom: View
    private lateinit var btnEdit: TextView
    private val list get() = Session.list
    private val cur get() = list[pager.currentItem]

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (list.isEmpty()) { finish(); return }
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK); fitsSystemWindows = true }
        pager = ViewPager2(this)
        pager.adapter = Pager()
        pager.setCurrentItem(intent.getIntExtra("pos", 0), false)
        root.addView(pager, MATCH, MATCH)

        title = TextView(this).apply { textSize = 15f; setTextColor(Color.WHITE); maxLines = 1 }
        top = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL; background = fade(true)
            addView(actionBtn("←") { finish() }); addView(title)
        }
        root.addView(top, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.TOP))

        btnEdit = actionBtn("Editar") { startActivity(Intent(this, EditActivity::class.java).setData(cur.uri)) }
        bottom = LinearLayout(this).apply {
            background = fade(false)
            addView(actionBtn("Compartir") { share() }, LinearLayout.LayoutParams(0, WRAP, 1f))
            addView(btnEdit, LinearLayout.LayoutParams(0, WRAP, 1f))
            addView(actionBtn("Detalles") { info() }, LinearLayout.LayoutParams(0, WRAP, 1f))
        }
        root.addView(bottom, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
        setContentView(root)

        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(p: Int) { refreshBars() }
        })
        refreshBars()
    }

    private fun refreshBars() {
        title.text = cur.name
        btnEdit.visibility = if (cur.isVideo) View.GONE else View.VISIBLE
    }

    private fun toggleBars() {
        val v = if (top.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        top.visibility = v; bottom.visibility = v
    }

    private fun share() {
        val item = cur
        val i = Intent(Intent.ACTION_SEND).apply {
            type = item.mime ?: "*/*"
            putExtra(Intent.EXTRA_STREAM, item.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(i, "Compartir"))
    }

    private fun info() {
        val item = cur
        val sb = StringBuilder()
        sb.append("Nombre: ${item.name}\n")
        sb.append("Resolución: ${item.w}×${item.h}\n")
        sb.append("Tamaño: ${Formatter.formatFileSize(this, item.size)}\n")
        sb.append("Tipo: ${item.mime}\n")
        sb.append("Fecha: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(item.date * 1000))}\n")
        sb.append("Álbum: ${item.bucket}\nRuta: ${item.path}\n")
        if (Prefs.bool(this, "devinfo", true)) {
            sb.append("\n— Datos técnicos —\nURI: ${item.uri}\nID MediaStore: ${item.id}\nBucket ID: ${item.bucketId}\n")
            if (!item.isVideo) try {
                contentResolver.openInputStream(item.uri)?.use { s ->
                    val e = ExifInterface(s)
                    listOf(
                        ExifInterface.TAG_MAKE, ExifInterface.TAG_MODEL, ExifInterface.TAG_F_NUMBER,
                        ExifInterface.TAG_EXPOSURE_TIME, ExifInterface.TAG_FOCAL_LENGTH,
                        ExifInterface.TAG_DATETIME_ORIGINAL, ExifInterface.TAG_ORIENTATION
                    ).forEach { t -> e.getAttribute(t)?.let { v -> sb.append("$t: $v\n") } }
                }
            } catch (e: Exception) { }
        }
        AlertDialog.Builder(this).setTitle("Detalles").setMessage(sb.toString()).setPositiveButton("Cerrar", null).show()
    }

    private fun openVideo(item: Item) =
        startActivity(Intent(this, VideoActivity::class.java).setData(item.uri))

    inner class Pager : RecyclerView.Adapter<Pager.VH>() {
        inner class VH(root: FrameLayout, val pv: PhotoView, val play: TextView) : RecyclerView.ViewHolder(root)

        override fun getItemCount() = list.size

        override fun onCreateViewHolder(p: ViewGroup, t: Int): VH {
            val c = p.context
            val root = FrameLayout(c).apply { layoutParams = ViewGroup.LayoutParams(MATCH, MATCH) }
            val pv = PhotoView(c)
            root.addView(pv, MATCH, MATCH)
            val play = TextView(c).apply {
                text = "▶"; textSize = 30f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0x99000000.toInt()) }
            }
            root.addView(play, FrameLayout.LayoutParams(c.dp(72), c.dp(72), Gravity.CENTER))
            return VH(root, pv, play)
        }

        override fun onBindViewHolder(h: VH, i: Int) {
            val item = list[i]
            h.play.visibility = if (item.isVideo) View.VISIBLE else View.GONE
            Glide.with(h.pv).load(item.uri).override(2400, 2400).into(h.pv)
            h.pv.setOnClickListener { if (item.isVideo) openVideo(item) else toggleBars() }
            h.play.setOnClickListener { openVideo(item) }
        }
    }
}
