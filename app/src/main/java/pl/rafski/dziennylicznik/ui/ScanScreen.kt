package pl.rafski.dziennylicznik.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import pl.rafski.dziennylicznik.util.ImageUtils
import pl.rafski.dziennylicznik.util.OcrHelper
import java.io.File
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private enum class ScanStep { CAPTURE, CROP, PROCESSING, CONFIRM }

private data class ScanEntry(
    val id: Int,
    var amountText: String,
    var isNegative: Boolean,
    var included: Boolean
)

@Composable
fun ScanScreen(viewModel: MainViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableStateOf(ScanStep.CAPTURE) }
    var capturedFile by remember { mutableStateOf<File?>(null) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scanEntries = remember { mutableStateListOf<ScanEntry>() }
    var nextEntryId by remember { mutableStateOf(0) }

    val cameraUriState = remember { mutableStateOf<android.net.Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            val file = capturedFile
            if (file != null) {
                val bitmap = ImageUtils.loadDownsampledBitmap(file)
                if (bitmap != null) {
                    capturedBitmap = bitmap
                    step = ScanStep.CROP
                } else {
                    errorMessage = "Nie udało się wczytać zdjęcia. Spróbuj ponownie."
                }
            }
        }
    }

    fun launchCamera() {
        val (uri, file) = ImageUtils.createCaptureUri(context)
        cameraUriState.value = uri
        capturedFile = file
        errorMessage = null
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            errorMessage = "Aplikacja potrzebuje dostępu do aparatu, żeby zrobić zdjęcie."
        }
    }

    fun requestCameraAndLaunch() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Skanuj kwoty ze zdjęcia", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onDone) { Text("Zamknij") }
        }
        Spacer(Modifier.size(16.dp))

        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.size(8.dp))
        }

        when (step) {
            ScanStep.CAPTURE -> {
                Text(
                    "Zrób zdjęcie strony z zeszytu. W następnym kroku zaznaczysz " +
                        "palcem tylko kolumnę z kwotami.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.size(16.dp))
                Button(onClick = { requestCameraAndLaunch() }) {
                    Text("Zrób zdjęcie")
                }
            }

            ScanStep.CROP -> {
                val bitmap = capturedBitmap
                if (bitmap != null) {
                    Text(
                        "Przeciągnij palcem, żeby zaznaczyć obszar z kwotami do zliczenia.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.size(8.dp))
                    CropSelector(
                        bitmap = bitmap,
                        onConfirmed = { cropped ->
                            step = ScanStep.PROCESSING
                            scope.launch {
                                try {
                                    val detected = OcrHelper.recognizeAmounts(cropped)
                                    scanEntries.clear()
                                    detected.forEach { d ->
                                        scanEntries.add(
                                            ScanEntry(
                                                id = nextEntryId++,
                                                amountText = String.format(
                                                    Locale("pl", "PL"), "%.2f", d.amount
                                                ),
                                                isNegative = d.isNegative,
                                                included = true
                                            )
                                        )
                                    }
                                    step = ScanStep.CONFIRM
                                } catch (e: Exception) {
                                    errorMessage = "Nie udało się odczytać tekstu: ${e.message}"
                                    step = ScanStep.CROP
                                }
                            }
                        }
                    )
                    Spacer(Modifier.size(8.dp))
                    TextButton(onClick = { step = ScanStep.CAPTURE }) {
                        Text("Zrób zdjęcie jeszcze raz")
                    }
                }
            }

            ScanStep.PROCESSING -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.size(16.dp))
                    Text("Odczytuję kwoty...")
                }
            }

            ScanStep.CONFIRM -> {
                val total = scanEntries
                    .filter { it.included }
                    .sumOf { entry ->
                        val value = entry.amountText.replace(',', '.').toDoubleOrNull() ?: 0.0
                        if (entry.isNegative) -value else value
                    }

                Text(
                    "Sprawdź odczytane kwoty, popraw jeśli trzeba, odznacz błędne wpisy.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.size(8.dp))

                if (scanEntries.isEmpty()) {
                    Text("Nie wykryto żadnych kwot w zaznaczonym obszarze. Spróbuj ponownie.")
                }

                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(scanEntries, key = { it.id }) { entry ->
                        ScanEntryRow(
                            entry = entry,
                            onToggleIncluded = { entry.included = !entry.included },
                            onToggleSign = { entry.isNegative = !entry.isNegative },
                            onAmountChange = { entry.amountText = it },
                            onDelete = { scanEntries.remove(entry) }
                        )
                    }
                }

                Spacer(Modifier.size(8.dp))
                OutlinedButton(onClick = {
                    scanEntries.add(
                        ScanEntry(id = nextEntryId++, amountText = "", isNegative = false, included = true)
                    )
                }) { Text("Dodaj pozycję ręcznie") }

                Spacer(Modifier.size(16.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Suma zaznaczonych pozycji", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            String.format(Locale("pl", "PL"), "%.2f zł", total),
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                }
                Spacer(Modifier.size(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { step = ScanStep.CAPTURE },
                        modifier = Modifier.weight(1f)
                    ) { Text("Skanuj od nowa") }

                    Button(
                        onClick = {
                            scanEntries.filter { it.included }.forEach { entry ->
                                val value = entry.amountText.replace(',', '.').toDoubleOrNull()
                                if (value != null && value > 0.0) {
                                    viewModel.addAmount(
                                        amount = value,
                                        note = "Skan zdjęcia",
                                        isAddition = !entry.isNegative
                                    )
                                }
                            }
                            onDone()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Zapisz wszystko") }
                }
            }
        }
    }
}

@Composable
private fun ScanEntryRow(
    entry: ScanEntry,
    onToggleIncluded: () -> Unit,
    onToggleSign: () -> Unit,
    onAmountChange: (String) -> Unit,
    onDelete: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Checkbox(checked = entry.included, onCheckedChange = { onToggleIncluded() })
        OutlinedTextField(
            value = entry.amountText,
            onValueChange = { onAmountChange(it.filter { c -> c.isDigit() || c == '.' || c == ',' }) },
            modifier = Modifier.weight(1f),
            singleLine = true
        )
        Spacer(Modifier.size(8.dp))
        TextButton(onClick = onToggleSign) {
            Text(if (entry.isNegative) "−" else "+")
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = "Usuń")
        }
    }
}

/**
 * Pozwala zaznaczyć palcem prostokątny obszar na zdjęciu (np. kolumnę z kwotami
 * w zeszycie) i zwraca przycięty fragment bitmapy po zatwierdzeniu.
 */
@Composable
private fun CropSelector(bitmap: Bitmap, onConfirmed: (Bitmap) -> Unit) {
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var dragStart by remember { mutableStateOf(Offset.Zero) }
    var dragCurrent by remember { mutableStateOf(Offset.Zero) }
    var hasSelection by remember { mutableStateOf(false) }

    val aspect = bitmap.width.toFloat() / bitmap.height.toFloat()

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspect)
                .onSizeChanged { containerSize = it }
                .then(
                    Modifier
                        .padding(0.dp)
                )
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Zrobione zdjęcie",
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        Modifier.pointerInputDrag(
                            onStart = { offset ->
                                dragStart = offset
                                dragCurrent = offset
                                hasSelection = true
                            },
                            onDrag = { offset -> dragCurrent = offset }
                        )
                    ),
                contentScale = ContentScale.FillBounds
            )
            if (hasSelection) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val left = min(dragStart.x, dragCurrent.x)
                    val top = min(dragStart.y, dragCurrent.y)
                    val right = max(dragStart.x, dragCurrent.x)
                    val bottom = max(dragStart.y, dragCurrent.y)
                    drawRect(
                        color = Color(0xFF1B5E20),
                        topLeft = Offset(left, top),
                        size = Size(right - left, bottom - top),
                        style = Stroke(width = 6f)
                    )
                }
            }
        }

        Spacer(Modifier.size(8.dp))

        Button(
            onClick = {
                if (hasSelection && containerSize.width > 0 && containerSize.height > 0) {
                    val scaleX = bitmap.width.toFloat() / containerSize.width
                    val scaleY = bitmap.height.toFloat() / containerSize.height

                    val left = (min(dragStart.x, dragCurrent.x) * scaleX).toInt()
                        .coerceIn(0, bitmap.width - 2)
                    val top = (min(dragStart.y, dragCurrent.y) * scaleY).toInt()
                        .coerceIn(0, bitmap.height - 2)
                    val right = (max(dragStart.x, dragCurrent.x) * scaleX).toInt()
                        .coerceIn(left + 1, bitmap.width)
                    val bottom = (max(dragStart.y, dragCurrent.y) * scaleY).toInt()
                        .coerceIn(top + 1, bitmap.height)

                    val cropped = Bitmap.createBitmap(bitmap, left, top, right - left, bottom - top)
                    onConfirmed(cropped)
                }
            },
            enabled = hasSelection
        ) {
            Text("Zatwierdź zaznaczenie i odczytaj")
        }
    }
}

private fun Modifier.pointerInputDrag(
    onStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit
): Modifier = this.then(
    Modifier.pointerInput(Unit) {
        detectDragGestures(
            onDragStart = { offset -> onStart(offset) },
            onDrag = { change, _ -> onDrag(change.position) }
        )
    }
)
