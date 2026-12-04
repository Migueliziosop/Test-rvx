package com.rvx.galeria

import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class VideoActivity : AppCompatActivity() {
    private lateinit var vv: VideoView
    private lateinit var seek: SeekBar
    private lateinit var time: TextView
    private lateinit var play: TextView
    private lateinit var uri: Uri
    private val h = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            seek.progress = vv.currentPosition
            time.text = fmtTime(vv.currentPosition) + " / " + fmtTime(vv.duration.coerceAtLeast(0))
            play.text = if (vv.isPlaying) "❚❚" else "▶"
            h.postDelayed(this, 200)
        }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        uri = intent.data ?: run { finish(); return }
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK); fitsSystemWindows = true }
        vv = VideoView(this)
        root.addView(vv, FrameLayout.LayoutParams(MATCH, MATCH, Gravity.CENTER))
        root.addView(LinearLayout(this).apply { background = fade(true); addView(actionBtn("←") { finish() }) },
            FrameLayout.LayoutParams(MATCH, WRAP, Gravity.TOP))

        seek = SeekBar(this)
        time = TextView(this).apply { setTextColor(Color.WHITE); textSize = 12f; setPadding(dp(8), 0, dp(8), 0) }
        play = actionBtn("▶") { if (vv.isPlaying) vv.pause() else vv.start() }
        val seekRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12), 0, dp(12), 0) }
        seekRow.addView(seek, LinearLayout.LayoutParams(0, WRAP, 1f)); seekRow.addView(time)
        val btns = LinearLayout(this).apply { gravity = Gravity.CENTER }
        btns.addView(actionBtn("−1 s") { vv.seekTo((vv.currentPosition - 1000).coerceAtLeast(0)) })
        btns.addView(play)
        btns.addView(actionBtn("+1 s") { vv.seekTo(vv.currentPosition + 1000) })
        btns.addView(actionBtn("Capturar fotograma", BLUE) {
            vv.pause()
            val pos = vv.currentPosition
            askFormat("Capturar fotograma") { png, q -> capture(png, q, pos) }
        })
        val bottom = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = fade(false) }
        bottom.addView(seekRow); bottom.addView(btns)
        root.addView(bottom, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
        setContentView(root)

        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { if (user) vv.seekTo(p) }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        vv.setOnPreparedListener { seek.max = it.duration; vv.start(); h.post(tick) }
        vv.setVideoURI(uri)
    }

    private fun capture(png: Boolean, q: Int, posMs: Int) {
        Thread {
            val r = MediaMetadataRetriever()
            var msg: String
            try {
                r.setDataSource(this, uri)
                val bmp = r.getFrameAtTime(posMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
                msg = if (bmp == null) "No se pudo obtener el fotograma"
                else if (Saver.save(this, bmp, "Captura_" + stamp(), png, q) != null)
                    "Fotograma guardado en Pictures/Galeria RVX" else "Error al guardar"
            } catch (e: Exception) { msg = "Error: ${e.message}" } finally { r.release() }
            runOnUiThread { Toast.makeText(this, msg, Toast.LENGTH_LONG).show() }
        }.start()
    }

    override fun onPause() { super.onPause(); vv.pause() }
    override fun onDestroy() { h.removeCallbacks(tick); super.onDestroy() }
}
