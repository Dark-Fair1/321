package com.astra.assistant

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

// Читает текст со страницы учебника (офлайн, Tesseract, русский язык).
class AstraCamera(private val context: Context) {

    fun recognizeText(imageUri: Uri, onResult: (String) -> Unit) {
        Thread {
            val text = try {
                val src = context.contentResolver.openInputStream(imageUri)!!.use {
                    BitmapFactory.decodeStream(it)
                }
                val bmp = scaleDown(src, 1600)
                val tess = TessBaseAPI()
                // rus.traineddata лежит в filesDir/tessdata (скачивается при сборке)
                tess.init(context.filesDir.absolutePath, "rus")
                tess.setImage(bmp)
                val result = tess.utF8Text ?: ""
                tess.recycle()
                result.replace(Regex("\\s+"), " ").trim()
            } catch (e: Exception) { "" }
            onResult(text)
        }.start()
    }

    private fun scaleDown(bmp: Bitmap, maxSide: Int): Bitmap {
        val max = maxOf(bmp.width, bmp.height)
        return if (max > maxSide) {
            val k = maxSide.toFloat() / max
            Bitmap.createScaledBitmap(
                bmp, (bmp.width * k).toInt(), (bmp.height * k).toInt(), true)
        } else bmp
    }
}
