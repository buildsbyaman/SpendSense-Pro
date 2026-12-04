package com.buildsbyaman.spendsense.finance

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal object WalletNumberCipher {
    private const val KeyAlias = "spendsense_wallet_numbers"
    private const val Provider = "AndroidKeyStore"
    private const val Transformation = "AES/GCM/NoPadding"
    private const val NonceBytes = 12
    private const val TagBits = 128

    fun encrypt(number: String): ByteArray {
        val cipher = Cipher.getInstance(Transformation)
        cipher.init(Cipher.ENCRYPT_MODE, key(create = true))
        check(cipher.iv.size == NonceBytes)
        return cipher.iv + cipher.doFinal(number.encodeToByteArray())
    }

    fun decrypt(value: ByteArray): String {
        require(value.size > NonceBytes + TagBits / 8)
        val cipher = Cipher.getInstance(Transformation)
        val nonce = value.copyOfRange(0, NonceBytes)
        cipher.init(Cipher.DECRYPT_MODE, key(create = false), GCMParameterSpec(TagBits, nonce))
        return cipher.doFinal(value, NonceBytes, value.size - NonceBytes).decodeToString()
    }

    @Synchronized
    private fun key(create: Boolean): SecretKey {
        val keyStore = KeyStore.getInstance(Provider).apply { load(null) }
        (keyStore.getKey(KeyAlias, null) as? SecretKey)?.let { return it }
        check(create) { "Wallet number key unavailable" }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, Provider).run {
            init(
                KeyGenParameterSpec.Builder(
                    KeyAlias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            generateKey()
        }
    }
}
