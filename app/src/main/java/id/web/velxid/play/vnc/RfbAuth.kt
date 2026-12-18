package id.web.velxid.play.vnc

import java.nio.charset.StandardCharsets
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

object RfbAuth {

    fun reverseBits(value: Byte): Byte {
        var input = value.toInt() and 0xFF
        var output = 0
        for (bit in 0 until 8) {
            output = (output shl 1) or (input and 1)
            input = input ushr 1
        }
        return output.toByte()
    }

    fun prepareDesKey(password: String): ByteArray {
        val raw = password.toByteArray(StandardCharsets.ISO_8859_1)
        val key = ByteArray(8)
        val len = minOf(raw.size, 8)
        for (i in 0 until len) {
            key[i] = reverseBits(raw[i])
        }
        return key
    }

    fun computeVncAuthResponse(password: String, challenge: ByteArray): ByteArray {
        require(challenge.size == 16) { "VNCAuth challenge harus 16 byte" }
        val desKey = prepareDesKey(password)
        val cipher = Cipher.getInstance("DES/ECB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(desKey, "DES"))
        return cipher.doFinal(challenge)
    }
}
