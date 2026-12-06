package com.ali.ishaqiyin_admin

import com.ali.ishaqiyin_admin.data.AccessDecision
import com.ali.ishaqiyin_admin.data.AccessState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** منطق قرار الجلسة: لا يُسقط خطأٌ عابر مشرفاً داخل اللوحة. */
class AccessDecisionTest {
    @Test
    fun `الجلسة المحفوظة بدور معروف تدخل اللوحة فوراً`() {
        assertEquals(AccessState.Owner, AccessDecision.initial(true, "owner"))
        assertEquals(AccessState.Supervisor, AccessDecision.initial(true, "supervisor"))
        assertEquals(AccessState.Supervisor, AccessDecision.initial(true, "admin"))
    }

    @Test
    fun `لا جلسة أو دور مجهول يعني تحققاً أوّل`() {
        assertNull(AccessDecision.initial(false, "owner"))
        assertNull(AccessDecision.initial(true, ""))
        assertNull(AccessDecision.initial(true, "blocked"))
    }

    @Test
    fun `401 أو 403 عابر لا يعرض شاشة الدخول لمن في اللوحة`() {
        assertEquals(
            AccessState.Supervisor,
            AccessDecision.afterResolved(AccessState.Supervisor, AccessState.NeedsOwnerCode),
        )
        assertEquals(
            AccessState.Owner,
            AccessDecision.afterResolved(AccessState.Owner, AccessState.NeedsOwnerCode),
        )
    }

    @Test
    fun `الخروج الصريح والحظر يُقبلان`() {
        assertEquals(AccessState.SignedOut, AccessDecision.afterResolved(AccessState.Owner, AccessState.SignedOut))
        assertEquals(AccessState.Blocked, AccessDecision.afterResolved(AccessState.Supervisor, AccessState.Blocked))
    }

    @Test
    fun `مرشّح جديد يرى شاشة رمز الاعتماد`() {
        assertEquals(AccessState.NeedsOwnerCode, AccessDecision.afterResolved(null, AccessState.NeedsOwnerCode))
        assertEquals(
            AccessState.NeedsOwnerCode,
            AccessDecision.afterResolved(AccessState.SignedOut, AccessState.NeedsOwnerCode),
        )
    }

    @Test
    fun `فشل الشبكة لا يمسّ من في اللوحة`() {
        val f = AccessDecision.afterFailure(AccessState.Owner, "خطأ")
        assertEquals(AccessState.Owner, f.access)
        assertNull(f.error)
    }

    @Test
    fun `فشل الشبكة عند الإقلاع الأوّل يُظهر الخطأ`() {
        val f = AccessDecision.afterFailure(null, "خطأ")
        assertEquals(AccessState.SignedOut, f.access)
        assertEquals("خطأ", f.error)
    }

    @Test
    fun `الدوّار الكامل قبل أوّل نجاح فقط`() {
        assertTrue(AccessDecision.showFullLoader(null))
        assertTrue(AccessDecision.showFullLoader(AccessState.SignedOut))
        assertFalse(AccessDecision.showFullLoader(AccessState.Owner))
        assertFalse(AccessDecision.showFullLoader(AccessState.Supervisor))
    }
}
