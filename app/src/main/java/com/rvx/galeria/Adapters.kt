package com.rvx.galeria

import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

data class Cell(val uri: Uri, val title: String?, val badge: String?, val sub: String?)

class CellAdapter(
    private val cells: List<Cell>, private val round: Boolean, private val onClick: (Int) -> Unit
) : RecyclerView.Adapter<CellAdapter.VH>() {

    class VH(root: FrameLayout, val img: SquareImageView, val label: TextView, val badge: TextView) :
        RecyclerView.ViewHolder(root)

    override fun getItemCount() = cells.size

    override fun onCreateViewHolder(p: ViewGroup, t: Int): VH {
        val c = p.context
        val m = c.dp(if (round) 6 else 1)
        val root = FrameLayout(c).apply {
            layoutParams = RecyclerView.LayoutParams(MATCH, WRAP).apply { setMargins(m, m, m, m) }
            if (round) {
                outlineProvider = object : ViewOutlineProvider() {
                    override fun getOutline(v: View, o: Outline) { o.setRoundRect(0, 0, v.width, v.height, c.dp(16).toFloat()) }
                }
                clipToOutline = true
            }
        }
        val img = SquareImageView(c).apply { scaleType = ImageView.ScaleType.CENTER_CROP; setBackgroundColor(0xFF1A1A1A.toInt()) }
        root.addView(img, FrameLayout.LayoutParams(MATCH, WRAP))
        val label = TextView(c).apply {
            setTextColor(Color.WHITE); textSize = 12f; setPadding(c.dp(8), c.dp(16), c.dp(8), c.dp(6))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0, 0xB3000000.toInt()))
        }
        root.addView(label, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
        val badge = TextView(c).apply { setTextColor(Color.WHITE); textSize = 13f; setPadding(c.dp(6), c.dp(4), c.dp(6), 0) }
        root.addView(badge, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.END))
        return VH(root, img, label, badge)
    }

    override fun onBindViewHolder(h: VH, i: Int) {
        val c = cells[i]
        Glide.with(h.img).load(c.uri).centerCrop().into(h.img)
        val txt = listOfNotNull(c.title, c.sub).joinToString("\n")
        h.label.text = txt
        h.label.visibility = if (txt.isEmpty()) View.GONE else View.VISIBLE
        h.badge.text = c.badge ?: ""
        h.itemView.setOnClickListener { onClick(h.bindingAdapterPosition) }
    }
}
