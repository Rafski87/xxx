package pl.rafski.dziennylicznik.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import pl.rafski.dziennylicznik.data.Transaction
import pl.rafski.dziennylicznik.util.CsvExporter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: MainViewModel, onOpenScan: () -> Unit) {
    val transactions by viewModel.transactions.collectAsState()
    val total by viewModel.total.collectAsState()
    val runningBalanceById by viewModel.runningBalanceById.collectAsState()
    val context = LocalContext.current

    var amountText by rememberSaveable { mutableStateOf("") }
    var noteText by rememberSaveable { mutableStateOf("") }
    var showResetConfirm by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<Transaction?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Dzienny Licznik") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Suma
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Aktualna suma", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        formatAmount(total),
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            Spacer(Modifier.size(16.dp))

            // Formularz dodawania operacji
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                label = { Text("Kwota") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.size(8.dp))
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Notatka (opcjonalnie)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.size(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        parseAmount(amountText)?.let { amount ->
                            viewModel.addAmount(amount, noteText, isAddition = true)
                            amountText = ""
                            noteText = ""
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Dodaj (+)") }

                Button(
                    onClick = {
                        parseAmount(amountText)?.let { amount ->
                            viewModel.addAmount(amount, noteText, isAddition = false)
                            amountText = ""
                            noteText = ""
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Odejmij (−)") }
            }

            Spacer(Modifier.size(8.dp))
            OutlinedButton(
                onClick = onOpenScan,
                modifier = Modifier.fillMaxWidth()
            ) { Text("📷 Skanuj kwoty ze zdjęcia") }

            Spacer(Modifier.size(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        val uri = CsvExporter.export(context, transactions)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Eksportuj CSV"))
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Eksport CSV") }

                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier.weight(1f)
                ) { Text("Reset danych") }
            }

            Spacer(Modifier.size(16.dp))

            // Filtr "od dnia do dnia" (format: dd.MM.yyyy)
            var fromText by rememberSaveable { mutableStateOf("") }
            var toText by rememberSaveable { mutableStateOf("") }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = fromText,
                    onValueChange = { fromText = it },
                    label = { Text("Od (dd.MM.rrrr)") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = toText,
                    onValueChange = { toText = it },
                    label = { Text("Do (dd.MM.rrrr)") },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(onClick = {
                    val start = parseDateStartOfDay(fromText)
                    val end = parseDateEndOfDay(toText)
                    if (start != null && end != null) {
                        viewModel.setDateRange(start, end)
                    }
                }) { Text("Filtruj") }
                TextButton(onClick = {
                    fromText = ""
                    toText = ""
                    viewModel.clearDateRange()
                }) { Text("Wyczyść filtr") }
            }

            Spacer(Modifier.size(16.dp))
            Text("Historia operacji", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.size(8.dp))

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(transactions, key = { it.id }) { transaction ->
                    TransactionRow(
                        transaction = transaction,
                        runningBalance = runningBalanceById[transaction.id],
                        onEdit = { editingTransaction = transaction },
                        onDelete = { viewModel.deleteTransaction(transaction) }
                    )
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset danych") },
            text = { Text("Czy na pewno chcesz usunąć wszystkie zapisane operacje? Tej czynności nie można cofnąć.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetAll()
                    showResetConfirm = false
                }) { Text("Usuń wszystko") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Anuluj") }
            }
        )
    }

    editingTransaction?.let { transaction ->
        EditTransactionDialog(
            transaction = transaction,
            onDismiss = { editingTransaction = null },
            onConfirm = { updated ->
                viewModel.updateTransaction(updated)
                editingTransaction = null
            }
        )
    }
}

@Composable
private fun TransactionRow(
    transaction: Transaction,
    runningBalance: Double?,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("pl", "PL")) }
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(formatAmount(transaction.amount), style = MaterialTheme.typography.bodyLarge)
                Text(
                    dateFormat.format(Date(transaction.timestampMillis)),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (transaction.note.isNotBlank()) {
                    Text(transaction.note, style = MaterialTheme.typography.bodyMedium)
                }
            }
            // Saldo narastające po tej operacji — jak w zeszycie (kolumna po prawej)
            if (runningBalance != null) {
                Text(
                    formatAmount(runningBalance),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "Edytuj")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Usuń")
            }
        }
    }
}

@Composable
private fun EditTransactionDialog(
    transaction: Transaction,
    onDismiss: () -> Unit,
    onConfirm: (Transaction) -> Unit
) {
    var amountText by remember { mutableStateOf(kotlin.math.abs(transaction.amount).toString()) }
    var noteText by remember { mutableStateOf(transaction.note) }
    var isAddition by remember { mutableStateOf(transaction.amount >= 0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edytuj operację") },
        text = {
            Column {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                    label = { Text("Kwota") }
                )
                Spacer(Modifier.size(8.dp))
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Notatka") }
                )
                Spacer(Modifier.size(8.dp))
                Row {
                    TextButton(onClick = { isAddition = true }) {
                        Text(if (isAddition) "● Dodanie" else "○ Dodanie")
                    }
                    TextButton(onClick = { isAddition = false }) {
                        Text(if (!isAddition) "● Odjęcie" else "○ Odjęcie")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                parseAmount(amountText)?.let { amount ->
                    val signed = if (isAddition) amount else -amount
                    onConfirm(transaction.copy(amount = signed, note = noteText))
                }
            }) { Text("Zapisz") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Anuluj") }
        }
    )
}

private fun parseAmount(text: String): Double? =
    text.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }

private fun formatAmount(amount: Double): String =
    String.format(Locale("pl", "PL"), "%.2f zł", amount)

private fun parseDateStartOfDay(text: String): Long? = runCatching {
    val fmt = SimpleDateFormat("dd.MM.yyyy", Locale("pl", "PL")).apply { isLenient = false }
    val cal = java.util.Calendar.getInstance()
    cal.time = fmt.parse(text) ?: return null
    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
    cal.set(java.util.Calendar.MINUTE, 0)
    cal.set(java.util.Calendar.SECOND, 0)
    cal.set(java.util.Calendar.MILLISECOND, 0)
    cal.timeInMillis
}.getOrNull()

private fun parseDateEndOfDay(text: String): Long? = runCatching {
    val fmt = SimpleDateFormat("dd.MM.yyyy", Locale("pl", "PL")).apply { isLenient = false }
    val cal = java.util.Calendar.getInstance()
    cal.time = fmt.parse(text) ?: return null
    cal.set(java.util.Calendar.HOUR_OF_DAY, 23)
    cal.set(java.util.Calendar.MINUTE, 59)
    cal.set(java.util.Calendar.SECOND, 59)
    cal.set(java.util.Calendar.MILLISECOND, 999)
    cal.timeInMillis
}.getOrNull()
