package com.rahuldahale.daybook

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Small settings kept only on this phone: the remembered login and the time of the last backup.
 * Nothing here is synced or sent anywhere.
 */
object Prefs {
    private const val FILE = "daybook_prefs"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun rememberedMobile(ctx: Context): String? =
        runCatching { sp(ctx).getString("mobile", null) }.getOrNull()

    /** The remembered password, decrypted with a key held in the Android Keystore. */
    fun rememberedPassword(ctx: Context): String? =
        runCatching { sp(ctx).getString("pw", null)?.let { Vault.decrypt(it) } }.getOrNull()

    /** Remembers the login for the next visit. A null [password] keeps only the mobile number. */
    fun remember(ctx: Context, mobile: String, password: String?) {
        runCatching {
            val e = sp(ctx).edit().putString("mobile", mobile)
            if (password != null) e.putString("pw", Vault.encrypt(password)) else e.remove("pw")
            e.apply()
        }
    }

    fun forget(ctx: Context) {
        runCatching { sp(ctx).edit().remove("mobile").remove("pw").apply() }
    }

    /** Epoch millis of the last backup saved from this phone, or 0 if none. */
    fun lastBackup(ctx: Context): Long =
        runCatching { sp(ctx).getLong("backup", 0L) }.getOrDefault(0L)

    fun setLastBackup(ctx: Context, millis: Long) {
        runCatching { sp(ctx).edit().putLong("backup", millis).apply() }
    }
}

/** AES-GCM encryption with a key that never leaves the Android Keystore. */
private object Vault {
    private const val ALIAS = "daybook_login_key"
    private const val TRANSFORM = "AES/GCM/NoPadding"

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    fun encrypt(text: String): String {
        val c = Cipher.getInstance(TRANSFORM)
        c.init(Cipher.ENCRYPT_MODE, key())
        val iv = Base64.encodeToString(c.iv, Base64.NO_WRAP)
        val body = Base64.encodeToString(c.doFinal(text.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        return "$iv:$body"
    }

    fun decrypt(stored: String): String? = runCatching {
        val parts = stored.split(":")
        val c = Cipher.getInstance(TRANSFORM)
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)))
        String(c.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8)
    }.getOrNull()
}
