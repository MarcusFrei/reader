package com.example.bookreader

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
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

    /** Файлы file://, ждущие разрешения на чтение (старые читалки и файловые менеджеры). */
    private var pendingFileUris: List<Uri>? = null

    private val storagePermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val uris = pendingFileUris
            pendingFileUris = null
            when {
                uris == null -> Unit
                granted -> importFiles(uris)
                else -> Toast.makeText(this, "Нет доступа к файлам — книгу не удалось открыть", Toast.LENGTH_LONG).show()
            }
        }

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

    /** Физические кнопки сначала предлагаются читалке (листание); если она не обработала — система. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        container.hardwareKeys.dispatch(event) || super.dispatchKeyEvent(event)

    private fun importIncoming(intent: Intent?) {
        val uris = intent?.incomingFiles().orEmpty()
        if (uris.isEmpty()) return
        if (uris.any { it.scheme == "file" } && !hasStorageAccess()) {
            pendingFileUris = uris
            storagePermission.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        } else {
            importFiles(uris)
        }
    }

    private fun hasStorageAccess(): Boolean =
        Build.VERSION.SDK_INT > MAX_SDK_WITH_STORAGE_PERMISSION ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

    /** Импорт идёт в области приложения: он не должен прерываться при повороте или уходе с экрана. */
    private fun importFiles(uris: List<Uri>) {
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

    private companion object {
        const val MAX_SDK_WITH_STORAGE_PERMISSION = 32 // выше разрешение READ_EXTERNAL_STORAGE не используется
    }
}
