package com.skillcircle.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.skillcircle.model.AVATAR_INITIAL_JPEG_QUALITY
import com.skillcircle.model.CalendarDate
import com.skillcircle.model.MAX_AVATAR_UPLOAD_BYTES
import com.skillcircle.model.isAllowedExternalWebUrl
import com.skillcircle.model.isAuthCallbackDeepLink
import com.skillcircle.model.isUserScopedStorageKey
import com.skillcircle.model.validateAvatarUploadBytes
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.Image as SkiaImage
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitWeekday
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSTimeZone
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.getBytes
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIAdaptivePresentationControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UIPresentationController
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UISceneActivationStateForegroundInactive
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.presentationController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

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

    val isNativeChromeActive: Boolean
        get() = usesNativeAppleChrome

    fun selectTabFromSwift(index: Int, isAdmin: Boolean) {
        if (isAdmin) {
            onAdminTabSelected?.invoke(index)
        } else {
            onUserTabSelected?.invoke(index)
        }
    }

    fun syncState(
        showTabBar: Boolean,
        isAdminBar: Boolean,
        selectedTabIndex: Int,
        hasUnreadMessages: Boolean,
        hasPendingSwaps: Boolean,
        toastMessage: String?
    ) {
        syncAppleChrome(
            showTabBar = showTabBar,
            isAdminBar = isAdminBar,
            selectedTabIndex = selectedTabIndex,
            hasUnreadMessages = hasUnreadMessages,
            hasPendingSwaps = hasPendingSwaps,
            toastMessage = toastMessage
        )
    }

    fun bindTabCallbacks(
        onSelectUserTab: (Int) -> Unit,
        onSelectAdminTab: (Int) -> Unit
    ) {
        bindNativeAppleTabCallbacks(
            onSelectUserTab = onSelectUserTab,
            onSelectAdminTab = onSelectAdminTab
        )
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
    var onDeviceTokenReceived: ((String) -> Unit)? = null
    var onScheduleReminder: ((String, String, String, Long) -> Unit)? = null
    var onCancelReminder: ((String) -> Unit)? = null
    private var lastDeviceToken: String? = null

    fun handleDeviceTokenFromSwift(hexToken: String) {
        val cleaned = hexToken.trim()
        if (cleaned.isEmpty()) return
        lastDeviceToken = cleaned
        onDeviceTokenReceived?.invoke(cleaned)
    }

    fun currentDeviceToken(): String? = lastDeviceToken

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

object AppleKeychainBridge {
    var onSave: ((String, String) -> Unit)? = null
    var onLoad: ((String) -> String?)? = null
    var onDelete: ((String) -> Unit)? = null
}

object AppleAuthLinkBridge {
    private var pendingUri: String? = null
    var onDeepLinkCallback: ((String) -> Unit)? = null

    fun handleOpenUrlFromSwift(rawUrl: String) {
        val cleaned = rawUrl.trim()
        if (!isAuthCallbackDeepLink(cleaned)) return
        val cb = onDeepLinkCallback
        if (cb != null) {
            cb(cleaned)
        } else {
            pendingUri = cleaned
        }
    }

    fun consumePending(): String? {
        val current = pendingUri
        pendingUri = null
        return current
    }
}

private class BackHandlerEntry(
    val id: Long,
    var isEnabled: Boolean,
    var onBack: () -> Unit
)

object AppleBackHandlerBridge {
    var isEnabled: Boolean = false
    var onBackAction: (() -> Unit)? = null
    var hasGlobalModalOrDialog: Boolean = false
    var hasGlobalDrawer: Boolean = false

    private var nextId: Long = 1L
    private val entries = mutableListOf<BackHandlerEntry>()

    fun registerHandler(isEnabled: Boolean, onBack: () -> Unit): Long {
        val id = nextId++
        entries.add(BackHandlerEntry(id = id, isEnabled = isEnabled, onBack = onBack))
        return id
    }

    fun updateHandler(id: Long, isEnabled: Boolean, onBack: () -> Unit) {
        val entry = entries.firstOrNull { it.id == id } ?: return
        entry.isEnabled = isEnabled
        entry.onBack = onBack
    }

    fun unregisterHandler(id: Long) {
        entries.removeAll { it.id == id }
    }

    private fun rootEntry(): BackHandlerEntry? = entries.firstOrNull()

    private fun topNestedEnabledEntry(): BackHandlerEntry? {
        if (entries.size <= 1) return null
        for (i in entries.lastIndex downTo 1) {
            val candidate = entries[i]
            if (candidate.isEnabled) return candidate
        }
        return null
    }

    fun hasNestedEnabledHandler(): Boolean = topNestedEnabledEntry() != null

    fun hasOverlayBackTarget(): Boolean =
        hasGlobalModalOrDialog || hasGlobalDrawer || hasNestedEnabledHandler()

    fun shouldHandleEdgeBackFromSwift(): Boolean {
        if (hasOverlayBackTarget()) return true
        // When native Apple chrome hosts IosNavigationStackHost, normal route back is handled
        // interactively in Compose so UIKit/SwiftUI does not double-pop (#13, #50).
        if (usesNativeAppleChrome) return false
        return isEnabled || entries.any { it.isEnabled }
    }

    fun triggerOverlayBackFromSwift(): Boolean {
        // Priority matches Android dismissal order (#50):
        // 1. Global rate sheet, course modal, article modal, global dialogs.
        if (hasGlobalModalOrDialog) {
            val root = rootEntry()
            if (root != null && root.isEnabled) {
                root.onBack()
                return true
            }
        }
        // 2. Local screen AlertDialogs (Android ComponentDialog intercepts Back before Activity).
        val nested = topNestedEnabledEntry()
        if (nested != null) {
            nested.onBack()
            return true
        }
        // 3. Drawer.
        if (hasGlobalDrawer) {
            val root = rootEntry()
            if (root != null && root.isEnabled) {
                root.onBack()
                return true
            }
        }
        return false
    }

    fun handleEdgeBackFromSwift(): Boolean {
        if (hasOverlayBackTarget()) {
            return triggerOverlayBackFromSwift()
        }
        if (usesNativeAppleChrome) {
            return false
        }
        return triggerBackFromSwift()
    }

    fun triggerBackFromSwift(): Boolean {
        if (entries.isNotEmpty()) {
            if (hasGlobalModalOrDialog) {
                val root = rootEntry()
                if (root != null && root.isEnabled) {
                    root.onBack()
                    return true
                }
            }
            val nested = topNestedEnabledEntry()
            if (nested != null) {
                nested.onBack()
                return true
            }
            val root = rootEntry()
            if (root != null && root.isEnabled) {
                root.onBack()
                return true
            }
        }
        if (!isEnabled) return false
        val action = onBackAction ?: return false
        action()
        return true
    }
}

private val SKILLCIRCLE_DEFAULT_KEYS = setOf(
    "sb_auth_session_v1",
    "sb_logged_in",
    "sb_user_id",
    "sb_cached_profile_v1",
    "sb_cached_public_catalog_v1",
    "logged_in",
    "cached_uid",
    "cached_profile_json",
    "cached_public_catalog_v1",
    "pending_signup_username",
    "pending_auth_email",
    "remember_pw",
    "remembered_email",
    "notifications_enabled",
    "supabase_url",
    "supabase_anon_key"
)

private fun isSkillCircleDefaultsKey(key: String): Boolean =
    key in SKILLCIRCLE_DEFAULT_KEYS ||
        isUserScopedStorageKey(key) ||
        key.startsWith("sb_") ||
        key.startsWith("skillcircle_") ||
        key.startsWith("cached_username_") ||
        key.startsWith("weekly_")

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
        // Remove only SkillCircle-owned keys instead of wiping the entire NSUserDefaults domain (#46).
        val allKeys = defaults.dictionaryRepresentation().keys.mapNotNull { it as? String }
        allKeys.filter { key ->
            isSkillCircleDefaultsKey(key)
        }.forEach { key ->
            defaults.removeObjectForKey(key)
        }
        defaults.synchronize()
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnBack by rememberUpdatedState(onBack)
    val handlerIdHolder = remember { LongArray(1) }
    DisposableEffect(Unit) {
        val id = AppleBackHandlerBridge.registerHandler(
            isEnabled = currentEnabled,
            onBack = { currentOnBack() }
        )
        handlerIdHolder[0] = id
        onDispose {
            handlerIdHolder[0] = 0L
            AppleBackHandlerBridge.unregisterHandler(id)
        }
    }
    SideEffect {
        val id = handlerIdHolder[0]
        if (id != 0L) {
            AppleBackHandlerBridge.updateHandler(
                id = id,
                isEnabled = currentEnabled,
                onBack = { currentOnBack() }
            )
        }
    }
}

actual fun syncBackOverlayState(hasModalOrDialog: Boolean, hasDrawer: Boolean) {
    AppleBackHandlerBridge.hasGlobalModalOrDialog = hasModalOrDialog
    AppleBackHandlerBridge.hasGlobalDrawer = hasDrawer
}

actual fun hasNestedOverlayBackHandler(): Boolean =
    AppleBackHandlerBridge.hasNestedEnabledHandler()

private var activePickerDelegate: IosPHPickerDelegate? = null
private var currentPickRequestId: Long = 0L

private class IosPHPickerDelegate(
    private val requestId: Long,
    private val onResult: (ImageBitmap?, ByteArray?, String) -> Unit,
    private val onError: (String) -> Unit,
    private val onFinished: (IosPHPickerDelegate) -> Unit
) : NSObject(), PHPickerViewControllerDelegateProtocol, UIAdaptivePresentationControllerDelegateProtocol {
    private var finished = false

    private fun finish() {
        if (finished) return
        finished = true
        onFinished(this)
    }

    private fun dismissAndFinish(picker: PHPickerViewController, afterDismiss: (() -> Unit)? = null) {
        if (picker.presentingViewController == null) {
            finish()
            afterDismiss?.invoke()
            return
        }
        picker.dismissViewControllerAnimated(true) {
            finish()
            afterDismiss?.invoke()
        }
    }

    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        if (finished) return
        val result = didFinishPicking.firstOrNull() as? PHPickerResult
        if (result == null) {
            // User cancelled picker: clear delegate cleanly and leave previous photo unchanged (#49).
            dismissAndFinish(picker)
            return
        }
        val provider = result.itemProvider
        val typeId = "public.image"
        if (!provider.hasItemConformingToTypeIdentifier(typeId)) {
            dismissAndFinish(picker) {
                if (requestId == currentPickRequestId) {
                    onError("Selected item is not a supported image.")
                }
            }
            return
        }
        // Start loading before dismissing so itemProvider stays retained, then dismiss immediately
        // so the UI remains responsive and activePickerDelegate is cleared right away (#49).
        val capturedRequestId = requestId
        val capturedOnResult = onResult
        val capturedOnError = onError
        provider.loadDataRepresentationForTypeIdentifier(typeId) { data, error ->
            dispatch_async(dispatch_get_main_queue()) {
                if (capturedRequestId != currentPickRequestId) return@dispatch_async
                val uiImage = if (data != null && error == null) UIImage(data = data) else null
                val bytes = uiImage?.toJpegBytes()
                val validationError = bytes?.let { validateAvatarUploadBytes(it) }
                val bitmap = if (bytes != null && validationError == null) {
                    runCatching { SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap() }.getOrNull()
                } else {
                    null
                }
                when {
                    error != null -> capturedOnError("Could not load the selected photo. Please try another.")
                    bytes == null -> capturedOnError("Selected file could not be read as an image.")
                    validationError != null -> capturedOnError(validationError)
                    bitmap == null -> capturedOnError("Selected file could not be decoded as an image.")
                    else -> capturedOnResult(bitmap, bytes, "avatar.jpg")
                }
            }
        }
        dismissAndFinish(picker)
    }

    override fun presentationControllerDidDismiss(presentationController: UIPresentationController) {
        // User interactively swiped the sheet down to cancel (#49).
        finish()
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

private fun findTopViewController(): UIViewController? {
    val app = UIApplication.sharedApplication
    val scenes = app.connectedScenes.mapNotNull { it as? UIWindowScene }
    val activeScene = scenes.firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
        ?: scenes.firstOrNull { it.activationState == UISceneActivationStateForegroundInactive }
        ?: scenes.firstOrNull()
    val sceneWindows = activeScene?.windows?.mapNotNull { it as? UIWindow }.orEmpty()
    val fallbackWindows = if (sceneWindows.isEmpty()) {
        app.windows.mapNotNull { it as? UIWindow }
    } else {
        sceneWindows
    }
    val window = fallbackWindows.firstOrNull { it.isKeyWindow() } ?: fallbackWindows.firstOrNull()
    var controller: UIViewController? = window?.rootViewController ?: return null
    while (true) {
        val presented = controller?.presentedViewController ?: break
        if (presented.isBeingDismissed()) break
        controller = presented
    }
    return controller
}

private fun presentIosPhotoPicker(
    topController: UIViewController?,
    animated: Boolean = true,
    onImagePicked: (ImageBitmap?, ByteArray?, String) -> Unit,
    onError: (String) -> Unit
): Boolean {
    if (topController == null) {
        onError("Unable to open the photo picker right now. Please try again.")
        return false
    }
    if (topController is PHPickerViewController || topController.isBeingPresented()) {
        return false
    }
    if (topController.presentedViewController?.isBeingDismissed() == true) {
        onError("Please wait a moment and try opening the photo picker again.")
        return false
    }
    // PHPickerViewController runs out-of-process without requiring photo library permission
    // (including when access is not determined, limited, or denied), sharing only the selected image (#49).
    if (activePickerDelegate != null) {
        // Recover cleanly if a previous picker was dismissed externally without firing a callback.
        activePickerDelegate = null
    }
    val requestId = ++currentPickRequestId
    val config = PHPickerConfiguration().apply {
        selectionLimit = 1
        filter = PHPickerFilter.imagesFilter()
    }
    val picker = PHPickerViewController(configuration = config)
    val delegate = IosPHPickerDelegate(
        requestId = requestId,
        onResult = onImagePicked,
        onError = onError,
        onFinished = { finishedDelegate ->
            if (activePickerDelegate === finishedDelegate) {
                activePickerDelegate = null
            }
        }
    )
    activePickerDelegate = delegate
    picker.delegate = delegate
    picker.presentationController?.delegate = delegate
    topController.presentViewController(picker, animated = animated, completion = null)
    return true
}

object ApplePhotoPickerBridge {
    val hasActiveDelegate: Boolean
        get() = activePickerDelegate != null

    fun presentFromSwift(
        presenter: UIViewController?,
        animated: Boolean,
        onError: (String) -> Unit
    ): Boolean = presentIosPhotoPicker(
        topController = presenter,
        animated = animated,
        onImagePicked = { _, _, _ -> },
        onError = onError
    )
}

@Composable
actual fun rememberPhotoPicker(
    onImagePicked: (ImageBitmap?, ByteArray?, String) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    val currentOnImagePicked by rememberUpdatedState(onImagePicked)
    val currentOnError by rememberUpdatedState(onError)
    return remember {
        launch@{
            presentIosPhotoPicker(
                topController = findTopViewController(),
                animated = true,
                onImagePicked = { bmp, rawBytes, tag ->
                    currentOnImagePicked(bmp, rawBytes, tag)
                },
                onError = { message ->
                    currentOnError(message)
                }
            )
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
    swapTab: String?,
    openTimetable: Boolean
) {
    AppleNotificationBridge.onShowNotification?.invoke(id, title, body, threadId, swapTab)
}

actual fun hasSystemNotificationPermission(): Boolean = true

actual fun openSystemNotificationSettings(): Boolean = false

actual fun bindNotificationPermissionCallback(onChanged: (Boolean) -> Unit) = Unit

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

actual fun consumePendingNotificationTimetable(): Boolean = false

actual fun bindNotificationCallbacks(
    onOpenThread: (String) -> Unit,
    onForegroundChanged: (Boolean) -> Unit,
    onOpenSwap: (String) -> Unit,
    onOpenTimetable: () -> Unit
) {
    AppleNotificationBridge.onOpenThreadCallback = onOpenThread
    AppleNotificationBridge.onForegroundChangedCallback = onForegroundChanged
    AppleNotificationBridge.onOpenSwapCallback = onOpenSwap
}

actual fun pushTokenPlatformName(): String = "ios"

actual fun bindPushTokenCallback(onToken: (String) -> Unit) {
    AppleNotificationBridge.onDeviceTokenReceived = onToken
}

actual fun currentPushToken(): String? = AppleNotificationBridge.currentDeviceToken()

actual fun refreshPushToken() = Unit

actual fun openExternalUrl(url: String): Boolean {
    val cleanUrl = url.trim()
    if (!isAllowedExternalWebUrl(cleanUrl)) return false
    val nsUrl = NSURL.URLWithString(cleanUrl) ?: return false
    return runCatching {
        if (!UIApplication.sharedApplication.canOpenURL(nsUrl)) return false
        UIApplication.sharedApplication.openURL(nsUrl, options = emptyMap<Any?, Any>(), completionHandler = null)
        true
    }.getOrDefault(false)
}

actual fun saveSecureToken(key: String, value: String) {
    if (value.isBlank()) {
        removeSecureToken(key)
        return
    }
    val saver = AppleKeychainBridge.onSave
    if (saver != null) {
        saver(key, value)
    }
    // Never fall back to plaintext NSUserDefaults for session tokens; clear any legacy copy (#46).
    NSUserDefaults.standardUserDefaults.removeObjectForKey(key)
    NSUserDefaults.standardUserDefaults.synchronize()
}

actual fun loadSecureToken(key: String): String? {
    val loader = AppleKeychainBridge.onLoad ?: return null
    val defaults = NSUserDefaults.standardUserDefaults
    val fromKeychain = loader(key)
    if (!fromKeychain.isNullOrBlank()) {
        // Remove any stale plaintext copy remaining in NSUserDefaults once Keychain holds the token (#46).
        if (defaults.objectForKey(key) != null) {
            defaults.removeObjectForKey(key)
            defaults.synchronize()
        }
        return fromKeychain
    }
    if (defaults.objectForKey(key) == null) return null
    // One-time migration from NSUserDefaults to Keychain (#46).
    val legacy = defaults.stringForKey(key)
    if (legacy.isNullOrBlank()) {
        defaults.removeObjectForKey(key)
        defaults.synchronize()
        return null
    }
    val saver = AppleKeychainBridge.onSave ?: return null
    saver(key, legacy)
    // Only delete the legacy defaults entry after confirming Keychain persisted the migrated value.
    return if (loader(key) == legacy) {
        defaults.removeObjectForKey(key)
        defaults.synchronize()
        legacy
    } else {
        null
    }
}

actual fun removeSecureToken(key: String) {
    AppleKeychainBridge.onDelete?.invoke(key)
    NSUserDefaults.standardUserDefaults.removeObjectForKey(key)
    NSUserDefaults.standardUserDefaults.synchronize()
}

actual fun currentTimeMinutesOfDay(): Int {
    val cal = NSCalendar.currentCalendar
    val comps = cal.components(NSCalendarUnitHour or NSCalendarUnitMinute, fromDate = NSDate())
    return comps.hour.toInt() * 60 + comps.minute.toInt()
}

actual fun currentTimezoneLabel(): String = NSTimeZone.localTimeZone.name

actual fun localDateTimeToEpochMillis(date: CalendarDate, hour: Int, minute: Int): Long {
    val cal = NSCalendar.currentCalendar
    val comps = NSDateComponents().apply {
        year = date.year.toLong()
        month = date.month.toLong()
        day = date.dayOfMonth.toLong()
        this.hour = hour.coerceIn(0, 23).toLong()
        this.minute = minute.coerceIn(0, 59).toLong()
        second = 0L
    }
    val nsDate = cal.dateFromComponents(comps) ?: NSDate()
    return (nsDate.timeIntervalSince1970 * 1000.0).toLong()
}

actual fun epochMillisToLocalDateTime(epochMillis: Long): Pair<CalendarDate, Int> {
    val cal = NSCalendar.currentCalendar
    val nsDate = NSDate.dateWithTimeIntervalSince1970(epochMillis.toDouble() / 1000.0)
    val comps = cal.components(
        NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay or NSCalendarUnitHour or NSCalendarUnitMinute,
        fromDate = nsDate
    )
    val date = CalendarDate(
        year = comps.year.toInt(),
        month = comps.month.toInt(),
        dayOfMonth = comps.day.toInt()
    )
    val minutesOfDay = comps.hour.toInt() * 60 + comps.minute.toInt()
    return date to minutesOfDay
}

actual fun bindAuthDeepLinkCallback(onDeepLink: (String) -> Unit) {
    AppleAuthLinkBridge.onDeepLinkCallback = onDeepLink
}

actual fun consumePendingAuthDeepLink(): String? = AppleAuthLinkBridge.consumePending()

actual fun scheduleLocalClassReminder(
    id: String,
    title: String,
    body: String,
    triggerAtEpochMs: Long
) {
    AppleNotificationBridge.onScheduleReminder?.invoke(id, title, body, triggerAtEpochMs)
}

actual fun cancelLocalClassReminder(id: String) {
    AppleNotificationBridge.onCancelReminder?.invoke(id)
}
