package com.rvx.galeria

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ImageDecoder
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.ceil
import kotlin.math.max

class EditActivity : AppCompatActivity() {
    private lateinit var crop: CropView
    private var pct = 100

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val uri = intent.data ?: run { finish(); return }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK); fitsSystemWindows = true }
        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(actionBtn("←") { finish() })
        head.addView(TextView(this).apply { text = "Editar"; textSize = 20f; setTextColor(Color.WHITE) }, LinearLayout.LayoutParams(0, WRAP, 1f))
        head.addView(actionBtn("Rotar") { crop.rotate() })
        head.addView(actionBtn("Guardar", BLUE) { save() })
        root.addView(head)
        crop = CropView(this)
        root.addView(crop, LinearLayout.LayoutParams(MATCH, 0, 1f))
        val aspects = listOf(0f, 1f, 4f / 3, 3f / 4, 16f / 9, 9f / 16)
        root.addView(TextView(this).apply { text = "Recortar"; setTextColor(GRAY); setPadding(dp(16), dp(6), 0, 0) })
        root.addView(chipGroup(listOf("Libre", "1:1", "4:3", "3:4", "16:9", "9:16"), 0) { crop.setAspect(aspects[it]) })
        val sizes = listOf(100, 75, 50, 25)
        root.addView(TextView(this).apply { text = "Redimensionar"; setTextColor(GRAY); setPadding(dp(16), dp(6), 0, 0) })
        root.addView(chipGroup(sizes.map { "$it%" }, 0) { pct = sizes[it] })
        setContentView(root)

        Thread {
            try {
                val bmp = ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { dec, info, _ ->
                    val m = max(info.size.width, info.size.height)
                    if (m > 4096) dec.setTargetSampleSize(ceil(m / 4096.0).toInt())
                    dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
                runOnUiThread { crop.setBitmap(bmp) }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "No se pudo abrir la imagen", Toast.LENGTH_SHORT).show(); finish() }
            }
        }.start()
    }

    private fun save() {
        askFormat("Guardar copia") { png, q ->
            Thread {
                var out: Bitmap = crop.result()
                if (pct < 100) out = Bitmap.createScaledBitmap(out, max(1, out.width * pct / 100), max(1, out.height * pct / 100), true)
                val u = Saver.save(this, out, "Edicion_" + stamp(), png, q)
                runOnUiThread {
                    Toast.makeText(this, if (u != null) "Guardado en Pictures/Galeria RVX" else "Error al guardar", Toast.LENGTH_LONG).show()
                    if (u != null) finish()
                }
            }.start()
        }
    }
}
