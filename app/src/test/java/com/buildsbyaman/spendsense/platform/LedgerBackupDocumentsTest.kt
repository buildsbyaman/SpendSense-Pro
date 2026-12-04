package com.buildsbyaman.spendsense.platform

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerBackupDocumentsTest {
    @Test
    fun byteLimitIsAppliedBeforeDecodingMultibyteCharacters() {
        val value = "₹12"
        val bytes = value.encodeToByteArray()
        assertEquals(value, readBackupText(ByteArrayInputStream(bytes), bytes.size))
        val error = assertThrows(IllegalArgumentException::class.java) {
            readBackupText(ByteArrayInputStream(bytes), bytes.size - 1)
        }
        assertTrue(error.message.orEmpty().contains("size limit"))
    }

    @Test
    fun invalidUtf8IsNotSilentlyReplaced() {
        val error = assertThrows(IllegalArgumentException::class.java) {
            readBackupText(ByteArrayInputStream(byteArrayOf(0xC3.toByte(), 0x28)))
        }
        assertTrue(error.message.orEmpty().contains("UTF-8"))
    }
}
