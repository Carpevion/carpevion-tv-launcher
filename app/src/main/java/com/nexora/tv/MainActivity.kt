package com.nexora.tv

import android.content.ActivityNotFoundException
import android.content.Intent
import android.media.AudioManager
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("nexora", MODE_PRIVATE) }
    internal val mediaSessions by lazy { MediaSessions(this) }
    private val launcherViewModel: LauncherViewModel by viewModels()
    internal val apps: List<TvApp> get() = launcherViewModel.apps
    internal var wallpaperUri by mutableStateOf<Uri?>(null)
        private set

    private val wallpaperPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && uri != wallpaperUri) {
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val previous = wallpaperUri
                prefs.edit().putString("wallpaper_uri", uri.toString()).apply()
                wallpaperUri = uri
                releaseWallpaper(previous)
            } catch (_: SecurityException) {
                feedback("This provider cannot keep the image available. Choose another image.")
            }
        }
    }

    fun chooseWallpaper() {
        try {
            wallpaperPicker.launch(arrayOf("image/*"))
        } catch (_: ActivityNotFoundException) {
            feedback("A document picker is unavailable on this TV.")
        }
    }

    fun resetWallpaper() {
        val previous = wallpaperUri
        prefs.edit().remove("wallpaper_uri").apply()
        wallpaperUri = null
        releaseWallpaper(previous)
    }

    private fun releaseWallpaper(uri: Uri?) {
        if (uri != null) runCatching {
            contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private val usbPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            openIntent(
                Intent(Intent.ACTION_VIEW, uri)
                    .setDataAndType(uri, contentResolver.getType(uri))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                "Install a compatible media player to open this file."
            )
        }
    }

    fun browseUsb() {
        try {
            usbPicker.launch(arrayOf("video/*", "audio/*", "image/*"))
        } catch (_: ActivityNotFoundException) {
            feedback("A document picker is unavailable on this TV.")
        }
    }

    fun requestMediaAccess() {
        openIntent(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS), "Open notification access in device settings.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wallpaperUri = prefs.getString("wallpaper_uri", null)?.let(Uri::parse)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        lifecycle.addObserver(mediaSessions)
        setContent { LauncherScreen(this) }
    }

    override fun onResume() {
        super.onResume()
        refreshApps()
    }

    fun refreshApps() = launcherViewModel.refreshApps()

    fun openApp(packageName: String) {
        val app = apps.firstOrNull { it.packageName == packageName } ?: return
        val launch = Intent(Intent.ACTION_MAIN).setComponent(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        openIntent(launch, "Unable to open ${app.name}. Refresh the app list.")
    }

    internal fun openIntent(intent: Intent, fallback: String) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            feedback(fallback)
        } catch (_: SecurityException) {
            feedback(fallback)
        }
    }

    internal fun feedback(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    fun mediaKey(code: Int) {
        val audio = getSystemService(AUDIO_SERVICE) as AudioManager
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    fun tvInputs(): List<TvInputInfo> = runCatching {
        getSystemService(TvInputManager::class.java)?.tvInputList.orEmpty()
    }.getOrDefault(emptyList())

    fun openTvInput(input: TvInputInfo? = null) {
        val fallback = "Use the TV remote’s Input or Source button."
        if (input?.isPassthroughInput == true) {
            openIntent(Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(input.id)), fallback)
            return
        }
        val candidates = listOf("com.google.android.tv", "com.android.tv", "com.xiaomi.mitv.tvplayer")
        val launch = candidates.firstNotNullOfOrNull {
            packageManager.getLeanbackLaunchIntentForPackage(it) ?: packageManager.getLaunchIntentForPackage(it)
        }
        if (launch == null) feedback(fallback) else openIntent(launch, fallback)
    }
}

