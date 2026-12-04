package com.rvx.galeria

import android.graphics.Color
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide

class SettingsActivity : AppCompatActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val head = LinearLayout(this)
        head.addView(actionBtn("←") { finish() })
        head.addView(TextView(this).apply { text = "Ajustes"; textSize = 22f; setTextColor(Color.WHITE); setPadding(0, dp(12), 0, 0) })
        col.addView(head)

        col.addView(section("Captura de fotograma"))
        col.addView(choiceRow("Formato por defecto", "fmt", listOf("jpg", "png"), "jpg"))
        col.addView(actionRow("Calidad JPG", "Se elige al guardar y se recuerda la última usada") { })
        col.addView(section("Cuadrícula"))
        col.addView(choiceRow("Columnas en fotos", "cols", listOf("3", "4", "5"), "4"))

        col.addView(section("Opciones de desarrollador"))
        col.addView(switchRow("Información técnica", "Muestra URI, ID, bucket y EXIF en Detalles", "devinfo", true))
        col.addView(switchRow("Mostrar álbumes ocultos", "Ignora la ocultación (solo visualización)", "showHidden", false))
        col.addView(switchRow("Datos sobre miniaturas", "Nombre y resolución en cada miniatura", "overlay", false))
        col.addView(actionRow("Borrar caché de miniaturas", "Libera la caché de Glide") {
            Glide.get(this).clearMemory()
            Thread { Glide.get(this).clearDiskCache() }.start()
            Toast.makeText(this, "Caché borrada", Toast.LENGTH_SHORT).show()
        })
        col.addView(section("Acerca de"))
        col.addView(actionRow("Galería RVX", "Versión 1.0") { })

        setContentView(ScrollView(this).apply { setBackgroundColor(Color.BLACK); fitsSystemWindows = true; addView(col) })
    }
}
