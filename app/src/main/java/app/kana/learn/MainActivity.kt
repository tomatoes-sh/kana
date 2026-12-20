package app.kana.learn

import android.app.Activity
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class MainActivity : ComponentActivity() {

    private val viewModel: KanaViewModel by viewModels()

    private val exportJsonLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.exportBackupToUri(uri)
    }

    private val importJsonLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importBackupFromUri(uri)
    }

    private val importApkgLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val name = resolveDisplayName(uri) ?: "custom_deck.apkg"
            viewModel.importApkgFromUri(uri, name)
        }
    }

    private val legacyGoogleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        viewModel.handleLegacyGoogleSignInResult(result.resultCode == Activity.RESULT_OK, result.data)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            KanaAppRoot(
                viewModel = viewModel,
                onExportJsonClick = { exportJsonLauncher.launch("kana_backup.json") },
                onImportJsonClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                onImportApkgClick = { importApkgLauncher.launch(arrayOf("*/*")) },
                onSignInWithGoogleClick = {
                    viewModel.signInWithGoogle(this) { intent ->
                        legacyGoogleSignInLauncher.launch(intent)
                    }
                },
            )
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.flushPendingCloudSync()
    }

    private fun resolveDisplayName(uri: android.net.Uri): String? {
        return contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }
}
