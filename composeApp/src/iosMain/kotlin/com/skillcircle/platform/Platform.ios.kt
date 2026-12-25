package com.skillcircle.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.skillcircle.model.AVATAR_INITIAL_JPEG_QUALITY
import com.skillcircle.model.CalendarDate
import com.skillcircle.model.MAX_AVATAR_UPLOAD_BYTES
import com.skillcircle.model.validateAvatarUploadBytes
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.Image as SkiaImage
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitWeekday
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSUserDefaults
import platform.Foundation.getBytes
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.darwin.NSObject

data class AppleChromeState(
    val showTabBar: Boolean = false,
    val isAdminBar: Boolean = false,
    val selectedTabIndex: Int = 0,
    val hasUnreadMessages: Boolean = false,
    val hasPendingSwaps: Boolean = false,
    val toastMessage: String? = null
)

object AppleChromeBridge {
    var lastState: AppleChromeState = AppleChromeState()
    var onStateChanged: ((AppleChromeState) -> Unit)? = null
    var onUserTabSelected: ((Int) -> Unit)? = null
    var onAdminTabSelected: ((Int) -> Unit)? = null

    fun selectTabFromSwift(index: Int, isAdmin: Boolean) {
        if (isAdmin) {
            onAdminTabSelected?.invoke(index)
        } else {
            onUserTabSelected?.invoke(index)
        }
    }
}

object AppleNotificationBridge {
    var isForeground: Boolean = true
        private set
    private var pendingThreadId: String? = null
    private var pendingSwapTab: String? = null
    var onRequestPermission: (() -> Unit)? = null
    var onShowNotification: ((String, String, String, String?, String?) -> Unit)? = null
    var onCancelThreadNotifications: ((String) -> Unit)? = null
    var onCancelSwapNotifications: (() -> Unit)? = null
    var onUpdateBadge: ((Int) -> Unit)? = null
    var onOpenThreadCallback: ((String) -> Unit)? = null
    var onOpenSwapCallback: ((String) -> Unit)? = null
    var onForegroundChangedCallback: ((Boolean) -> Unit)? = null

    fun handleOpenThreadFromSwift(threadId: String) {
        val cleaned = threadId.trim()
        if (cleaned.isEmpty()) return
        val cb = onOpenThreadCallback
        if (cb != null) {
            cb(cleaned)
        } else {
            pendingThreadId = cleaned
        }
    }

    fun handleOpenSwapFromSwift(swapTab: String) {
        val cleaned = swapTab.trim()
        if (cleaned.isEmpty()) return
        val cb = onOpenSwapCallback
        if (cb != null) {
            cb(cleaned)
        } else {
            pendingSwapTab = cleaned
        }
    }

    fun setForegroundFromSwift(foreground: Boolean) {
        if (isForeground != foreground) {
            isForeground = foreground
            onForegroundChangedCallback?.invoke(foreground)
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
}

actual object AppStorage {
    private val defaults: NSUserDefaults
        get() = NSUserDefaults.standardUserDefaults

    actual fun getString(key: String, default: String): String =
        defaults.stringForKey(key) ?: default

    actual fun putString(key: String, value: String) {
        defaults.setObject(value, forKey = key)
        defaults.synchronize()
    }

    actual fun getBoolean(key: String, default: Boolean): Boolean =
        if (defaults.objectForKey(key) != null) defaults.boolForKey(key) else default

    actual fun putBoolean(key: String, value: Boolean) {
        defaults.setBool(value, forKey = key)
        defaults.synchronize()
    }

    actual fun getInt(key: String, default: Int): Int =
        if (defaults.objectForKey(key) != null) defaults.integerForKey(key).toInt() else default

    actual fun putInt(key: String, value: Int) {
        defaults.setInteger(value.toLong(), forKey = key)
        defaults.synchronize()
    }

    actual fun clearAll() {
        val domain = platform.Foundation.NSBundle.mainBundle.bundleIdentifier
        if (domain != null) {
            defaults.removePersistentDomainForName(domain)
        }
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // iOS uses top-bar back actions and edge gestures.
}

private class IosPhotoPickerDelegate(
    private val onResult: (ImageBitmap?, ByteArray?, String) -> Unit,
    private val onError: (String) -> Unit
) : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
    override fun imagePickerController(
        picker: UIImagePickerController,
        didFinishPickingMediaWithInfo: Map<Any?, *>
    ) {
        val uiImage = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
        val bytes = uiImage?.toJpegBytes()
        val validationError = bytes?.let { validateAvatarUploadBytes(it) }
        val bitmap = if (bytes != null && validationError == null) {
            runCatching { SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap() }.getOrNull()
        } else {
            null
        }
        picker.dismissViewControllerAnimated(true) {
            when {
                bytes == null -> onError("Selected file could not be read as an image.")
                validationError != null -> onError(validationError)
                bitmap == null -> onError("Selected file could not be decoded as an image.")
                else -> onResult(bitmap, bytes, "avatar.jpg")
            }
        }
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        picker.dismissViewControllerAnimated(true, completion = null)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun UIImage.toJpegBytes(): ByteArray? {
    val qualities = doubleArrayOf(AVATAR_INITIAL_JPEG_QUALITY / 100.0, 0.72, 0.60, 0.45)
    var lastBytes: ByteArray? = null
    for (quality in qualities) {
        val jpegData: NSData = UIImageJPEGRepresentation(this, quality) ?: continue
        val bytes = ByteArray(jpegData.length.toInt())
        if (bytes.isNotEmpty()) {
            bytes.usePinned { pinned ->
                jpegData.getBytes(pinned.addressOf(0), jpegData.length)
            }
        }
        lastBytes = bytes
        if (bytes.size <= MAX_AVATAR_UPLOAD_BYTES) break
    }
    return lastBytes
}

private var activePickerDelegate: IosPhotoPickerDelegate? = null

@Composable
actual fun rememberPhotoPicker(
    onImagePicked: (ImageBitmap?, ByteArray?, String) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    return remember {
        {
            var rootController: UIViewController? =
                (UIApplication.sharedApplication.windows.firstOrNull { (it as? UIWindow)?.isKeyWindow() == true } as? UIWindow)
                    ?.rootViewController
                    ?: (UIApplication.sharedApplication.windows.firstOrNull() as? UIWindow)?.rootViewController
            while (rootController?.presentedViewController != null) {
                rootController = rootController.presentedViewController
            }
            if (rootController != null &&
                UIImagePickerController.isSourceTypeAvailable(
                    UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypePhotoLibrary
                )
            ) {
                val picker = UIImagePickerController().apply {
                    sourceType =
                        UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypePhotoLibrary
                }
                val delegate = IosPhotoPickerDelegate(
                    onResult = { bmp, rawBytes, tag ->
                        activePickerDelegate = null
                        onImagePicked(bmp, rawBytes, tag)
                    },
                    onError = { message ->
                        activePickerDelegate = null
                        onError(message)
                    }
                )
                activePickerDelegate = delegate
                picker.delegate = delegate
                rootController.presentViewController(picker, animated = true, completion = null)
            }
        }
    }
}

actual fun currentTimestampLabel(): String {
    val formatter = NSDateFormatter().apply {
        dateFormat = "HH:mm"
    }
    return formatter.stringFromDate(NSDate())
}

actual fun currentEpochMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

actual fun currentLocalDate(): CalendarDate {
    val cal = NSCalendar.currentCalendar
    val components = cal.components(
        NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay,
        fromDate = NSDate()
    )
    return CalendarDate(
        year = components.year.toInt(),
        month = components.month.toInt(),
        dayOfMonth = components.day.toInt()
    )
}

actual fun currentSundayWindowBoundsMs(): Pair<Long, Long> {
    val cal = NSCalendar.currentCalendar
    val todayStart = cal.startOfDayForDate(NSDate())
    val weekday = cal.component(NSCalendarUnitWeekday, fromDate = todayStart) // 1 = Sunday
    val daysSinceSunday = ((weekday - 1L) + 7L) % 7L
    val sundayStart = cal.dateByAddingUnit(
        NSCalendarUnitDay,
        value = -daysSinceSunday,
        toDate = todayStart,
        options = 0u
    ) ?: todayStart
    val nextSunday = cal.dateByAddingUnit(
        NSCalendarUnitDay,
        value = 7L,
        toDate = sundayStart,
        options = 0u
    ) ?: sundayStart
    val startMs = (sundayStart.timeIntervalSince1970 * 1000.0).toLong()
    val endMs = (nextSunday.timeIntervalSince1970 * 1000.0).toLong()
    return startMs to endMs
}

actual val usesNativeAppleChrome: Boolean
    get() = AppleChromeBridge.onStateChanged != null

actual fun syncAppleChrome(
    showTabBar: Boolean,
    isAdminBar: Boolean,
    selectedTabIndex: Int,
    hasUnreadMessages: Boolean,
    hasPendingSwaps: Boolean,
    toastMessage: String?
) {
    val next = AppleChromeState(
        showTabBar = showTabBar,
        isAdminBar = isAdminBar,
        selectedTabIndex = selectedTabIndex,
        hasUnreadMessages = hasUnreadMessages,
        hasPendingSwaps = hasPendingSwaps,
        toastMessage = toastMessage
    )
    if (next != AppleChromeBridge.lastState) {
        AppleChromeBridge.lastState = next
        AppleChromeBridge.onStateChanged?.invoke(next)
    }
}

actual fun bindNativeAppleTabCallbacks(
    onSelectUserTab: (Int) -> Unit,
    onSelectAdminTab: (Int) -> Unit
) {
    AppleChromeBridge.onUserTabSelected = onSelectUserTab
    AppleChromeBridge.onAdminTabSelected = onSelectAdminTab
}

private val lightImpactGenerator by lazy {
    UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleLight).apply {
        prepare()
    }
}

actual fun triggerSelectionHaptic() {
    lightImpactGenerator.impactOccurred()
    lightImpactGenerator.prepare()
}

actual fun requestNotificationPermission() {
    AppleNotificationBridge.onRequestPermission?.invoke()
}

actual fun showSystemNotification(
    id: String,
    title: String,
    body: String,
    threadId: String?,
    swapTab: String?
) {
    AppleNotificationBridge.onShowNotification?.invoke(id, title, body, threadId, swapTab)
}

actual fun cancelSystemNotificationForThread(threadId: String) {
    AppleNotificationBridge.onCancelThreadNotifications?.invoke(threadId)
}

actual fun cancelSystemNotificationForSwaps() {
    AppleNotificationBridge.onCancelSwapNotifications?.invoke()
}

actual fun updateAppBadgeCount(count: Int) {
    AppleNotificationBridge.onUpdateBadge?.invoke(count.coerceAtLeast(0))
}

actual fun isAppInForeground(): Boolean = AppleNotificationBridge.isForeground

actual fun consumePendingNotificationThreadId(): String? =
    AppleNotificationBridge.consumePendingThreadId()

actual fun consumePendingNotificationSwapTab(): String? =
    AppleNotificationBridge.consumePendingSwapTab()

actual fun bindNotificationCallbacks(
    onOpenThread: (String) -> Unit,
    onForegroundChanged: (Boolean) -> Unit,
    onOpenSwap: (String) -> Unit
) {
    AppleNotificationBridge.onOpenThreadCallback = onOpenThread
    AppleNotificationBridge.onForegroundChangedCallback = onForegroundChanged
    AppleNotificationBridge.onOpenSwapCallback = onOpenSwap
}
