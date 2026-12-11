package com.rvx.galeria

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream

data class Item(
    val id: Long, val uri: Uri, val name: String, val isVideo: Boolean,
    val bucketId: String, val bucket: String, val date: Long, val size: Long,
    val w: Int, val h: Int, val mime: String?, val path: String?
)

data class Album(val id: String, val name: String, val items: List<Item>)

object Session {
    var list: List<Item> = emptyList()
    var albumTitle: String = ""
    var albumItems: List<Item> = emptyList()
}

object Media {
    fun load(c: Context): List<Item> {
        val out = ArrayList<Item>()
        val proj = arrayOf(
            MediaStore.Files.FileColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.MEDIA_TYPE, "bucket_id", "bucket_display_name",
            MediaStore.MediaColumns.DATE_ADDED, MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.WIDTH, MediaStore.MediaColumns.HEIGHT,
            MediaStore.MediaColumns.MIME_TYPE, MediaStore.MediaColumns.DATA
        )
        val sel = "${MediaStore.Files.FileColumns.MEDIA_TYPE}=? OR ${MediaStore.Files.FileColumns.MEDIA_TYPE}=?"
        val args = arrayOf(
            MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
            MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString()
        )
        try {
            c.contentResolver.query(
                MediaStore.Files.getContentUri("external"), proj, sel, args, "date_added DESC"
            )?.use { q ->
                while (q.moveToNext()) {
                    val id = q.getLong(0)
                    val video = q.getInt(2) == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
                    val base = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    out.add(
                        Item(
                            id, ContentUris.withAppendedId(base, id), q.getString(1) ?: "", video,
                            q.getString(3) ?: "", q.getString(4) ?: "Sin nombre",
                            q.getLong(5), q.getLong(6), q.getInt(7), q.getInt(8),
                            q.getString(9), q.getString(10)
                        )
                    )
                }
            }
        } catch (e: Exception) { }
        return out
    }
}

object Saver {
    fun save(c: Context, bmp: Bitmap, name: String, png: Boolean, quality: Int): Uri? {
        val fmt = if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val mime = if (png) "image/png" else "image/jpeg"
        val fn = name + if (png) ".png" else ".jpg"
        val dirName = "Galeria RVX"
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                val v = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fn)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/$dirName")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = c.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v)
                    ?: return null
                c.contentResolver.openOutputStream(uri)?.use { bmp.compress(fmt, quality, it) }
                v.clear(); v.put(MediaStore.MediaColumns.IS_PENDING, 0)
                c.contentResolver.update(uri, v, null, null)
                uri
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), dirName)
                dir.mkdirs()
                val f = File(dir, fn)
                FileOutputStream(f).use { bmp.compress(fmt, quality, it) }
                MediaScannerConnection.scanFile(c, arrayOf(f.path), arrayOf(mime), null)
                Uri.fromFile(f)
            }
        } catch (e: Exception) { null }
    }
}
