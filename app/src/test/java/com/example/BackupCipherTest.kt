package com.example
import com.example.data.local.BackupCipher
import org.junit.Assert.*
import org.junit.Test

class BackupCipherTest {
    @Test fun encryptedBackupAuthenticatesPasswordAndContents() {
        val plain = "پیام آزمایشی".toByteArray()
        val password = "test password 123".toCharArray()
        val sealed = BackupCipher.seal(plain, password)
        assertTrue(BackupCipher.encrypted(sealed))
        assertArrayEquals(plain, BackupCipher.open(sealed, password))
        sealed[sealed.lastIndex] = (sealed.last().toInt() xor 1).toByte()
        try {
            BackupCipher.open(sealed, password)
            fail("Tampered backup must not decrypt")
        } catch (_: IllegalArgumentException) { }
    }
}
