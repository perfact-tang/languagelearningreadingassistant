package com.vibecodingjapan.llrassistant

import com.vibecodingjapan.llrassistant.data.security.ApiKeyCipher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiKeyCipherTest {

    @Test
    fun encryptAndDecrypt_roundTripSucceedsForSameUid() {
        val uid = "uid_test_12345"
        val original = "mock-sample-key-for-cipher-test-987654321"

        val encrypted = ApiKeyCipher.encrypt(original, uid)
        assertTrue(encrypted.startsWith("v1:"))
        assertNotEquals(original, encrypted)

        val decrypted = ApiKeyCipher.decrypt(encrypted, uid)
        assertEquals(original, decrypted)
    }

    @Test
    fun encrypt_usesUniqueRandomIvEveryTime() {
        val uid = "uid_test_12345"
        val original = "mock-sample-key-for-cipher-test-987654321"

        val first = ApiKeyCipher.encrypt(original, uid)
        val second = ApiKeyCipher.encrypt(original, uid)
        assertNotEquals(first, second)
        assertEquals(original, ApiKeyCipher.decrypt(first, uid))
        assertEquals(original, ApiKeyCipher.decrypt(second, uid))
    }

    @Test
    fun decrypt_failsForDifferentUidOrTamperedPayload() {
        val encrypted = ApiKeyCipher.encrypt("mock-secret-key-123456", "uid_owner_A")

        // Wrong UID cannot decrypt
        assertNull(ApiKeyCipher.decrypt(encrypted, "uid_owner_B"))

        // Tampered ciphertext fails GCM tag verification
        val tampered = encrypted.dropLast(2) + if (encrypted.endsWith("AA")) "BB" else "AA"
        assertNull(ApiKeyCipher.decrypt(tampered, "uid_owner_A"))
    }

    @Test
    fun maskApiKey_hidesMiddleCharacters() {
        assertEquals("mockKe••••••9XYZ", ApiKeyCipher.maskApiKey("mockKeyExamplePayloadForMaskUnitTest9XYZ"))
        assertEquals("", ApiKeyCipher.maskApiKey("   "))
    }
}
