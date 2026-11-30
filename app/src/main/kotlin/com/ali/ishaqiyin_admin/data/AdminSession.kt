package com.ali.ishaqiyin_admin.data

import android.content.Context
import android.os.Build
import android.util.Log
import com.ali.ishaqiyin_admin.core.MinbarAdminApi
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.security.MessageDigest

/**
 * 🔑 «جلسة منبر» (2026-09-12) — هوية اللوحة الدائمة بلا Firebase.
 *
 * الخادم (`minbar-api`) يُصدر رمز جلسة طويل العمر مقابل رمز Firebase أو Google
 * الحالي (`POST /admin/session/exchange`) ويخزّنه مجزّأً. هنا يُحفظ الرمز في
 * تفضيلات خاصّة بالتطبيق (كما يحفظ Firebase رمز تجديده تماماً) ويُرسل `Bearer`
 * في كل نداء إداري.
 *
 * **شرط المالك**: لا يخرج أي مشرف من حسابه. لذلك الانتقال صامت: أوّل إقلاع بعد
 * التحديث يجد جلسة Firebase القائمة فيبدّلها بجلسة منبر خلف الكواليس، ولا تُعرض
 * شاشة دخول إلا لجهاز جديد لم يدخل قطّ.
 */
object AdminSession {
    private const val TAG = "AdminSession"
    private const val FILE = "minbar_admin_session"
    private const val KEY_TOKEN = "token"
    private const val KEY_EMAIL = "email"
    private const val KEY_NAME = "name"
    private const val KEY_PHOTO = "photo"
    private const val KEY_ROLE = "role"

    private lateinit var appContext: Context
    private val prefs get() = appContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** يتغيّر عند كل حفظ/مسح — تراقبه بوّابة الدخول لتعيد التحقق. */
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> get() = _version

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    val token: String? get() = prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }
    val email: String get() = prefs.getString(KEY_EMAIL, "").orEmpty()
    val displayName: String get() = prefs.getString(KEY_NAME, "").orEmpty()
    val photoUrl: String get() = prefs.getString(KEY_PHOTO, "").orEmpty()
    val role: String get() = prefs.getString(KEY_ROLE, "").orEmpty()
    val isActive: Boolean get() = token != null && email.isNotBlank()

    /** يُعزل المخزن المحلي للمرفقات بحسب صاحب الجلسة، دون وضع بريده في أسماء الملفات. */
    internal fun accountKey(): String {
        val account = AuthService.currentUser?.email.orEmpty().trim().lowercase()
        if (account.isEmpty()) return ""
        return MessageDigest.getInstance("SHA-256").digest(account.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private fun save(token: String, email: String, role: String, name: String, photo: String) {
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_EMAIL, email.trim().lowercase())
            .putString(KEY_ROLE, role)
            .putString(KEY_NAME, name)
            .putString(KEY_PHOTO, photo)
            .apply()
        _version.value++
    }

    fun clear() {
        if (!isActive) return
        prefs.edit().clear().apply()
        _version.value++
    }

    private fun deviceLabel(): String = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(80)

    /**
     * يبدّل رمز هوية (Firebase أو Google ID) برمز جلسة. يعيد `true` عند النجاح.
     * 401 يعني أن البريد ليس في قائمة المشرفين — ليس عطباً، فيُترك مسار رمز
     * الاعتماد يعمل كما هو.
     */
    suspend fun exchange(identityBearer: String, name: String = "", photo: String = ""): Boolean {
        return try {
            val res = MinbarAdminApi.post(
                "/admin/session/exchange",
                JSONObject().put("device", deviceLabel()),
                bearerOverride = "Bearer $identityBearer",
            )
            val tok = res.optString("token")
            val who = res.optString("who")
            if (tok.isBlank() || !who.contains("@")) return false
            save(tok, who, res.optString("role"), name, photo)
            Log.i(TAG, "session issued for ${who.substringBefore('@')}")
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: MinbarAdminApi.ApiException) {
            Log.d(TAG, "exchange refused: ${e.code}")
            false
        } catch (e: Exception) {
            Log.d(TAG, "exchange failed: $e")
            false
        }
    }

    /** يُستبدل رمز الدعوة أو الربط بعد إثبات حساب Google الذي مُنح الرمز. */
    internal suspend fun redeemCode(
        rawCode: String,
        account: GoogleIdTokenCredential,
        post: suspend (String, JSONObject, String) -> JSONObject = { path, payload, authorization ->
            MinbarAdminApi.post(path, payload, bearerOverride = authorization)
        },
    ): String? {
        val code = rawCode.uppercase().filter { it.isLetterOrDigit() }
        if (code.length != 8) return "الرمز ثماني خانات."
        return try {
            val res = post(
                "/access/redeem",
                JSONObject().put("code", code).put("device", deviceLabel()),
                "Bearer ${account.idToken}",
            )
            val tok = res.optString("token")
            val who = res.optString("who")
            if (tok.isBlank() || !who.contains("@")) return "ردّ الخادم ناقص — أعد المحاولة."
            if (!who.trim().equals(account.id.trim(), ignoreCase = true)) {
                return "لا يطابق حساب Google الحساب المدعو."
            }
            save(
                tok, who, res.optString("role"), account.displayName.orEmpty(),
                account.profilePictureUri?.toString().orEmpty(),
            )
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: MinbarAdminApi.ApiException) {
            when (e.code) {
                400 -> "تحقّق من الرمز ومن اختيار حساب Google المدعو."
                401 -> "أعِد تسجيل الدخول بحساب Google المدعو."
                429 -> "محاولات كثيرة — انتظر عشر دقائق."
                else -> e.message ?: "تعذّر الدخول بالرمز."
            }
        } catch (e: Exception) {
            "تعذّر الاتصال — تحقّق من الشبكة ثم أعد المحاولة."
        }
    }

    /**
     * يُبطل الجلسة على الخادم (أفضل جهد) ثم يمسحها محلياً.
     * ⚠️ بمهلة قصيرة: على شبكة ضعيفة كان النداء ينتظر مهلتي الاتصال والقراءة
     * (حتى 75 ثانية) فيبدو زرّ «تسجيل الخروج» معطّلاً. المسح المحلّيّ يقع دائماً.
     */
    suspend fun signOut() {
        val tok = token
        if (tok != null) {
            // النداء الشبكيّ حاجبٌ لا يقبل الإلغاء، و`withContext` ينتظر انتهاءه —
            // فيُطلق في نطاقٍ مستقلّ ويُنتظر بمهلة، ويكمل وحده إن تأخّر (رمزه
            // التُقط قبل المسح).
            val revoke = backgroundScope.launch { runCatching { MinbarAdminApi.delete("/admin/session") } }
            withTimeoutOrNull(SIGN_OUT_TIMEOUT_MS) { revoke.join() }
        }
        clear()
    }

    private const val SIGN_OUT_TIMEOUT_MS = 6_000L
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}
