package com.skillcircle.app

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.skillcircle.model.AppLinks
import com.skillcircle.platform.AndroidAuthLinkBridge
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies Android manifest intent filter resolution and [AndroidAuthLinkBridge]
 * routing for Supabase email confirmation and password reset return links (#44).
 */
@RunWith(AndroidJUnit4::class)
class AuthDeepLinkAndroidTest {

    @Before
    fun setUp() {
        AndroidAuthLinkBridge.onDeepLinkCallback = null
        AndroidAuthLinkBridge.consumePending()
    }

    @After
    fun tearDown() {
        AndroidAuthLinkBridge.onDeepLinkCallback = null
        AndroidAuthLinkBridge.consumePending()
    }

    private fun resolvesToMainActivity(rawUri: String): Boolean {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUri)).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            addCategory(Intent.CATEGORY_BROWSABLE)
            setPackage(context.packageName)
        }
        val matches = context.packageManager.queryIntentActivities(
            intent,
            PackageManager.MATCH_DEFAULT_ONLY
        )
        return matches.any { it.activityInfo.name == MainActivity::class.java.name }
    }

    @Test
    fun manifestIntentFilter_resolvesSupabaseAuthCallbackLinksToMainActivity() {
        assertTrue(resolvesToMainActivity(AppLinks.AUTH_REDIRECT_URL))
        assertTrue(resolvesToMainActivity("skillcircle://auth/callback?type=recovery&code=pkce_abc"))
        assertTrue(resolvesToMainActivity("skillcircle://auth/callback#type=signup&access_token=at&refresh_token=rt"))
        assertTrue(resolvesToMainActivity("skillcircle://auth/callback?error=access_denied&error_code=otp_expired"))
        assertTrue(resolvesToMainActivity("skillcircle://auth/callback/"))
    }

    @Test
    fun manifestIntentFilter_rejectsUnrelatedOrMalformedLinks() {
        assertFalse(resolvesToMainActivity("skillcircle://other/callback"))
        assertFalse(resolvesToMainActivity("skillcircle://auth/callbackevil"))
        assertFalse(resolvesToMainActivity("https://evil.example/auth/callback"))
    }

    @Test
    fun authLinkBridge_buffersColdStartAndIgnoresNonCallbackUrls() {
        val recovery = "skillcircle://auth/callback#type=recovery&access_token=at1&refresh_token=rt1"
        AndroidAuthLinkBridge.handleIncomingUri("https://evil.example/auth/callback?code=bad")
        assertNull(AndroidAuthLinkBridge.consumePending())

        AndroidAuthLinkBridge.handleIncomingUri(recovery)
        assertEquals(recovery, AndroidAuthLinkBridge.consumePending())
        assertNull(AndroidAuthLinkBridge.consumePending())
    }

    @Test
    fun authLinkBridge_deliversWarmStartCallbackImmediately() {
        val received = mutableListOf<String>()
        AndroidAuthLinkBridge.onDeepLinkCallback = { received.add(it) }

        val expired = "skillcircle://auth/callback?error=access_denied&error_code=otp_expired"
        AndroidAuthLinkBridge.handleIncomingUri("skillcircle://other/path")
        AndroidAuthLinkBridge.handleIncomingUri(expired)

        assertEquals(listOf(expired), received)
        assertNull(AndroidAuthLinkBridge.consumePending())
    }
}
