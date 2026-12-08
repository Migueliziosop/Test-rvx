package com.rvx.galeria

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class CropView(c: Context) : View(c) {
    private var bmp: Bitmap? = null
    private var aspect = 0f
    private val img = RectF()
    private val crop = RectF()
    private val dim = Paint().apply { color = 0xAA000000.toInt() }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 3f }
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x88FFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = 1.5f }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private var mode = 0
    private var lx = 0f; private var ly = 0f; private var fx = 0f; private var fy = 0f

    fun setBitmap(b: Bitmap) { bmp = b; layoutImg() }
    fun setAspect(a: Float) { aspect = a; crop.set(img); applyAspect(); invalidate() }
    fun rotate() {
        val b = bmp ?: return
        bmp = Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(90f) }, true)
        layoutImg()
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { layoutImg() }

    private fun layoutImg() {
        val b = bmp ?: return
        if (width == 0) return
        val s = min(width / b.width.toFloat(), height / b.height.toFloat())
        val w = b.width * s; val h = b.height * s
        img.set((width - w) / 2, (height - h) / 2, (width + w) / 2, (height + h) / 2)
        crop.set(img); applyAspect(); invalidate()
    }

    private fun applyAspect() {
        if (aspect <= 0f) return
        var w = img.width(); var h = w / aspect
        if (h > img.height()) { h = img.height(); w = h * aspect }
        crop.set(img.centerX() - w / 2, img.centerY() - h / 2, img.centerX() + w / 2, img.centerY() + h / 2)
    }

    override fun onDraw(cv: Canvas) {
        val b = bmp ?: return
        cv.drawBitmap(b, null, img, null)
        cv.drawRect(img.left, img.top, img.right, crop.top, dim)
        cv.drawRect(img.left, crop.bottom, img.right, img.bottom, dim)
        cv.drawRect(img.left, crop.top, crop.left, crop.bottom, dim)
        cv.drawRect(crop.right, crop.top, img.right, crop.bottom, dim)
        for (i in 1..2) {
            val x = crop.left + crop.width() * i / 3; val y = crop.top + crop.height() * i / 3
            cv.drawLine(x, crop.top, x, crop.bottom, grid); cv.drawLine(crop.left, y, crop.right, y, grid)
        }
        cv.drawRect(crop, line)
        val r = context.dp(9).toFloat()
        cv.drawCircle(crop.left, crop.top, r, dot); cv.drawCircle(crop.right, crop.top, r, dot)
        cv.drawCircle(crop.left, crop.bottom, r, dot); cv.drawCircle(crop.right, crop.bottom, r, dot)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val x = e.x; val y = e.y
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val slop = context.dp(32).toFloat()
                fun near(cx: Float, cy: Float) = abs(x - cx) < slop && abs(y - cy) < slop
                mode = when {
                    near(crop.left, crop.top) -> { fx = crop.right; fy = crop.bottom; 2 }
                    near(crop.right, crop.top) -> { fx = crop.left; fy = crop.bottom; 3 }
                    near(crop.left, crop.bottom) -> { fx = crop.right; fy = crop.top; 4 }
                    near(crop.right, crop.bottom) -> { fx = crop.left; fy = crop.top; 5 }
                    crop.contains(x, y) -> 1
                    else -> 0
                }
                lx = x; ly = y
            }
            MotionEvent.ACTION_MOVE -> {
                if (mode == 1) {
                    val nl = (crop.left + x - lx).coerceIn(img.left, img.right - crop.width())
                    val nt = (crop.top + y - ly).coerceIn(img.top, img.bottom - crop.height())
                    crop.offsetTo(nl, nt)
                } else if (mode >= 2) {
                    val px = x.coerceIn(img.left, img.right); val py = y.coerceIn(img.top, img.bottom)
                    val minSize = context.dp(40).toFloat()
                    if (aspect <= 0f) {
                        if (abs(px - fx) >= minSize && abs(py - fy) >= minSize)
                            crop.set(min(fx, px), min(fy, py), max(fx, px), max(fy, py))
                    } else {
                        val sx = if (px >= fx) 1f else -1f
                        val sy = if (py >= fy) 1f else -1f
                        val maxW = if (sx > 0) img.right - fx else fx - img.left
                        val maxH = if (sy > 0) img.bottom - fy else fy - img.top
                        val w = min(abs(px - fx), min(maxW, maxH * aspect)).coerceAtLeast(minSize)
                        val h = w / aspect
                        val x2 = fx + sx * w; val y2 = fy + sy * h
                        crop.set(min(fx, x2), min(fy, y2), max(fx, x2), max(fy, y2))
                    }
                }
                lx = x; ly = y
                invalidate()
            }
        }
        return true
    }

    fun result(): Bitmap {
        val b = bmp!!
        val s = b.width / img.width()
        val x = ((crop.left - img.left) * s).toInt().coerceIn(0, b.width - 1)
        val y = ((crop.top - img.top) * s).toInt().coerceIn(0, b.height - 1)
        val w = (crop.width() * s).toInt().coerceIn(1, b.width - x)
        val h = (crop.height() * s).toInt().coerceIn(1, b.height - y)
        return Bitmap.createBitmap(b, x, y, w, h)
    }
}
