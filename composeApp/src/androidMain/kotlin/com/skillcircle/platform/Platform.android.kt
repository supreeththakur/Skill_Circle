package com.skillcircle.platform

import android.content.Context
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AndroidContextHolder {
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun requirePrefs(): SharedPreferences {
        val ctx = appContext ?: error("AndroidContextHolder not initialized")
        return ctx.getSharedPreferences("skillcircle_prefs", Context.MODE_PRIVATE)
    }
}

actual object AppStorage {
    actual fun getString(key: String, default: String): String =
        AndroidContextHolder.requirePrefs().getString(key, default) ?: default

    actual fun putString(key: String, value: String) {
        AndroidContextHolder.requirePrefs().edit().putString(key, value).apply()
    }

    actual fun getBoolean(key: String, default: Boolean): Boolean =
        AndroidContextHolder.requirePrefs().getBoolean(key, default)

    actual fun putBoolean(key: String, value: Boolean) {
        AndroidContextHolder.requirePrefs().edit().putBoolean(key, value).apply()
    }

    actual fun getInt(key: String, default: Int): Int =
        AndroidContextHolder.requirePrefs().getInt(key, default)

    actual fun putInt(key: String, value: Int) {
        AndroidContextHolder.requirePrefs().edit().putInt(key, value).apply()
    }

    actual fun clearAll() {
        AndroidContextHolder.requirePrefs().edit().clear().apply()
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

@Composable
actual fun rememberPhotoPicker(onImagePicked: (ImageBitmap?, ByteArray?, String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val rawBytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            val bitmap = rawBytes?.let { bytes ->
                runCatching {
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }.getOrNull()
            }
            onImagePicked(bitmap, rawBytes, uri.toString())
        }
    }
    return {
        launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
}

actual fun currentTimestampLabel(): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}
