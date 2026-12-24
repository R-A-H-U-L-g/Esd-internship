package com.esd.internship.diary.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object PhotoStore {

    fun newFile(context: Context): File {
        val dir = File(context.filesDir, "visits").apply { if (!exists()) mkdirs() }
        return File(dir, "img_${System.currentTimeMillis()}.jpg")
    }

    fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)

    /** Copy a gallery image (content URI) into private storage. Returns the new file or null. */
    fun importFromUri(context: Context, src: Uri): File? {
        return try {
            val out = newFile(context)
            val input = context.contentResolver.openInputStream(src) ?: return null
            input.use { ins ->
                FileOutputStream(out).use { outs -> ins.copyTo(outs) }
            }
            out
        } catch (e: Exception) {
            null
        }
    }

    /** Decode a file into a bitmap capped at [maxDim] on the longest side. */
    fun decodeScaled(file: File, maxDim: Int): Bitmap? {
        if (!file.exists()) return null
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            var sample = 1
            val longest = maxOf(opts.outWidth, opts.outHeight)
            while (longest / sample > maxDim * 2) sample *= 2
            val decode = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, decode)
        } catch (e: Exception) {
            null
        }
    }
}
