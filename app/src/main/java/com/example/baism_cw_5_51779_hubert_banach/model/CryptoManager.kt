package com.example.baism_cw_5_51779_hubert_banach.model

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.spec.MGF1ParameterSpec
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import javax.crypto.spec.SecretKeySpec
import android.util.Base64

object CryptoManager {
    private val ALIAS = "poc_rsa_key"
    private val KEYSTORE = "AndroidKeyStore"

    private val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }

    fun publicKeyBase64(): String {
        if (!keyStore.containsAlias(ALIAS)) {
            val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(2048)
                .setDigests(KeyProperties.DIGEST_SHA256)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_OAEP)
                .build()
            KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, KEYSTORE)
                .apply { initialize(spec) }
                .genKeyPair()

        }
        val publicKey = keyStore.getCertificate(ALIAS).publicKey
        return Base64.encodeToString(publicKey.encoded, Base64.NO_WRAP)
    }

    fun decryptSecret(encryptedBase64: String): SecretKey {
        val privateKey = keyStore.getKey(ALIAS, null) as? PrivateKey
            ?: error("Brak klucza RSA, najpierw krok 1.")

        val oaep = OAEPParameterSpec(
            "SHA-256", "MGF1", MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT
        )
        val cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding")
        cipher.init(Cipher.DECRYPT_MODE, privateKey, oaep)
        val bytes = cipher.doFinal(Base64.decode(encryptedBase64, Base64.DEFAULT))
        return SecretKeySpec(bytes, "AES")
    }

    fun decryptMessage(ciphertextBase64: String, key: SecretKey): String {
        val data = Base64.decode(ciphertextBase64, Base64.DEFAULT)
        require(data.size >= 12 + 16) { "Za krótki szyfrogram" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, data, 0, 12))
        return cipher.doFinal(data, 12, data.size - 12).toString(Charsets.UTF_8)
    }

    fun encryptMessage(text: String, key: SecretKey): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val data = cipher.iv + cipher.doFinal(text.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(data, Base64.NO_WRAP)
    }
}