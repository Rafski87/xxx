package pl.rafski.dziennylicznik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.rafski.dziennylicznik.ui.HomeScreen
import pl.rafski.dziennylicznik.ui.MainViewModel
import pl.rafski.dziennylicznik.ui.theme.DziennyLicznikTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppContent()
        }
    }
}

@Composable
private fun AppContent() {
    val viewModel: MainViewModel = viewModel(
        factory = MainViewModel.Factory(
            application = androidx.compose.ui.platform.LocalContext.current
                .applicationContext as android.app.Application
        )
    )
    var showScan by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    DziennyLicznikTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            if (showScan) {
                pl.rafski.dziennylicznik.ui.ScanScreen(
                    viewModel = viewModel,
                    onDone = { showScan = false }
                )
            } else {
                HomeScreen(viewModel = viewModel, onOpenScan = { showScan = true })
            }
        }
    }
}
