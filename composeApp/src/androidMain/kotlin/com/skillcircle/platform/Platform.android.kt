package com.skillcircle.platform

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.skillcircle.model.AVATAR_INITIAL_JPEG_QUALITY
import com.skillcircle.model.CalendarDate
import com.skillcircle.model.MAX_AVATAR_DIMENSION_PX
import com.skillcircle.model.MAX_AVATAR_SOURCE_BYTES
import com.skillcircle.model.MAX_AVATAR_UPLOAD_BYTES
import com.skillcircle.model.calculateAvatarSampleSize
import com.skillcircle.model.calculateAvatarTargetDimensions
import com.skillcircle.model.isAllowedAvatarSourceMimeType
import com.skillcircle.model.isAllowedExternalWebUrl
import com.skillcircle.model.isAuthCallbackDeepLink
import com.skillcircle.model.validateAvatarSourceSize
import com.skillcircle.model.validateAvatarUploadBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object AndroidContextHolder {
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun contextOrNull(): Context? = appContext

    fun prefsOrNull(): SharedPreferences? =
        appContext?.getSharedPreferences("skillcircle_prefs", Context.MODE_PRIVATE)
}

object AndroidNotificationBridge {
    const val CHANNEL_MESSAGES = "skillcircle_messages"
    const val CHANNEL_SWAPS = "skillcircle_swaps"
    const val CHANNEL_UPDATES = "skillcircle_updates"
    const val EXTRA_THREAD_ID = "skillcircle_thread_id"
    const val EXTRA_SWAP_TAB = "skillcircle_swap_tab"
    const val EXTRA_OPEN_TIMETABLE = "skillcircle_open_timetable"
    private const val THREAD_NOTIFICATION_ID = 4100
    private const val SWAP_NOTIFICATION_ID = 4200
    private const val TIMETABLE_NOTIFICATION_ID = 4300

    var permissionRequester: (() -> Unit)? = null
    var isForeground: Boolean = true
        private set
    private var pendingThreadId: String? = null
    private var pendingSwapTab: String? = null
    private var pendingOpenTimetable: Boolean = false
    var onOpenThreadCallback: ((String) -> Unit)? = null
    var onOpenSwapCallback: ((String) -> Unit)? = null
    var onOpenTimetableCallback: (() -> Unit)? = null
    var onForegroundChangedCallback: ((Boolean) -> Unit)? = null
    var onPermissionChangedCallback: ((Boolean) -> Unit)? = null

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val messagesChannel = NotificationChannel(
            CHANNEL_MESSAGES,
            "Messages",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Realtime chat messages from skill swap partners"
            enableVibration(true)
            setShowBadge(true)
        }
        val swapsChannel = NotificationChannel(
            CHANNEL_SWAPS,
            "Swap Requests",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Instant alerts for incoming swap requests and status updates"
            enableVibration(true)
            setShowBadge(true)
        }
        val updatesChannel = NotificationChannel(
            CHANNEL_UPDATES,
            "Updates",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Class reminders and account updates"
            setShowBadge(true)
        }
        manager.createNotificationChannel(messagesChannel)
        manager.createNotificationChannel(swapsChannel)
        manager.createNotificationChannel(updatesChannel)
    }

    fun setAppForeground(foreground: Boolean) {
        if (isForeground != foreground) {
            isForeground = foreground
            onForegroundChangedCallback?.invoke(foreground)
        }
    }

    fun handleOpenThreadIntent(threadId: String?) {
        val cleaned = threadId?.trim().orEmpty()
        if (cleaned.isEmpty()) return
        val callback = onOpenThreadCallback
        if (callback != null) {
            callback(cleaned)
        } else {
            pendingThreadId = cleaned
        }
    }

    fun handleOpenSwapIntent(swapTab: String?) {
        val cleaned = swapTab?.trim().orEmpty()
        if (cleaned.isEmpty()) return
        val callback = onOpenSwapCallback
        if (callback != null) {
            callback(cleaned)
        } else {
            pendingSwapTab = cleaned
        }
    }

    fun handleOpenTimetableIntent() {
        val callback = onOpenTimetableCallback
        if (callback != null) {
            callback()
        } else {
            pendingOpenTimetable = true
        }
    }

    fun consumePendingThreadId(): String? {
        val current = pendingThreadId
        pendingThreadId = null
        return current
    }

    fun consumePendingSwapTab(): String? {
        val current = pendingSwapTab
        pendingSwapTab = null
        return current
    }

    fun consumePendingTimetable(): Boolean {
        val current = pendingOpenTimetable
        pendingOpenTimetable = false
        return current
    }

    fun notifyPermissionChanged(granted: Boolean) {
        onPermissionChangedCallback?.invoke(granted)
    }

    fun refreshPermissionState(context: Context) {
        onPermissionChangedCallback?.invoke(hasNotificationPermission(context))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val systemEnabled = manager?.areNotificationsEnabled() ?: true
        if (!systemEnabled) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun openNotificationSettings(context: Context): Boolean {
        val appSettingsIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        }
        return runCatching {
            context.startActivity(appSettingsIntent)
            true
        }.getOrElse {
            runCatching {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(fallback)
                true
            }.getOrDefault(false)
        }
    }

    fun showNotification(
        id: String,
        title: String,
        body: String,
        threadId: String?,
        swapTab: String? = null,
        openTimetable: Boolean = false
    ) {
        val context = AndroidContextHolder.contextOrNull() ?: return
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val isMessage = !threadId.isNullOrBlank()
        val isSwap = !isMessage && !swapTab.isNullOrBlank()
        val isTimetable = !isMessage && !isSwap && openTimetable
        val channelId = when {
            isMessage -> CHANNEL_MESSAGES
            isSwap -> CHANNEL_SWAPS
            else -> CHANNEL_UPDATES
        }
        val smallIconRes = context.resources
            .getIdentifier("ic_stat_skillcircle", "drawable", context.packageName)
            .takeIf { it != 0 } ?: context.applicationInfo.icon

        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            when {
                isMessage -> putExtra(EXTRA_THREAD_ID, threadId)
                isSwap -> putExtra(EXTRA_SWAP_TAB, swapTab)
                isTimetable -> putExtra(EXTRA_OPEN_TIMETABLE, true)
            }
        }
        val requestCode = when {
            isMessage -> threadId!!.hashCode()
            isSwap -> "swap_$id".hashCode()
            isTimetable -> "timetable_$id".hashCode()
            else -> id.hashCode()
        }
        val contentIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                requestCode,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context).setPriority(
                if (isMessage || isSwap) Notification.PRIORITY_HIGH else Notification.PRIORITY_DEFAULT
            )
        }

        builder
            .setSmallIcon(smallIconRes)
            .setContentTitle(title.ifBlank { "SkillCircle" })
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())

        when {
            isMessage -> builder.setCategory(Notification.CATEGORY_MESSAGE)
            isSwap -> builder.setCategory(Notification.CATEGORY_SOCIAL)
            isTimetable -> builder.setCategory(Notification.CATEGORY_REMINDER)
        }
        if (contentIntent != null) {
            builder.setContentIntent(contentIntent)
        }

        val tag = when {
            isMessage -> threadId!!
            isSwap -> "swap_$id"
            isTimetable -> "timetable_$id"
            else -> id
        }
        val notifId = when {
            isSwap -> SWAP_NOTIFICATION_ID
            isTimetable -> TIMETABLE_NOTIFICATION_ID
            else -> THREAD_NOTIFICATION_ID
        }
        runCatching {
            manager.notify(tag, notifId, builder.build())
        }
    }

    fun cancelForThread(threadId: String) {
        val context = AndroidContextHolder.contextOrNull() ?: return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching {
            manager.cancel(threadId, THREAD_NOTIFICATION_ID)
        }
    }

    fun cancelForSwaps() {
        val context = AndroidContextHolder.contextOrNull() ?: return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching {
            manager.activeNotifications
                ?.filter { it.id == SWAP_NOTIFICATION_ID }
                ?.forEach { manager.cancel(it.tag, it.id) }
        }
    }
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

actual fun syncBackOverlayState(hasModalOrDialog: Boolean, hasDrawer: Boolean) = Unit

actual fun hasNestedOverlayBackHandler(): Boolean = false

private sealed interface DecodedAvatarResult {
    data class Success(val bitmap: ImageBitmap, val jpegBytes: ByteArray, val label: String) : DecodedAvatarResult
    data class Error(val message: String) : DecodedAvatarResult
}

private class BoundedInputStream(
    delegate: InputStream,
    private val maxBytes: Long
) : FilterInputStream(delegate) {
    private var bytesRead: Long = 0L
    var exceeded: Boolean = false
        private set

    override fun read(): Int {
        val value = super.read()
        if (value != -1) {
            bytesRead += 1L
            checkLimit()
        }
        return value
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        val count = super.read(b, off, len)
        if (count > 0) {
            bytesRead += count.toLong()
            checkLimit()
        }
        return count
    }

    private fun checkLimit() {
        if (bytesRead > maxBytes) {
            exceeded = true
            throw IOException("Image exceeds maximum allowed size")
        }
    }
}

private fun queryUriSizeBytes(context: Context, uri: Uri): Long? {
    val afdSize = runCatching {
        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
    }.getOrNull()
    if (afdSize != null && afdSize >= 0L) return afdSize

    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else null
            } else {
                null
            }
        }
    }.getOrNull()?.takeIf { it >= 0L }
}

private fun readExifOrientation(context: Context, uri: Uri): Int = runCatching {
    context.contentResolver.openInputStream(uri)?.use { stream ->
        BoundedInputStream(stream, MAX_AVATAR_SOURCE_BYTES.toLong()).use { bounded ->
            ExifInterface(bounded).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }
    } ?: ExifInterface.ORIENTATION_NORMAL
}.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
            matrix.setRotate(180f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.setRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.setRotate(-90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
        else -> return bitmap
    }
    return runCatching {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }.getOrDefault(bitmap)
}

private fun processAvatarUri(context: Context, uri: Uri): DecodedAvatarResult {
    val maxSourceBytes = MAX_AVATAR_SOURCE_BYTES.toLong()
    val reportedMime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
    if (reportedMime != null && !isAllowedAvatarSourceMimeType(reportedMime)) {
        return DecodedAvatarResult.Error("Please choose a JPEG, PNG, WebP, or HEIC image.")
    }

    val reportedSize = queryUriSizeBytes(context, uri)
    if (reportedSize != null) {
        validateAvatarSourceSize(reportedSize)?.let { message ->
            return DecodedAvatarResult.Error(message)
        }
    }

    // Pass 1: decode image bounds only (no full pixel allocation).
    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    var boundsExceeded = false
    val boundsStreamOpened = runCatching {
        context.contentResolver.openInputStream(uri)?.use { rawStream ->
            val bounded = BoundedInputStream(rawStream, maxSourceBytes)
            try {
                BitmapFactory.decodeStream(bounded, null, boundsOpts)
            } finally {
                boundsExceeded = bounded.exceeded
            }
            true
        } ?: false
    }.getOrDefault(false)

    if (boundsExceeded) {
        return DecodedAvatarResult.Error(
            "Image is too large (max ${MAX_AVATAR_SOURCE_BYTES / (1024 * 1024)} MB). Please choose a smaller photo."
        )
    }
    if (!boundsStreamOpened) {
        return DecodedAvatarResult.Error("Could not open the selected file. Please try another photo.")
    }
    if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0 ||
        !isAllowedAvatarSourceMimeType(boundsOpts.outMimeType)
    ) {
        return DecodedAvatarResult.Error("Selected file is not a supported image.")
    }

    // Pass 2: decode downsampled bitmap with retry on OutOfMemoryError.
    var sampleSize = calculateAvatarSampleSize(
        width = boundsOpts.outWidth,
        height = boundsOpts.outHeight,
        maxDimensionPx = MAX_AVATAR_DIMENSION_PX
    )
    var decoded: Bitmap? = null
    for (attempt in 0..1) {
        var decodeExceeded = false
        try {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            decoded = context.contentResolver.openInputStream(uri)?.use { rawStream ->
                val bounded = BoundedInputStream(rawStream, maxSourceBytes)
                try {
                    BitmapFactory.decodeStream(bounded, null, opts)
                } finally {
                    decodeExceeded = bounded.exceeded
                }
            }
            if (decodeExceeded) {
                decoded?.recycle()
                return DecodedAvatarResult.Error(
                    "Image is too large (max ${MAX_AVATAR_SOURCE_BYTES / (1024 * 1024)} MB). Please choose a smaller photo."
                )
            }
            break
        } catch (_: OutOfMemoryError) {
            decoded?.recycle()
            decoded = null
            if (attempt == 1) {
                return DecodedAvatarResult.Error(
                    "Image is too large to process on this device. Please choose a smaller photo."
                )
            }
            sampleSize *= 2
        } catch (_: IOException) {
            decoded?.recycle()
            decoded = null
            if (decodeExceeded) {
                return DecodedAvatarResult.Error(
                    "Image is too large (max ${MAX_AVATAR_SOURCE_BYTES / (1024 * 1024)} MB). Please choose a smaller photo."
                )
            }
            return DecodedAvatarResult.Error("Could not read the selected image. Please try another photo.")
        }
    }

    val initialBitmap = decoded
        ?: return DecodedAvatarResult.Error("Selected file could not be decoded as an image.")

    // Scale to maximum profile size before rotating to minimize peak memory.
    val (targetW, targetH) = calculateAvatarTargetDimensions(
        width = initialBitmap.width,
        height = initialBitmap.height,
        maxDimensionPx = MAX_AVATAR_DIMENSION_PX
    )
    if (targetW <= 0 || targetH <= 0) {
        initialBitmap.recycle()
        return DecodedAvatarResult.Error("Selected image has invalid dimensions.")
    }

    val scaledBitmap = if (targetW != initialBitmap.width || targetH != initialBitmap.height) {
        try {
            Bitmap.createScaledBitmap(initialBitmap, targetW, targetH, true)
        } catch (_: OutOfMemoryError) {
            initialBitmap.recycle()
            return DecodedAvatarResult.Error(
                "Image is too large to resize on this device. Please choose a smaller photo."
            )
        }
    } else {
        initialBitmap
    }
    if (scaledBitmap !== initialBitmap) {
        initialBitmap.recycle()
    }

    val orientation = readExifOrientation(context, uri)
    val finalBitmap = applyExifOrientation(scaledBitmap, orientation)
    if (finalBitmap !== scaledBitmap) {
        scaledBitmap.recycle()
    }

    // Compress to JPEG, stepping down quality if needed to fit upload limit.
    val qualities = intArrayOf(AVATAR_INITIAL_JPEG_QUALITY, 72, 60, 45)
    var compressedBytes: ByteArray? = null
    for (quality in qualities) {
        val out = ByteArrayOutputStream()
        val ok = finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        if (!ok) continue
        val candidate = out.toByteArray()
        compressedBytes = candidate
        if (candidate.size <= MAX_AVATAR_UPLOAD_BYTES) {
            break
        }
    }

    val jpegBytes = compressedBytes
    if (jpegBytes == null) {
        finalBitmap.recycle()
        return DecodedAvatarResult.Error("Could not compress selected image.")
    }
    validateAvatarUploadBytes(jpegBytes)?.let { message ->
        finalBitmap.recycle()
        return DecodedAvatarResult.Error(message)
    }

    return DecodedAvatarResult.Success(
        bitmap = finalBitmap.asImageBitmap(),
        jpegBytes = jpegBytes,
        label = "avatar.jpg"
    )
}

@Composable
actual fun rememberPhotoPicker(
    onImagePicked: (ImageBitmap?, ByteArray?, String) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnImagePicked by rememberUpdatedState(onImagePicked)
    val currentOnError by rememberUpdatedState(onError)
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    processAvatarUri(context.applicationContext, uri)
                }
                when (result) {
                    is DecodedAvatarResult.Success -> {
                        currentOnImagePicked(result.bitmap, result.jpegBytes, result.label)
                    }
                    is DecodedAvatarResult.Error -> {
                        currentOnError(result.message)
                    }
                }
            }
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

actual fun currentLocalDate(): CalendarDate {
    val cal = Calendar.getInstance()
    return CalendarDate(
        year = cal.get(Calendar.YEAR),
        month = cal.get(Calendar.MONTH) + 1,
        dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
    )
}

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

actual fun requestNotificationPermission() {
    val context = AndroidContextHolder.contextOrNull() ?: return
    AndroidNotificationBridge.ensureChannels(context)
    if (!AndroidNotificationBridge.hasNotificationPermission(context)) {
        AndroidNotificationBridge.permissionRequester?.invoke()
    }
}

actual fun showSystemNotification(
    id: String,
    title: String,
    body: String,
    threadId: String?,
    swapTab: String?,
    openTimetable: Boolean
) {
    AndroidNotificationBridge.showNotification(id, title, body, threadId, swapTab, openTimetable)
}

actual fun hasSystemNotificationPermission(): Boolean {
    val context = AndroidContextHolder.contextOrNull() ?: return true
    return AndroidNotificationBridge.hasNotificationPermission(context)
}

actual fun openSystemNotificationSettings(): Boolean {
    val context = AndroidContextHolder.contextOrNull() ?: return false
    return AndroidNotificationBridge.openNotificationSettings(context)
}

actual fun bindNotificationPermissionCallback(onChanged: (Boolean) -> Unit) {
    AndroidNotificationBridge.onPermissionChangedCallback = onChanged
}

actual fun cancelSystemNotificationForThread(threadId: String) {
    AndroidNotificationBridge.cancelForThread(threadId)
}

actual fun cancelSystemNotificationForSwaps() {
    AndroidNotificationBridge.cancelForSwaps()
}

actual fun updateAppBadgeCount(count: Int) = Unit

actual fun isAppInForeground(): Boolean = AndroidNotificationBridge.isForeground

actual fun consumePendingNotificationThreadId(): String? =
    AndroidNotificationBridge.consumePendingThreadId()

actual fun consumePendingNotificationSwapTab(): String? =
    AndroidNotificationBridge.consumePendingSwapTab()

actual fun consumePendingNotificationTimetable(): Boolean =
    AndroidNotificationBridge.consumePendingTimetable()

actual fun bindNotificationCallbacks(
    onOpenThread: (String) -> Unit,
    onForegroundChanged: (Boolean) -> Unit,
    onOpenSwap: (String) -> Unit,
    onOpenTimetable: () -> Unit
) {
    AndroidNotificationBridge.onOpenThreadCallback = onOpenThread
    AndroidNotificationBridge.onForegroundChangedCallback = onForegroundChanged
    AndroidNotificationBridge.onOpenSwapCallback = onOpenSwap
    AndroidNotificationBridge.onOpenTimetableCallback = onOpenTimetable
}

actual fun pushTokenPlatformName(): String = "android"

actual fun bindPushTokenCallback(onToken: (String) -> Unit) {
    AndroidPushTokenBridge.onTokenReceived = onToken
}

actual fun currentPushToken(): String? = AndroidPushTokenBridge.currentToken()

actual fun refreshPushToken() {
    AndroidPushTokenBridge.requestTokenRefresh()
}

object AndroidAuthLinkBridge {
    private var pendingUri: String? = null
    var onDeepLinkCallback: ((String) -> Unit)? = null

    fun handleIncomingUri(rawUri: String?) {
        val cleaned = rawUri?.trim().orEmpty()
        if (!isAuthCallbackDeepLink(cleaned)) return
        val cb = onDeepLinkCallback
        if (cb != null) {
            cb(cleaned)
        } else {
            pendingUri = cleaned
        }
    }

    fun consumePending(): String? {
        val cur = pendingUri
        pendingUri = null
        return cur
    }
}

object AndroidPushTokenBridge {
    var onTokenReceived: ((String) -> Unit)? = null
    var onRefreshTokenRequested: (() -> Unit)? = null
    private var lastToken: String? = null

    fun handleNewToken(token: String?) {
        val cleaned = token?.trim().orEmpty()
        if (cleaned.isEmpty()) return
        lastToken = cleaned
        onTokenReceived?.invoke(cleaned)
    }

    fun currentToken(): String? = lastToken

    fun requestTokenRefresh() {
        onRefreshTokenRequested?.invoke()
    }
}

actual fun openExternalUrl(url: String): Boolean {
    val cleanUrl = url.trim()
    if (!isAllowedExternalWebUrl(cleanUrl)) return false
    val context = AndroidContextHolder.contextOrNull() ?: return false
    return runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

actual fun saveSecureToken(key: String, value: String) {
    AppStorage.putString(key, value)
}

actual fun loadSecureToken(key: String): String? =
    AppStorage.getString(key, "").takeIf { it.isNotBlank() }

actual fun removeSecureToken(key: String) {
    AppStorage.putString(key, "")
}

actual fun currentTimeMinutesOfDay(): Int {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

actual fun currentTimezoneLabel(): String =
    runCatching { java.util.TimeZone.getDefault().id }.getOrDefault("UTC")

actual fun localDateTimeToEpochMillis(date: CalendarDate, hour: Int, minute: Int): Long {
    val cal = Calendar.getInstance().apply {
        clear()
        set(
            date.year,
            (date.month - 1).coerceIn(0, 11),
            date.dayOfMonth,
            hour.coerceIn(0, 23),
            minute.coerceIn(0, 59),
            0
        )
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

actual fun epochMillisToLocalDateTime(epochMillis: Long): Pair<CalendarDate, Int> {
    val cal = Calendar.getInstance().apply {
        timeInMillis = epochMillis
    }
    val date = CalendarDate(
        year = cal.get(Calendar.YEAR),
        month = cal.get(Calendar.MONTH) + 1,
        dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
    )
    val minutesOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    return date to minutesOfDay
}

actual fun bindAuthDeepLinkCallback(onDeepLink: (String) -> Unit) {
    AndroidAuthLinkBridge.onDeepLinkCallback = onDeepLink
}

actual fun consumePendingAuthDeepLink(): String? = AndroidAuthLinkBridge.consumePending()

actual fun scheduleLocalClassReminder(
    id: String,
    title: String,
    body: String,
    triggerAtEpochMs: Long
) {
    val context = AndroidContextHolder.contextOrNull() ?: return
    if (triggerAtEpochMs <= System.currentTimeMillis()) return
    runCatching {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return
        val intent = Intent("com.skillcircle.app.CLASS_REMINDER").apply {
            setPackage(context.packageName)
            putExtra("reminder_id", id)
            putExtra("reminder_title", title)
            putExtra("reminder_body", body)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, triggerAtEpochMs, pi)
    }
}

actual fun cancelLocalClassReminder(id: String) {
    val context = AndroidContextHolder.contextOrNull() ?: return
    runCatching {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return
        val intent = Intent("com.skillcircle.app.CLASS_REMINDER").apply {
            setPackage(context.packageName)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pi)
        pi.cancel()
    }
}
