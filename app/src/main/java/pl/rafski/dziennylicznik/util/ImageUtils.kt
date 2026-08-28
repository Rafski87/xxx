package pl.rafski.dziennylicznik.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

object ImageUtils {

    private const val MAX_DIMENSION = 2000

    /**
     * Tworzy pusty plik na zdjęcie z aparatu w cache aplikacji i zwraca content:// Uri
     * (poprzez FileProvider), który można przekazać do aparatu systemowego.
     */
    fun createCaptureUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to file
    }

    /**
     * Wczytuje bitmapę z pliku, zmniejszając ją najpierw jeśli jest bardzo duża
     * (żeby nie doprowadzić do OutOfMemoryError na zdjęciach z aparatu telefonu).
     */
    fun loadDownsampledBitmap(file: File): Bitmap? {
        if (!file.exists()) return null

        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, boundsOptions)

        var sampleSize = 1
        var width = boundsOptions.outWidth
        var height = boundsOptions.outHeight
        while (width / sampleSize > MAX_DIMENSION || height / sampleSize > MAX_DIMENSION) {
            sampleSize *= 2
        }

        val loadOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeFile(file.absolutePath, loadOptions)
    }
}
