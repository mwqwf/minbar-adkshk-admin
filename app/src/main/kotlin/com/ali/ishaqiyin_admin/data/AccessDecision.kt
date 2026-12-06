package com.ali.ishaqiyin_admin.data

/**
 * قرار الجلسة — منطقٌ صرف بلا أندرويد (قابل للاختبار الوحدويّ).
 *
 * القاعدة (أمر المالك): الجلسة المحفوظة ([AdminSession]) لا تضيع إلا بضغط المشرف
 * «تسجيل الخروج» صراحةً. فخطأ شبكيّ أو ردّ 401/403 عابر أثناء إعادة التحقق
 * في الخلفية لا يُسقط من كان داخل اللوحة ولا يعرض له شاشة دخول أو خطأ.
 */
object AccessDecision {
    private fun AccessState?.isPrivileged() =
        this == AccessState.Owner || this == AccessState.Supervisor

    /**
     * الحالة الابتدائية من الجلسة المحفوظة: من عنده جلسة بدور معروف يدخل اللوحة
     * فوراً ويُعاد التحقق في الخلفية. `null` = لا جلسة معروفة ⇒ تحقّق أوّل بدوّار.
     */
    fun initial(sessionActive: Boolean, role: String): AccessState? {
        if (!sessionActive) return null
        return when (role) {
            "owner" -> AccessState.Owner
            "supervisor", "admin" -> AccessState.Supervisor
            else -> null
        }
    }

    /** نتيجة تحقّقٍ ناجحة: `NeedsOwnerCode` العابر لا يُسقط مشرفاً داخل اللوحة. */
    fun afterResolved(previous: AccessState?, resolved: AccessState): AccessState =
        if (previous != null && previous.isPrivileged() && resolved == AccessState.NeedsOwnerCode) previous else resolved

    data class Failure(val access: AccessState, val error: String?)

    /** فشل التحقّق (شبكة/مهلة): من في اللوحة يبقى فيها بلا رسالة، وغيره يرى الخطأ. */
    fun afterFailure(previous: AccessState?, message: String): Failure =
        if (previous != null && previous.isPrivileged()) {
            Failure(previous, null)
        } else {
            Failure(previous ?: AccessState.SignedOut, message)
        }

    /** هل يُظهَر دوّار الشاشة الكاملة؟ فقط قبل أوّل نجاح. */
    fun showFullLoader(previous: AccessState?): Boolean = !previous.isPrivileged()
}
