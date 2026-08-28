package pl.rafski.dziennylicznik.util

import android.content.Context
import androidx.core.content.FileProvider
import pl.rafski.dziennylicznik.data.Transaction
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale("pl", "PL"))

    /**
     * Zapisuje listę operacji do pliku CSV w katalogu app-specific external files,
     * i zwraca content:// Uri gotowe do udostępnienia (np. Intent.ACTION_SEND).
     */
    fun export(context: Context, transactions: List<Transaction>): android.net.Uri {
        val exportDir = File(context.getExternalFilesDir(null), "exports").apply { mkdirs() }
        val fileName = "dziennylicznik_${System.currentTimeMillis()}.csv"
        val file = File(exportDir, fileName)

        FileWriter(file).use { writer ->
            writer.append("Data,Kwota,Notatka\n")
            transactions.sortedBy { it.timestampMillis }.forEach { t ->
                val date = dateFormat.format(Date(t.timestampMillis))
                val amount = String.format(Locale("pl", "PL"), "%.2f", t.amount)
                val note = t.note.replace("\"", "'").replace(",", ";")
                writer.append("$date,$amount,\"$note\"\n")
            }
        }

        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
