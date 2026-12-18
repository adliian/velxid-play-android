package id.web.velxid.play.vnc

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

class RfbAuthTest {

    @Test
    fun reverseBitsMatchesExpectedValues() {
        assertEquals(0x00.toByte(), RfbAuth.reverseBits(0x00.toByte()))
        assertEquals(0xFF.toByte(), RfbAuth.reverseBits(0xFF.toByte()))
        assertEquals(0x80.toByte(), RfbAuth.reverseBits(0x01.toByte()))
        assertEquals(0x01.toByte(), RfbAuth.reverseBits(0x80.toByte()))
        assertEquals(0xCE.toByte(), RfbAuth.reverseBits('s'.code.toByte()))
        assertEquals(0xA6.toByte(), RfbAuth.reverseBits('e'.code.toByte()))
        assertEquals(0xC6.toByte(), RfbAuth.reverseBits('c'.code.toByte()))
        assertEquals(0x4E.toByte(), RfbAuth.reverseBits('r'.code.toByte()))
        assertEquals(0x2E.toByte(), RfbAuth.reverseBits('t'.code.toByte()))
    }

    @Test
    fun prepareDesKeyPadsAndReversesBits() {
        val expected = byteArrayOf(
            0xCE.toByte(),
            0xA6.toByte(),
            0xC6.toByte(),
            0x4E.toByte(),
            0xA6.toByte(),
            0x2E.toByte(),
            0x00,
            0x00
        )
        assertArrayEquals(expected, RfbAuth.prepareDesKey("secret"))
    }

    @Test
    fun prepareDesKeyTruncatesBeyondEightBytes() {
        assertArrayEquals(
            RfbAuth.prepareDesKey("12345678"),
            RfbAuth.prepareDesKey("1234567890abcdef")
        )
    }

    @Test
    fun computeVncAuthResponseEncryptsWithBitReversedDesEcb() {
        val challenge = byteArrayOf(
            0x01, 0x23, 0x45, 0x67, 0x89.toByte(), 0xAB.toByte(), 0xCD.toByte(), 0xEF.toByte(),
            0x10, 0x32, 0x54, 0x76, 0x98.toByte(), 0xBA.toByte(), 0xDC.toByte(), 0xFE.toByte()
        )
        val response = RfbAuth.computeVncAuthResponse("secret", challenge)
        assertEquals(16, response.size)

        val reversedKey = byteArrayOf(
            0xCE.toByte(), 0xA6.toByte(), 0xC6.toByte(), 0x4E.toByte(),
            0xA6.toByte(), 0x2E.toByte(), 0x00, 0x00
        )
        val decrypt = Cipher.getInstance("DES/ECB/NoPadding")
        decrypt.init(Cipher.DECRYPT_MODE, SecretKeySpec(reversedKey, "DES"))
        assertArrayEquals(challenge, decrypt.doFinal(response))
    }

    @Test
    fun computeVncAuthResponseMatchesRfcKnownVectorForEmptyPassword() {
        val zeros = ByteArray(16)
        val response = RfbAuth.computeVncAuthResponse("", zeros)
        // Standard DES-ECB(key=0x0000000000000000, block=0x0000000000000000) = 8CA64DE9C1B123A7
        val block = byteArrayOf(
            0x8C.toByte(), 0xA6.toByte(), 0x4D, 0xE9.toByte(),
            0xC1.toByte(), 0xB1.toByte(), 0x23, 0xA7.toByte()
        )
        val expected = block + block
        assertArrayEquals(expected, response)
    }

    @Test(expected = IllegalArgumentException::class)
    fun computeVncAuthResponseRejectsInvalidChallengeLength() {
        RfbAuth.computeVncAuthResponse("secret", ByteArray(8))
    }
}
