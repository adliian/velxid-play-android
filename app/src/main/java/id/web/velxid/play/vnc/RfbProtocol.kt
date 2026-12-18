package id.web.velxid.play.vnc

/**
 * Pure JVM RFB protocol encoding/parsing helpers (no Android framework dependencies)
 * so ContinuousUpdates (-313) and Fence (-312) wire formats can be unit tested directly.
 */
internal object RfbProtocol {
    const val ENC_RAW = 0
    const val ENC_COPYRECT = 1
    const val ENC_ZLIB = 6
    const val ENC_TIGHT = 7
    const val ENC_DESKTOP_SIZE = -223
    const val ENC_COMPRESS_BASE = -256
    const val ENC_QUALITY_BASE = -32
    const val ENC_FENCE = -312
    const val ENC_CONTINUOUS_UPDATES = -313

    const val MSG_FRAMEBUFFER_UPDATE = 0
    const val MSG_SET_COLOUR_MAP = 1
    const val MSG_BELL = 2
    const val MSG_SERVER_CUT_TEXT = 3
    const val MSG_END_OF_CONTINUOUS_UPDATES = 150
    const val MSG_FENCE = 248

    const val CLIENT_MSG_SET_ENCODINGS = 2
    const val CLIENT_MSG_ENABLE_CONTINUOUS_UPDATES = 150
    const val CLIENT_MSG_FENCE = 248

    const val FENCE_FLAG_REQUEST = Int.MIN_VALUE
    const val FENCE_SYNC_FLAGS_MASK = 0x07

    data class FenceMessage(
        val flags: Int,
        val payload: ByteArray
    ) {
        val isRequest: Boolean get() = (flags and FENCE_FLAG_REQUEST) != 0
        val replyFlags: Int get() = flags and FENCE_SYNC_FLAGS_MASK

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is FenceMessage) return false
            return flags == other.flags && payload.contentEquals(other.payload)
        }

        override fun hashCode(): Int = 31 * flags + payload.contentHashCode()
    }

    fun buildEncodingsList(compressLevel: Int, qualityLevel: Int): IntArray = intArrayOf(
        ENC_TIGHT,
        ENC_ZLIB,
        ENC_COPYRECT,
        ENC_RAW,
        ENC_DESKTOP_SIZE,
        ENC_CONTINUOUS_UPDATES,
        ENC_FENCE,
        ENC_COMPRESS_BASE + compressLevel.coerceIn(0, 9),
        ENC_QUALITY_BASE + qualityLevel.coerceIn(0, 9)
    )

    fun encodeSetEncodings(encodings: IntArray): ByteArray {
        val msg = ByteArray(4 + encodings.size * 4)
        msg[0] = CLIENT_MSG_SET_ENCODINGS.toByte()
        writeU16(msg, 2, encodings.size)
        for (i in encodings.indices) {
            writeS32(msg, 4 + i * 4, encodings[i])
        }
        return msg
    }

    fun encodeEnableContinuousUpdates(
        enable: Boolean,
        x: Int,
        y: Int,
        width: Int,
        height: Int
    ): ByteArray {
        val msg = ByteArray(10)
        msg[0] = CLIENT_MSG_ENABLE_CONTINUOUS_UPDATES.toByte()
        msg[1] = if (enable) 1 else 0
        writeU16(msg, 2, x)
        writeU16(msg, 4, y)
        writeU16(msg, 6, width)
        writeU16(msg, 8, height)
        return msg
    }

    fun encodeFence(flags: Int, payload: ByteArray = ByteArray(0)): ByteArray {
        require(payload.size <= 255) { "Fence payload terlalu panjang: ${payload.size}" }
        val msg = ByteArray(9 + payload.size)
        msg[0] = CLIENT_MSG_FENCE.toByte()
        // bytes 1..3 are zero padding
        writeS32(msg, 4, flags)
        msg[8] = (payload.size and 0xFF).toByte()
        if (payload.isNotEmpty()) {
            System.arraycopy(payload, 0, msg, 9, payload.size)
        }
        return msg
    }

    fun readFenceBody(input: WebSocketBinaryStream): FenceMessage {
        input.skip(3) // 3-byte padding
        val flags = input.readS32()
        val len = input.readU8()
        val payload = if (len > 0) input.readBytes(len) else ByteArray(0)
        return FenceMessage(flags = flags, payload = payload)
    }

    fun writeU16(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 1] = (value and 0xFF).toByte()
    }

    fun writeS32(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value ushr 24) and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 16) and 0xFF).toByte()
        buf[offset + 2] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 3] = (value and 0xFF).toByte()
    }
}
