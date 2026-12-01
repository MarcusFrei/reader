package com.example.bookreader

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.bookreader.di.AppContainer
import com.example.bookreader.navigation.AppNavHost
import com.example.bookreader.navigation.incomingFiles
import com.example.bookreader.ui.common.toUserMessage
import com.example.bookreader.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val container: AppContainer get() = (application as BookReaderApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                Surface(Modifier.fillMaxSize()) { AppNavHost(container) }
            }
        }
        if (savedInstanceState == null) importIncoming(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        importIncoming(intent)
    }

    /** Импорт файлов из «Поделиться» идёт в области приложения: он не должен прерываться при повороте или уходе с экрана. */
    private fun importIncoming(intent: Intent?) {
        val uris = intent?.incomingFiles().orEmpty()
        if (uris.isEmpty()) return
        val appContext = applicationContext
        container.appScope.launch {
            val report = container.importer.importAll(uris)
            if (!report.isEmpty) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(appContext, report.toUserMessage(), Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
