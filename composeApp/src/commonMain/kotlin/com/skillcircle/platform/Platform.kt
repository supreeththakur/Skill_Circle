package com.skillcircle.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import com.skillcircle.model.CalendarDate

expect object AppStorage {
    fun getString(key: String, default: String = ""): String
    fun putString(key: String, value: String)
    fun getBoolean(key: String, default: Boolean = false): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun getInt(key: String, default: Int = 0): Int
    fun putInt(key: String, value: Int)
    fun clearAll()
}

@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)

@Composable
expect fun rememberPhotoPicker(
    onImagePicked: (ImageBitmap?, ByteArray?, String) -> Unit,
    onError: (String) -> Unit = {}
): () -> Unit

expect fun currentTimestampLabel(): String

expect fun currentEpochMillis(): Long

expect fun currentLocalDate(): CalendarDate

expect fun currentSundayWindowBoundsMs(): Pair<Long, Long>

expect val usesNativeAppleChrome: Boolean

expect fun syncAppleChrome(
    showTabBar: Boolean,
    isAdminBar: Boolean,
    selectedTabIndex: Int,
    hasUnreadMessages: Boolean,
    hasPendingSwaps: Boolean,
    toastMessage: String?
)

expect fun bindNativeAppleTabCallbacks(
    onSelectUserTab: (Int) -> Unit,
    onSelectAdminTab: (Int) -> Unit
)

expect fun triggerSelectionHaptic()

expect fun requestNotificationPermission()

expect fun showSystemNotification(
    id: String,
    title: String,
    body: String,
    threadId: String? = null,
    swapTab: String? = null
)

expect fun cancelSystemNotificationForThread(threadId: String)

expect fun cancelSystemNotificationForSwaps()

expect fun updateAppBadgeCount(count: Int)

expect fun isAppInForeground(): Boolean

expect fun consumePendingNotificationThreadId(): String?

expect fun consumePendingNotificationSwapTab(): String?

expect fun bindNotificationCallbacks(
    onOpenThread: (String) -> Unit,
    onForegroundChanged: (Boolean) -> Unit,
    onOpenSwap: (String) -> Unit = {}
)
