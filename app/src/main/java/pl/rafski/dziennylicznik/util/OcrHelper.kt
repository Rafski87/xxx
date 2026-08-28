package pl.rafski.dziennylicznik.util

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs

data class DetectedAmount(
    val rawText: String,
    val amount: Double,
    val isNegative: Boolean
)

object OcrHelper {

    // Dopasowuje kwoty typu: "123,45" "123.45" "1234" "-53,90" - tak jak zapisywane są
    // w zeszycie. Reszta (numery dokumentów, daty) odpada, bo użytkownik przycina zdjęcie
    // tylko do kolumny z kwotami.
    private val amountRegex = Regex("""-?\d{1,6}([.,]\d{1,2})?""")

    /**
     * Rozpoznaje tekst na przyciętym fragmencie zdjęcia i wyciąga z niego kwoty,
     * linia po linii (w zeszycie zwykle jedna kwota = jedna linijka).
     */
    suspend fun recognizeAmounts(bitmap: Bitmap): List<DetectedAmount> =
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(bitmap, 0)

            recognizer.process(image)
                .addOnSuccessListener { result ->
                    val amounts = mutableListOf<DetectedAmount>()
                    for (block in result.textBlocks) {
                        for (line in block.lines) {
                            amountRegex.findAll(line.text).forEach { match ->
                                val raw = match.value
                                val value = raw.replace(',', '.').toDoubleOrNull()
                                if (value != null && value != 0.0) {
                                    amounts.add(
                                        DetectedAmount(
                                            rawText = raw,
                                            amount = abs(value),
                                            isNegative = value < 0
                                        )
                                    )
                                }
                            }
                        }
                    }
                    cont.resume(amounts)
                }
                .addOnFailureListener { e -> cont.resumeWithException(e) }
        }
}
