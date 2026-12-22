package com.example.core

import android.content.Context
import android.os.Build
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.localAccountDataStore by preferencesDataStore(name = "hamrahkar_local_account")

data class LocalAccountState(
    val username: String = "",
    val displayName: String = "",
    val phone: String = "",
    val credentialsConfigured: Boolean = false,
    val requireSetupNextLaunch: Boolean = true,
    val launchCount: Int = 0,
    val failedAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L,
    val loaded: Boolean = false,
) {
    /**
     * Mandatory setup triggers automatically starting from the 2nd launch when enabled
     * and credentials have not yet been configured, so the first launch opens immediately.
     */
    val mustSetupNow: Boolean
        get() = loaded && !credentialsConfigured && requireSetupNextLaunch && launchCount >= 2
}

sealed interface LocalAuthResult {
    data object Success : LocalAuthResult
    data class Error(val message: String) : LocalAuthResult
}

class LocalAccountManager(private val context: Context) {

    private object Keys {
        val USERNAME = stringPreferencesKey("username")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val PHONE = stringPreferencesKey("phone")
        val PASSWORD_HASH = stringPreferencesKey("password_hash")
        val PASSWORD_SALT = stringPreferencesKey("password_salt")
        val CONFIGURED = booleanPreferencesKey("credentials_configured")
        val REQUIRE_SETUP = booleanPreferencesKey("require_setup_next_launch")
        val LAUNCH_COUNT = intPreferencesKey("launch_count")
        val FAILED_ATTEMPTS = intPreferencesKey("failed_attempts")
        val LOCKOUT_UNTIL = longPreferencesKey("lockout_until_millis")
    }

    val state: Flow<LocalAccountState> = context.localAccountDataStore.data.map { prefs ->
        LocalAccountState(
            username = prefs[Keys.USERNAME].orEmpty(),
            displayName = prefs[Keys.DISPLAY_NAME].orEmpty(),
            phone = prefs[Keys.PHONE].orEmpty(),
            credentialsConfigured = prefs[Keys.CONFIGURED] ?: false,
            requireSetupNextLaunch = prefs[Keys.REQUIRE_SETUP] ?: true,
            launchCount = prefs[Keys.LAUNCH_COUNT] ?: 0,
            failedAttempts = prefs[Keys.FAILED_ATTEMPTS] ?: 0,
            lockoutUntilMillis = prefs[Keys.LOCKOUT_UNTIL] ?: 0L,
            loaded = true,
        )
    }

    suspend fun recordAppLaunch() {
        context.localAccountDataStore.edit { prefs ->
            val current = prefs[Keys.LAUNCH_COUNT] ?: 0
            prefs[Keys.LAUNCH_COUNT] = current + 1
        }
    }

    suspend fun setRequireSetupNextLaunch(required: Boolean) {
        context.localAccountDataStore.edit { prefs ->
            prefs[Keys.REQUIRE_SETUP] = required
        }
    }

    suspend fun configureOrUpdateAccount(
        username: String,
        displayName: String,
        phone: String,
        password: String,
        confirmPassword: String,
    ): LocalAuthResult {
        val cleanUser = username.trim()
        val cleanName = displayName.trim().ifBlank { cleanUser }
        val cleanPhone = phone.trim()

        if (cleanUser.length < 3 || cleanUser.contains(" ")) {
            return LocalAuthResult.Error("نام کاربری باید حداقل ۳ کاراکتر و بدون فاصله باشد.")
        }
        if (cleanPhone.isNotEmpty() && !Regex("^(\\+98|0)?9\\d{9}$").matches(cleanPhone.replace("-", "").replace(" ", ""))) {
            return LocalAuthResult.Error("شماره موبایل واردشده معتبر نیست (مثال: 09123456789).")
        }
        if (password.length < 6) {
            return LocalAuthResult.Error("رمز عبور باید حداقل ۶ کاراکتر باشد.")
        }
        if (password != confirmPassword) {
            return LocalAuthResult.Error("رمز عبور و تکرار آن یکسان نیستند.")
        }

        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hashEncoded = hashPassword(password, salt)
        val saltEncoded = Base64.encodeToString(salt, Base64.NO_WRAP)

        context.localAccountDataStore.edit { prefs ->
            prefs[Keys.USERNAME] = cleanUser
            prefs[Keys.DISPLAY_NAME] = cleanName
            prefs[Keys.PHONE] = cleanPhone
            prefs[Keys.PASSWORD_HASH] = hashEncoded
            prefs[Keys.PASSWORD_SALT] = saltEncoded
            prefs[Keys.CONFIGURED] = true
            prefs[Keys.FAILED_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL] = 0L
        }
        return LocalAuthResult.Success
    }

    suspend fun updateProfileOnly(displayName: String, phone: String): LocalAuthResult {
        val cleanPhone = phone.trim()
        if (cleanPhone.isNotEmpty() && !Regex("^(\\+98|0)?9\\d{9}$").matches(cleanPhone.replace("-", "").replace(" ", ""))) {
            return LocalAuthResult.Error("شماره موبایل واردشده معتبر نیست.")
        }
        context.localAccountDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = displayName.trim().take(80)
            prefs[Keys.PHONE] = cleanPhone.take(20)
        }
        return LocalAuthResult.Success
    }

    suspend fun verifyCredentials(username: String, password: String): LocalAuthResult {
        val prefs = context.localAccountDataStore.data.first()
        val now = System.currentTimeMillis()
        val lockoutUntil = prefs[Keys.LOCKOUT_UNTIL] ?: 0L
        if (now < lockoutUntil) {
            val remainingSec = ((lockoutUntil - now) / 1000L).coerceAtLeast(1L)
            return LocalAuthResult.Error("تعداد تلاش‌های ناموفق زیاد است. لطفاً $remainingSec ثانیه دیگر تلاش کنید.")
        }

        val storedUser = prefs[Keys.USERNAME].orEmpty()
        val storedHash = prefs[Keys.PASSWORD_HASH].orEmpty()
        val storedSalt = prefs[Keys.PASSWORD_SALT].orEmpty()
        if (storedUser.isBlank() || storedHash.isBlank() || storedSalt.isBlank()) {
            return LocalAuthResult.Error("حساب کاربری هنوز تنظیم نشده است.")
        }

        val userMatches = MessageDigest.isEqual(
            storedUser.lowercase().toByteArray(Charsets.UTF_8),
            username.trim().lowercase().toByteArray(Charsets.UTF_8),
        )
        val passMatches = verifyPassword(password, storedSalt, storedHash)

        if (userMatches && passMatches) {
            context.localAccountDataStore.edit { editPrefs ->
                editPrefs[Keys.FAILED_ATTEMPTS] = 0
                editPrefs[Keys.LOCKOUT_UNTIL] = 0L
            }
            return LocalAuthResult.Success
        }

        val attempts = (prefs[Keys.FAILED_ATTEMPTS] ?: 0) + 1
        context.localAccountDataStore.edit { editPrefs ->
            if (attempts >= MAX_ATTEMPTS) {
                editPrefs[Keys.FAILED_ATTEMPTS] = 0
                editPrefs[Keys.LOCKOUT_UNTIL] = now + LOCKOUT_MS
            } else {
                editPrefs[Keys.FAILED_ATTEMPTS] = attempts
            }
        }
        val left = (MAX_ATTEMPTS - attempts).coerceAtLeast(0)
        return if (attempts >= MAX_ATTEMPTS) {
            LocalAuthResult.Error("۵ تلاش ناموفق ثبت شد. ورود به مدت ۳۰ ثانیه قفل شد.")
        } else {
            LocalAuthResult.Error("نام کاربری یا رمز عبور نادرست است. ($left تلاش باقی‌مانده)")
        }
    }

    private fun hashPassword(password: String, salt: ByteArray): String {
        val useSha256 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
        val algo = if (useSha256) "PBKDF2WithHmacSHA256" else "PBKDF2WithHmacSHA1"
        val tag = if (useSha256) "pbkdf2-sha256" else "pbkdf2-sha1"
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val derived = SecretKeyFactory.getInstance(algo).generateSecret(spec).encoded
        spec.clearPassword()
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        return "$tag:$hashB64"
    }

    private fun verifyPassword(password: String, saltB64: String, storedTaggedHash: String): Boolean {
        return try {
            val parts = storedTaggedHash.split(":", limit = 2)
            if (parts.size != 2) return false
            val algo = if (parts[0] == "pbkdf2-sha256") "PBKDF2WithHmacSHA256" else "PBKDF2WithHmacSHA1"
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val expected = Base64.decode(parts[1], Base64.NO_WRAP)
            val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
            val actual = SecretKeyFactory.getInstance(algo).generateSecret(spec).encoded
            spec.clearPassword()
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        private const val ITERATIONS = 120_000
        private const val KEY_LENGTH_BITS = 256
        private const val MAX_ATTEMPTS = 5
        private const val LOCKOUT_MS = 30_000L
    }
}
