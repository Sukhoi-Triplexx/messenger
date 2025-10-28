package com.example.securemessenger

import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.PublicKey
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import java.util.Base64

class CryptoUtils {
    
    companion object {
        private const val RSA_ALGORITHM = "RSA"
        private const val AES_ALGORITHM = "AES"
        private const val RSA_KEY_SIZE = 2048
        private const val AES_KEY_SIZE = 256
        
        // Общий предопределённый AES ключ для всех клиентов (32 байта для AES-256)
        // В продакшене это должен быть безопасно сгенерированный и распределённый ключ
        private val SHARED_AES_KEY_BYTES = byteArrayOf(
            0x00, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07,
            0x08, 0x09, 0x0A, 0x0B, 0x0C, 0x0D, 0x0E, 0x0F,
            0x10, 0x11, 0x12, 0x13, 0x14, 0x15, 0x16, 0x17,
            0x18, 0x19, 0x1A, 0x1B, 0x1C, 0x1D, 0x1E, 0x1F
        )
        
        /**
         * Возвращает общий AES ключ для всех клиентов
         * В реальном приложении ключи должны обмениваться через RSA
         */
        fun getSharedAESKey(): SecretKey {
            return byteArrayToSecretKey(SHARED_AES_KEY_BYTES)
        }
        
        /**
         * Генерирует пару RSA ключей
         */
        fun generateRSAKeyPair(): KeyPair {
            val keyPairGenerator = KeyPairGenerator.getInstance(RSA_ALGORITHM)
            keyPairGenerator.initialize(RSA_KEY_SIZE)
            return keyPairGenerator.generateKeyPair()
        }
        
        /**
         * Генерирует AES ключ
         */
        fun generateAESKey(): SecretKey {
            val keyGenerator = KeyGenerator.getInstance(AES_ALGORITHM)
            keyGenerator.init(AES_KEY_SIZE)
            return keyGenerator.generateKey()
        }
        
        /**
         * Шифрует данные с помощью открытого RSA ключа
         */
        fun encryptWithRSA(data: ByteArray, publicKey: PublicKey): ByteArray {
            val cipher = Cipher.getInstance(RSA_ALGORITHM)
            cipher.init(Cipher.ENCRYPT_MODE, publicKey)
            return cipher.doFinal(data)
        }
        
        /**
         * Расшифровывает данные с помощью приватного RSA ключа
         */
        fun decryptWithRSA(encryptedData: ByteArray, privateKey: PrivateKey): ByteArray {
            val cipher = Cipher.getInstance(RSA_ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, privateKey)
            return cipher.doFinal(encryptedData)
        }
        
        /**
         * Шифрует данные с помощью AES ключа
         */
        fun encryptWithAES(data: ByteArray, key: SecretKey): ByteArray {
            val cipher = Cipher.getInstance("AES")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            return cipher.doFinal(data)
        }
        
        /**
         * Расшифровывает данные с помощью AES ключа
         */
        fun decryptWithAES(encryptedData: ByteArray, key: SecretKey): ByteArray {
            val cipher = Cipher.getInstance("AES")
            cipher.init(Cipher.DECRYPT_MODE, key)
            return cipher.doFinal(encryptedData)
        }
        
        /**
         * Конвертирует SecretKey в ByteArray
         */
        fun secretKeyToByteArray(secretKey: SecretKey): ByteArray {
            return secretKey.encoded
        }
        
        /**
         * Конвертирует ByteArray в SecretKey
         */
        fun byteArrayToSecretKey(keyBytes: ByteArray): SecretKey {
            return SecretKeySpec(keyBytes, AES_ALGORITHM)
        }
        
        /**
         * Кодирует ByteArray в строку Base64
         */
        fun encodeToBase64(data: ByteArray): String {
            return Base64.getEncoder().encodeToString(data)
        }
        
        /**
         * Декодирует строку Base64 в ByteArray
         */
        fun decodeFromBase64(encodedData: String): ByteArray {
            return Base64.getDecoder().decode(encodedData)
        }
    }
}