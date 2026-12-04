package sy.alkhat.pos.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import sy.alkhat.pos.domain.Operator
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class SecretKind { PIN, DIST }

/**
 * يخزّن الرمز السري وكود الموزع مشفّرين بمفتاح داخل Android Keystore.
 * لا تُسجَّل هذه القيم في السجل ولا تُرسل لأي سيرفر.
 */
class SecretStore(context: Context) {
    private val prefs = context.getSharedPreferences("alkhat_secrets", Context.MODE_PRIVATE)

    fun get(operator: Operator, kind: SecretKind): String {
        val raw = prefs.getString(key(operator, kind), null) ?: return ""
        return runCatching { decrypt(raw) }.getOrDefault("")
    }

    fun has(operator: Operator, kind: SecretKind): Boolean = get(operator, kind).isNotEmpty()

    /** أرقام فقط، حتى لا يستطيع النص تغيير بنية كود USSD. */
    fun set(operator: Operator, kind: SecretKind, value: String) {
        val digits = value.filter { it.isDigit() }
        val editor = prefs.edit()
        if (digits.isEmpty()) {
            editor.remove(key(operator, kind))
        } else {
            editor.putString(key(operator, kind), encrypt(digits))
        }
        editor.apply()
    }

    private fun key(operator: Operator, kind: SecretKind) = "${operator.name}_${kind.name}"

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        gen.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val out = cipher.iv + cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        val iv = bytes.copyOfRange(0, IV_SIZE)
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(bytes, IV_SIZE, bytes.size - IV_SIZE), Charsets.UTF_8)
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "alkhat_secret_key"
        const val TRANSFORM = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
    }
}
