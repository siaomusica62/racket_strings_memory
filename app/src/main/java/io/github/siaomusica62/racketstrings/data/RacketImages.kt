package io.github.siaomusica62.racketstrings.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/** ラケット画像をアプリ内フォルダに縮小して保存・管理する */
object RacketImages {
    private const val DIR = "rackets"
    private const val MAX_SIDE = 640

    private fun dir(context: Context): File = File(context.filesDir, DIR).apply { mkdirs() }

    fun file(context: Context, name: String): File = File(dir(context), name)

    /** 選んだ画像を縮小して保存し、ファイル名を返す。重い処理なので IO スレッドで呼ぶこと */
    fun importFromUri(context: Context, uri: Uri): String {
        val bitmap = decodeScaled(context, uri)
        val name = "${UUID.randomUUID()}.jpg"
        FileOutputStream(file(context, name)).use {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it)
        }
        bitmap.recycle()
        return name
    }

    fun writeBytes(context: Context, bytes: ByteArray): String {
        val name = "${UUID.randomUUID()}.jpg"
        file(context, name).writeBytes(bytes)
        return name
    }

    fun readBytes(context: Context, name: String): ByteArray? =
        file(context, name).takeIf { it.exists() }?.readBytes()

    fun delete(context: Context, name: String) {
        file(context, name).delete()
    }

    /** どのラケットからも参照されていない画像を消す */
    fun deleteUnused(context: Context, used: Set<String>) {
        dir(context).listFiles()?.forEach { f ->
            if (f.name !in used) f.delete()
        }
    }

    private fun decodeScaled(context: Context, uri: Uri): Bitmap =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // ImageDecoder は写真の向き(EXIF)も自動で反映してくれる
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val w = info.size.width
                val h = info.size.height
                val scale = minOf(1f, MAX_SIDE.toFloat() / maxOf(w, h))
                decoder.setTargetSize(
                    (w * scale).toInt().coerceAtLeast(1),
                    (h * scale).toInt().coerceAtLeast(1),
                )
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: error("画像を読み込めませんでした")
        }
}
