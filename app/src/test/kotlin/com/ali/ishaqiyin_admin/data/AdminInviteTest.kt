package com.ali.ishaqiyin_admin.data

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class AdminInviteTest {
    private val email = "invited@example.com"
    private fun account() = GoogleIdTokenCredential.Builder()
        .setId(email).setIdToken("identity-for-this-test").build()

    @Before fun init() {
        AdminSession.init(ApplicationProvider.getApplicationContext<Application>())
        AdminSession.clear()
    }

    @Test fun sendsGoogleIdentityAndStoresOnlyTheInvitedAccount() = runTest {
        val result = AdminSession.redeemCode("abcd1234", account()) { path, payload, authorization ->
            assertEquals("/access/redeem", path)
            assertEquals("ABCD1234", payload.getString("code"))
            assertEquals("Bearer identity-for-this-test", authorization)
            JSONObject().put("who", email).put("role", "supervisor").put("token", "local-session")
        }
        assertNull(result)
        assertEquals(email, AdminSession.email)
        assertEquals("local-session", AdminSession.token)
    }

    @Test fun rejectsAResponseForADifferentAccount() = runTest {
        val result = AdminSession.redeemCode("abcd1234", account()) { _, _, _ ->
            JSONObject().put("who", "other@example.com").put("role", "owner").put("token", "other-session")
        }
        assertNotNull(result)
        assertFalse(AdminSession.isActive)
    }
}
