package com.skillcircle.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.skillcircle.model.CalendarDate
import com.skillcircle.model.MAX_AVATAR_UPLOAD_BYTES
import com.skillcircle.model.isAllowedExternalWebUrl
import com.skillcircle.model.parseIsoLocalDate
import com.skillcircle.model.validateAvatarUploadBytes
import kotlinx.browser.window
import org.jetbrains.skia.Image as SkiaImage
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.js.ExperimentalWasmJsInterop

actual object AppStorage {
    private const val PREFIX = "skillcircle_"

    actual fun getString(key: String, default: String): String =
        runCatching { window.localStorage.getItem(PREFIX + key) }.getOrNull() ?: default

    actual fun putString(key: String, value: String) {
        runCatching { window.localStorage.setItem(PREFIX + key, value) }
    }

    actual fun getBoolean(key: String, default: Boolean): Boolean {
        val raw = runCatching { window.localStorage.getItem(PREFIX + key) }.getOrNull() ?: return default
        return raw.toBooleanStrictOrNull() ?: default
    }

    actual fun putBoolean(key: String, value: Boolean) {
        runCatching { window.localStorage.setItem(PREFIX + key, value.toString()) }
    }

    actual fun getInt(key: String, default: Int): Int {
        val raw = runCatching { window.localStorage.getItem(PREFIX + key) }.getOrNull() ?: return default
        return raw.toIntOrNull() ?: default
    }

    actual fun putInt(key: String, value: Int) {
        runCatching { window.localStorage.setItem(PREFIX + key, value.toString()) }
    }

    actual fun clearAll() {
        runCatching {
            val keys = buildList {
                for (i in 0 until window.localStorage.length) {
                    val k = window.localStorage.key(i)
                    if (k != null && k.startsWith(PREFIX)) add(k)
                }
            }
            keys.forEach { window.localStorage.removeItem(it) }
        }
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // Web uses in-app back navigation.
}

actual fun syncBackOverlayState(hasModalOrDialog: Boolean, hasDrawer: Boolean) = Unit

actual fun hasNestedOverlayBackHandler(): Boolean = false

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsTriggerPhotoPicker(
    maxBytes: Int,
    onBase64: (String) -> Unit,
    onError: (String) -> Unit
): Unit = js(
    """{
        const input = document.createElement('input');
        input.type = 'file';
        input.accept = 'image/jpeg,image/png,image/webp';
        input.onchange = () => {
            const file = input.files && input.files[0];
            if (!file) return;
            const allowed = ['image/jpeg', 'image/png', 'image/webp'];
            if (file.type && !allowed.includes(file.type.toLowerCase())) {
                onError('Only JPEG, PNG, and WebP profile images are allowed.');
                return;
            }
            if (file.size > maxBytes) {
                onError('Profile image must be 2 MB or smaller.');
                return;
            }
            const reader = new FileReader();
            reader.onload = () => {
                const res = reader.result;
                if (typeof res === 'string') {
                    const comma = res.indexOf(',');
                    onBase64(comma >= 0 ? res.slice(comma + 1) : res);
                }
            };
            reader.readAsDataURL(file);
        };
        input.click();
    }"""
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsCurrentHHMM(): String = js("new Date().toTimeString().slice(0, 5)")

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsDateNowMs(): Double = js("Date.now()")

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsCurrentLocalDateIso(): String = js(
    """(() => {
        const d = new Date();
        const y = String(d.getFullYear()).padStart(4, '0');
        const m = String(d.getMonth() + 1).padStart(2, '0');
        const day = String(d.getDate()).padStart(2, '0');
        return y + '-' + m + '-' + day;
    })()"""
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsLastSundayMidnightMs(): Double = js(
    """(() => {
        const d = new Date();
        d.setHours(0, 0, 0, 0);
        d.setDate(d.getDate() - d.getDay());
        return d.getTime();
    })()"""
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsNextSundayMidnightMs(): Double = js(
    """(() => {
        const d = new Date();
        d.setHours(0, 0, 0, 0);
        d.setDate(d.getDate() - d.getDay() + 7);
        return d.getTime();
    })()"""
)

@OptIn(ExperimentalEncodingApi::class)
@Composable
actual fun rememberPhotoPicker(
    onImagePicked: (ImageBitmap?, ByteArray?, String) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    return {
        jsTriggerPhotoPicker(
            maxBytes = MAX_AVATAR_UPLOAD_BYTES,
            onBase64 = { b64 ->
                val maxBase64Length = ((MAX_AVATAR_UPLOAD_BYTES + 2) / 3) * 4 + 16
                if (b64.length > maxBase64Length) {
                    onError("Profile image must be ${MAX_AVATAR_UPLOAD_BYTES / (1024 * 1024)} MB or smaller.")
                    return@jsTriggerPhotoPicker
                }
                val rawBytes = runCatching { Base64.decode(b64) }.getOrNull()
                if (rawBytes == null) {
                    onError("Selected file could not be read as an image.")
                    return@jsTriggerPhotoPicker
                }
                val validationError = validateAvatarUploadBytes(rawBytes)
                if (validationError != null) {
                    onError(validationError)
                    return@jsTriggerPhotoPicker
                }
                val bitmap = runCatching { SkiaImage.makeFromEncoded(rawBytes).toComposeImageBitmap() }.getOrNull()
                if (bitmap == null) {
                    onError("Selected file could not be decoded as an image.")
                    return@jsTriggerPhotoPicker
                }
                onImagePicked(bitmap, rawBytes, "web_photo")
            },
            onError = onError
        )
    }
}

actual fun currentTimestampLabel(): String = jsCurrentHHMM()

actual fun currentEpochMillis(): Long = jsDateNowMs().toLong()

actual fun currentLocalDate(): CalendarDate =
    parseIsoLocalDate(jsCurrentLocalDateIso()) ?: CalendarDate(2026, 1, 1)

actual fun currentSundayWindowBoundsMs(): Pair<Long, Long> =
    jsLastSundayMidnightMs().toLong() to jsNextSundayMidnightMs().toLong()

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

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsRequestNotificationPermission(): Unit = js(
    """{
        try {
            if (typeof Notification !== 'undefined' && Notification.permission === 'default') {
                Notification.requestPermission();
            }
        } catch (e) {}
    }"""
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsShowWebNotification(title: String, body: String, tag: String): Unit = js(
    """{
        try {
            if (typeof Notification !== 'undefined' && Notification.permission === 'granted') {
                new Notification(title, { body: body, tag: tag });
            }
        } catch (e) {}
    }"""
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsIsDocumentVisible(): Boolean = js(
    """(() => {
        try {
            return typeof document === 'undefined' || document.visibilityState === 'visible';
        } catch (e) {
            return true;
        }
    })()"""
)

actual fun triggerSelectionHaptic() = Unit

actual fun requestNotificationPermission() {
    runCatching { jsRequestNotificationPermission() }
}

actual fun showSystemNotification(
    id: String,
    title: String,
    body: String,
    threadId: String?,
    swapTab: String?,
    openTimetable: Boolean
) {
    runCatching { jsShowWebNotification(title, body, threadId ?: swapTab?.let { "swap_$id" } ?: if (openTimetable) "timetable_$id" else id) }
}

actual fun hasSystemNotificationPermission(): Boolean = true

actual fun openSystemNotificationSettings(): Boolean = false

actual fun bindNotificationPermissionCallback(onChanged: (Boolean) -> Unit) = Unit

actual fun cancelSystemNotificationForThread(threadId: String) = Unit

actual fun cancelSystemNotificationForSwaps() = Unit

actual fun updateAppBadgeCount(count: Int) = Unit

actual fun isAppInForeground(): Boolean = runCatching { jsIsDocumentVisible() }.getOrDefault(true)

actual fun consumePendingNotificationThreadId(): String? = null

actual fun consumePendingNotificationSwapTab(): String? = null

actual fun consumePendingNotificationTimetable(): Boolean = false

actual fun bindNotificationCallbacks(
    onOpenThread: (String) -> Unit,
    onForegroundChanged: (Boolean) -> Unit,
    onOpenSwap: (String) -> Unit,
    onOpenTimetable: () -> Unit
) = Unit

actual fun pushTokenPlatformName(): String = "web"

actual fun bindPushTokenCallback(onToken: (String) -> Unit) = Unit

actual fun currentPushToken(): String? = null

actual fun refreshPushToken() = Unit

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsOpenUrl(url: String): Unit = js("window.open(url, '_blank', 'noopener,noreferrer')")

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsCurrentMinutesOfDay(): Int = js("new Date().getHours() * 60 + new Date().getMinutes()")

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsTimezoneName(): String = js(
    """(() => {
        try { return Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC'; }
        catch (e) { return 'UTC'; }
    })()"""
)

actual fun openExternalUrl(url: String): Boolean {
    val cleanUrl = url.trim()
    if (!isAllowedExternalWebUrl(cleanUrl)) return false
    return runCatching { jsOpenUrl(cleanUrl); true }.getOrDefault(false)
}

actual fun saveSecureToken(key: String, value: String) {
    AppStorage.putString(key, value)
}

actual fun loadSecureToken(key: String): String? =
    AppStorage.getString(key, "").takeIf { it.isNotBlank() }

actual fun removeSecureToken(key: String) {
    AppStorage.putString(key, "")
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsLocalDateTimeToEpochMs(
    year: Int,
    month1Based: Int,
    day: Int,
    hour: Int,
    minute: Int
): Double = js("new Date(year, month1Based - 1, day, hour, minute, 0, 0).getTime()")

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsEpochMsToLocalParts(epochMs: Double): String = js(
    """(() => {
        const d = new Date(epochMs);
        const y = String(d.getFullYear()).padStart(4, '0');
        const m = String(d.getMonth() + 1).padStart(2, '0');
        const day = String(d.getDate()).padStart(2, '0');
        const mins = d.getHours() * 60 + d.getMinutes();
        return y + '-' + m + '-' + day + '|' + mins;
    })()"""
)

actual fun currentTimeMinutesOfDay(): Int = runCatching { jsCurrentMinutesOfDay() }.getOrDefault(0)

actual fun currentTimezoneLabel(): String = runCatching { jsTimezoneName() }.getOrDefault("UTC")

actual fun localDateTimeToEpochMillis(date: CalendarDate, hour: Int, minute: Int): Long =
    jsLocalDateTimeToEpochMs(
        year = date.year,
        month1Based = date.month,
        day = date.dayOfMonth,
        hour = hour.coerceIn(0, 23),
        minute = minute.coerceIn(0, 59)
    ).toLong()

actual fun epochMillisToLocalDateTime(epochMillis: Long): Pair<CalendarDate, Int> {
    val parts = runCatching { jsEpochMsToLocalParts(epochMillis.toDouble()) }.getOrDefault("")
    val date = parseIsoLocalDate(parts.substringBefore('|', "")) ?: currentLocalDate()
    val minutes = parts.substringAfter('|', "0").toIntOrNull()?.coerceIn(0, 1439) ?: 0
    return date to minutes
}

actual fun bindAuthDeepLinkCallback(onDeepLink: (String) -> Unit) = Unit

actual fun consumePendingAuthDeepLink(): String? = null

actual fun scheduleLocalClassReminder(
    id: String,
    title: String,
    body: String,
    triggerAtEpochMs: Long
) = Unit

actual fun cancelLocalClassReminder(id: String) = Unit
