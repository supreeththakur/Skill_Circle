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
import java.util.Calendar
import java.util.Date
import java.util.Locale

object AndroidContextHolder {
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun prefsOrNull(): SharedPreferences? =
        appContext?.getSharedPreferences("skillcircle_prefs", Context.MODE_PRIVATE)
}

actual object AppStorage {
    private val memoryFallback = mutableMapOf<String, Any>()

    actual fun getString(key: String, default: String): String =
        AndroidContextHolder.prefsOrNull()?.getString(key, default)
            ?: (memoryFallback[key] as? String ?: default)

    actual fun putString(key: String, value: String) {
        val prefs = AndroidContextHolder.prefsOrNull()
        if (prefs != null) prefs.edit().putString(key, value).apply()
        else memoryFallback[key] = value
    }

    actual fun getBoolean(key: String, default: Boolean): Boolean =
        AndroidContextHolder.prefsOrNull()?.getBoolean(key, default)
            ?: (memoryFallback[key] as? Boolean ?: default)

    actual fun putBoolean(key: String, value: Boolean) {
        val prefs = AndroidContextHolder.prefsOrNull()
        if (prefs != null) prefs.edit().putBoolean(key, value).apply()
        else memoryFallback[key] = value
    }

    actual fun getInt(key: String, default: Int): Int =
        AndroidContextHolder.prefsOrNull()?.getInt(key, default)
            ?: (memoryFallback[key] as? Int ?: default)

    actual fun putInt(key: String, value: Int) {
        val prefs = AndroidContextHolder.prefsOrNull()
        if (prefs != null) prefs.edit().putInt(key, value).apply()
        else memoryFallback[key] = value
    }

    actual fun clearAll() {
        val prefs = AndroidContextHolder.prefsOrNull()
        if (prefs != null) prefs.edit().clear().apply()
        else memoryFallback.clear()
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

actual fun currentEpochMillis(): Long = System.currentTimeMillis()

actual fun currentSundayWindowBoundsMs(): Pair<Long, Long> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val diff = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY + 7) % 7
    cal.add(Calendar.DAY_OF_YEAR, -diff)
    val startMs = cal.timeInMillis
    cal.add(Calendar.DAY_OF_YEAR, 7)
    val nextSundayMs = cal.timeInMillis
    return startMs to nextSundayMs
}

actual val usesNativeAppleChrome: Boolean = false

actual fun syncAppleChrome(
    showTabBar: Boolean,
    isAdminBar: Boolean,
    selectedTabIndex: Int,
    hasUnreadMessages: Boolean,
    hasPendingSwaps: Boolean,
    toastMessage: String?
) = Unit

actual fun bindNativeAppleTabCallbacks(
    onSelectUserTab: (Int) -> Unit,
    onSelectAdminTab: (Int) -> Unit
) = Unit

actual fun triggerSelectionHaptic() = Unit
