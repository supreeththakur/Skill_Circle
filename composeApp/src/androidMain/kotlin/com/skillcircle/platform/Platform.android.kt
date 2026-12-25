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
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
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
    private const val THREAD_NOTIFICATION_ID = 4100
    private const val SWAP_NOTIFICATION_ID = 4200

    var permissionRequester: (() -> Unit)? = null
    var isForeground: Boolean = true
        private set
    private var pendingThreadId: String? = null
    private var pendingSwapTab: String? = null
    var onOpenThreadCallback: ((String) -> Unit)? = null
    var onOpenSwapCallback: ((String) -> Unit)? = null
    var onForegroundChangedCallback: ((Boolean) -> Unit)? = null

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

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun showNotification(
        id: String,
        title: String,
        body: String,
        threadId: String?,
        swapTab: String? = null
    ) {
        val context = AndroidContextHolder.contextOrNull() ?: return
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val isMessage = !threadId.isNullOrBlank()
        val isSwap = !swapTab.isNullOrBlank()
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
            if (isMessage) {
                putExtra(EXTRA_THREAD_ID, threadId)
            }
            if (isSwap) {
                putExtra(EXTRA_SWAP_TAB, swapTab)
            }
        }
        val requestCode = (threadId ?: swapTab?.let { "swap_$id" } ?: id).hashCode()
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
        }
        if (contentIntent != null) {
            builder.setContentIntent(contentIntent)
        }

        val tag = when {
            isMessage -> threadId!!
            isSwap -> "swap_$id"
            else -> id
        }
        val notifId = if (isSwap) SWAP_NOTIFICATION_ID else THREAD_NOTIFICATION_ID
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
    swapTab: String?
) {
    AndroidNotificationBridge.showNotification(id, title, body, threadId, swapTab)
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

actual fun bindNotificationCallbacks(
    onOpenThread: (String) -> Unit,
    onForegroundChanged: (Boolean) -> Unit,
    onOpenSwap: (String) -> Unit
) {
    AndroidNotificationBridge.onOpenThreadCallback = onOpenThread
    AndroidNotificationBridge.onForegroundChangedCallback = onForegroundChanged
    AndroidNotificationBridge.onOpenSwapCallback = onOpenSwap
}
