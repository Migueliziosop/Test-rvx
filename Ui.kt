package com.rvx.galeria

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatImageView
import androidx.appcompat.widget.SwitchCompat
import java.text.SimpleDateFormat
import java.util.*

const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
const val BLUE = 0xFF3E91FF.toInt()
const val GRAY = 0xFF9E9E9E.toInt()

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
fun stamp(): String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
fun Context.rounded(color: Int, r: Int) = GradientDrawable().apply { setColor(color); cornerRadius = r.toFloat() }
fun fmtTime(ms: Int) = String.format(Locale.US, "%d:%02d", ms / 60000, (ms / 1000) % 60)

class SquareImageView(c: Context) : AppCompatImageView(c) {
    override fun onMeasure(w: Int, h: Int) { super.onMeasure(w, w) }
}

fun Context.actionBtn(text: String, color: Int = Color.WHITE, onClick: () -> Unit): TextView =
    TextView(this).apply {
        this.text = text; setTextColor(color); textSize = 15f; gravity = Gravity.CENTER
        setPadding(dp(14), dp(14), dp(14), dp(14)); setOnClickListener { onClick() }
    }

fun fade(top: Boolean) = GradientDrawable(
    if (top) GradientDrawable.Orientation.TOP_BOTTOM else GradientDrawable.Orientation.BOTTOM_TOP,
    intArrayOf(0xCC000000.toInt(), 0)
)

fun Context.chipGroup(labels: List<String>, initial: Int, onSelect: (Int) -> Unit): HorizontalScrollView {
    val ctx = this
    val sv = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
    val row = LinearLayout(ctx).apply { setPadding(dp(12), dp(6), dp(12), dp(6)) }
    val views = ArrayList<TextView>()
    fun paint(sel: Int) {
        views.forEachIndexed { i, v -> v.background = ctx.rounded(if (i == sel) BLUE else 0xFF2A2A2A.toInt(), ctx.dp(18)) }
    }
    labels.forEachIndexed { i, l ->
        val v = TextView(ctx).apply {
            text = l; setTextColor(Color.WHITE); textSize = 14f
            setPadding(ctx.dp(16), ctx.dp(8), ctx.dp(16), ctx.dp(8))
            setOnClickListener { paint(i); onSelect(i) }
        }
        views.add(v)
        row.addView(v, LinearLayout.LayoutParams(WRAP, WRAP).apply { setMargins(ctx.dp(4), 0, ctx.dp(4), 0) })
    }
    paint(initial)
    sv.addView(row)
    return sv
}

/** Diálogo de formato (JPG/PNG) y calidad. */
fun Context.askFormat(title: String, onOk: (png: Boolean, quality: Int) -> Unit) {
    val ctx = this
    val box = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(ctx.dp(24), ctx.dp(12), ctx.dp(24), 0) }
    val group = RadioGroup(ctx)
    val jpg = RadioButton(ctx).apply { text = "JPG"; id = View.generateViewId() }
    val png = RadioButton(ctx).apply { text = "PNG (sin pérdida)"; id = View.generateViewId() }
    group.addView(jpg); group.addView(png)
    val label = TextView(ctx).apply { setTextColor(Color.WHITE) }
    val seek = SeekBar(ctx).apply { max = 50; progress = Prefs.int(ctx, "q", 95) - 50 }
    fun upd() {
        label.text = "Calidad: ${seek.progress + 50}%"
        seek.isEnabled = jpg.isChecked
        label.alpha = if (jpg.isChecked) 1f else 0.4f
    }
    if (Prefs.str(ctx, "fmt", "jpg") == "png") png.isChecked = true else jpg.isChecked = true
    group.setOnCheckedChangeListener { _, _ -> upd() }
    seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) = upd()
        override fun onStartTrackingTouch(s: SeekBar?) {}
        override fun onStopTrackingTouch(s: SeekBar?) {}
    })
    upd()
    box.addView(group); box.addView(label); box.addView(seek)
    AlertDialog.Builder(ctx).setTitle(title).setView(box)
        .setNegativeButton("Cancelar", null)
        .setPositiveButton("Guardar") { _, _ ->
            val p = png.isChecked; val q = seek.progress + 50
            Prefs.setStr(ctx, "fmt", if (p) "png" else "jpg"); Prefs.setInt(ctx, "q", q)
            onOk(p, q)
        }.show()
}

fun Context.section(t: String) = TextView(this).apply {
    text = t; setTextColor(BLUE); textSize = 13f; setPadding(dp(20), dp(24), dp(20), dp(8))
}

private fun Context.twoLine(title: String, sub: String): Pair<LinearLayout, TextView> {
    val tx = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    tx.addView(TextView(this).apply { text = title; setTextColor(Color.WHITE); textSize = 16f })
    val s = TextView(this).apply { text = sub; setTextColor(GRAY); textSize = 13f }
    tx.addView(s)
    return Pair(tx, s)
}

fun Context.switchRow(title: String, sub: String, key: String, def: Boolean): View {
    val ctx = this
    val row = LinearLayout(ctx).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(ctx.dp(20), ctx.dp(12), ctx.dp(20), ctx.dp(12)) }
    row.addView(ctx.twoLine(title, sub).first, LinearLayout.LayoutParams(0, WRAP, 1f))
    val sw = SwitchCompat(ctx).apply {
        isChecked = Prefs.bool(ctx, key, def)
        setOnCheckedChangeListener { _, v -> Prefs.setBool(ctx, key, v) }
    }
    row.addView(sw)
    row.setOnClickListener { sw.toggle() }
    return row
}

fun Context.choiceRow(title: String, key: String, options: List<String>, def: String): View {
    val ctx = this
    val row = LinearLayout(ctx).apply { setPadding(ctx.dp(20), ctx.dp(12), ctx.dp(20), ctx.dp(12)) }
    val (tx, sub) = ctx.twoLine(title, Prefs.str(ctx, key, def))
    row.addView(tx)
    row.setOnClickListener {
        val cur = options.indexOf(Prefs.str(ctx, key, def))
        AlertDialog.Builder(ctx).setTitle(title)
            .setSingleChoiceItems(options.toTypedArray(), cur) { d, w ->
                Prefs.setStr(ctx, key, options[w]); sub.text = options[w]; d.dismiss()
            }.show()
    }
    return row
}

fun Context.actionRow(title: String, sub: String, onClick: () -> Unit): View {
    val ctx = this
    val row = LinearLayout(ctx).apply { setPadding(ctx.dp(20), ctx.dp(12), ctx.dp(20), ctx.dp(12)) }
    row.addView(ctx.twoLine(title, sub).first)
    row.setOnClickListener { onClick() }
    return row
}
