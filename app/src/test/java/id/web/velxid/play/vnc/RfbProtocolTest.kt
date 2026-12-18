package id.web.velxid.play.vnc

import id.web.velxid.play.data.QualityPreset
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer

class RfbProtocolTest {

    @Test
    fun protocolConstantsMatchRfbSpec() {
        assertEquals(-313, RfbProtocol.ENC_CONTINUOUS_UPDATES)
        assertEquals(-312, RfbProtocol.ENC_FENCE)
        assertEquals(150, RfbProtocol.MSG_END_OF_CONTINUOUS_UPDATES)
        assertEquals(248, RfbProtocol.MSG_FENCE)
    }

    @Test
    fun setEncodingsIncludesContinuousUpdatesFenceAndQuality() {
        val preset = QualityPreset.BALANCED
        val encodings = RfbProtocol.buildEncodingsList(preset.compressLevel, preset.qualityLevel)
        assertTrue(encodings.contains(RfbProtocol.ENC_CONTINUOUS_UPDATES))
        assertTrue(encodings.contains(RfbProtocol.ENC_FENCE))
        assertTrue(encodings.contains(RfbProtocol.ENC_COMPRESS_BASE + preset.compressLevel))
        assertTrue(encodings.contains(RfbProtocol.ENC_QUALITY_BASE + preset.qualityLevel))

        val wire = RfbProtocol.encodeSetEncodings(encodings)
        assertEquals(4 + encodings.size * 4, wire.size)
        val buf = ByteBuffer.wrap(wire)
        assertEquals(2, buf.get().toInt() and 0xFF)
        assertEquals(0, buf.get().toInt() and 0xFF)
        assertEquals(encodings.size, buf.short.toInt() and 0xFFFF)
        for (expected in encodings) {
            assertEquals(expected, buf.int)
        }
    }

    @Test
    fun encodeEnableContinuousUpdatesProducesTenByteFrame() {
        val enabled = RfbProtocol.encodeEnableContinuousUpdates(
            enable = true,
            x = 0,
            y = 0,
            width = 640,
            height = 360
        )
        assertEquals(10, enabled.size)
        val buf = ByteBuffer.wrap(enabled)
        assertEquals(150, buf.get().toInt() and 0xFF)
        assertEquals(1, buf.get().toInt() and 0xFF)
        assertEquals(0, buf.short.toInt() and 0xFFFF)
        assertEquals(0, buf.short.toInt() and 0xFFFF)
        assertEquals(640, buf.short.toInt() and 0xFFFF)
        assertEquals(360, buf.short.toInt() and 0xFFFF)

        val disabled = RfbProtocol.encodeEnableContinuousUpdates(false, 10, 20, 1280, 720)
        assertEquals(0, disabled[1].toInt() and 0xFF)
        assertEquals(10, ByteBuffer.wrap(disabled, 2, 2).short.toInt() and 0xFFFF)
        assertEquals(20, ByteBuffer.wrap(disabled, 4, 2).short.toInt() and 0xFFFF)
        assertEquals(1280, ByteBuffer.wrap(disabled, 6, 2).short.toInt() and 0xFFFF)
        assertEquals(720, ByteBuffer.wrap(disabled, 8, 2).short.toInt() and 0xFFFF)
    }

    @Test
    fun encodeFenceClientProbeRequestHasNoPayload() {
        val probe = RfbProtocol.encodeFence(RfbProtocol.FENCE_FLAG_REQUEST)
        assertEquals(9, probe.size)
        val buf = ByteBuffer.wrap(probe)
        assertEquals(248, buf.get().toInt() and 0xFF)
        assertEquals(0, buf.get().toInt())
        assertEquals(0, buf.get().toInt())
        assertEquals(0, buf.get().toInt())
        assertEquals(Int.MIN_VALUE, buf.int)
        assertEquals(0, buf.get().toInt() and 0xFF)
    }

    @Test
    fun readFenceBodyParsesServerRequestAndMasksReplyFlags() {
        val payload = byteArrayOf(0x11, 0x22, 0x33, 0x44)
        val serverFlags = Int.MIN_VALUE or 0x05 or 0x40
        val wire = ByteBuffer.allocate(8 + payload.size)
            .put(byteArrayOf(0, 0, 0)) // 3-byte padding
            .putInt(serverFlags)
            .put(payload.size.toByte())
            .put(payload)
            .array()

        val stream = WebSocketBinaryStream()
        stream.offer(wire)

        val parsed = RfbProtocol.readFenceBody(stream)
        assertTrue(parsed.isRequest)
        assertEquals(serverFlags, parsed.flags)
        assertEquals(0x05, parsed.replyFlags)
        assertArrayEquals(payload, parsed.payload)

        val reply = RfbProtocol.encodeFence(parsed.replyFlags, parsed.payload)
        assertEquals(9 + payload.size, reply.size)
        val replyBuf = ByteBuffer.wrap(reply)
        assertEquals(248, replyBuf.get().toInt() and 0xFF)
        replyBuf.position(4)
        assertEquals(0x05, replyBuf.int)
        assertEquals(payload.size, replyBuf.get().toInt() and 0xFF)
        val replyPayload = ByteArray(payload.size)
        replyBuf.get(replyPayload)
        assertArrayEquals(payload, replyPayload)
    }

    @Test
    fun readFenceBodyParsesClientProbeReply() {
        val wire = ByteBuffer.allocate(8)
            .put(byteArrayOf(0, 0, 0))
            .putInt(0)
            .put(0.toByte())
            .array()

        val stream = WebSocketBinaryStream()
        stream.offer(wire)

        val parsed = RfbProtocol.readFenceBody(stream)
        assertFalse(parsed.isRequest)
        assertEquals(0, parsed.flags)
        assertEquals(0, parsed.payload.size)
    }
}
