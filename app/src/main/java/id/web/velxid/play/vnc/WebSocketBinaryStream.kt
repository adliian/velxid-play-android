package id.web.velxid.play.vnc

import java.io.EOFException
import java.io.IOException
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.atomic.AtomicBoolean

internal class WebSocketBinaryStream {

    private sealed class Chunk {
        class Data(val bytes: ByteArray) : Chunk()
        class Closed(val error: IOException) : Chunk()
    }

    private val queue = LinkedBlockingQueue<Chunk>()
    private val closed = AtomicBoolean(false)
    private var current: ByteArray? = null
    private var offset = 0

    fun offer(bytes: ByteArray) {
        if (bytes.isEmpty() || closed.get()) return
        queue.offer(Chunk.Data(bytes))
    }

    fun close(reason: String = "Koneksi ditutup", cause: Throwable? = null) {
        if (closed.compareAndSet(false, true)) {
            val err = if (cause != null) IOException(reason, cause) else EOFException(reason)
            queue.offer(Chunk.Closed(err))
        }
    }

    fun readExact(dest: ByteArray, destOffset: Int = 0, length: Int = dest.size - destOffset) {
        var remaining = length
        var outPos = destOffset
        while (remaining > 0) {
            var buf = current
            if (buf == null || offset >= buf.size) {
                val next = try {
                    queue.take()
                } catch (e: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw IOException("Pembacaan stream dibatalkan", e)
                }
                when (next) {
                    is Chunk.Closed -> throw next.error
                    is Chunk.Data -> {
                        buf = next.bytes
                        current = buf
                        offset = 0
                    }
                }
            }
            val avail = buf.size - offset
            val toCopy = minOf(avail, remaining)
            System.arraycopy(buf, offset, dest, outPos, toCopy)
            offset += toCopy
            outPos += toCopy
            remaining -= toCopy
        }
    }

    fun readBytes(length: Int): ByteArray {
        val out = ByteArray(length)
        readExact(out)
        return out
    }

    fun skip(length: Long) {
        var remaining = length
        val scratch = ByteArray(4096)
        while (remaining > 0) {
            val n = minOf(remaining, scratch.size.toLong()).toInt()
            readExact(scratch, 0, n)
            remaining -= n
        }
    }

    fun readU8(): Int {
        val b = ByteArray(1)
        readExact(b)
        return b[0].toInt() and 0xFF
    }

    fun readU16(): Int {
        val b = ByteArray(2)
        readExact(b)
        return ((b[0].toInt() and 0xFF) shl 8) or (b[1].toInt() and 0xFF)
    }

    fun readS32(): Int {
        val b = ByteArray(4)
        readExact(b)
        return ((b[0].toInt() and 0xFF) shl 24) or
            ((b[1].toInt() and 0xFF) shl 16) or
            ((b[2].toInt() and 0xFF) shl 8) or
            (b[3].toInt() and 0xFF)
    }

    fun readU32(): Long = readS32().toLong() and 0xFFFFFFFFL

    fun readCompactLength(): Int {
        var b = readU8()
        var len = b and 0x7F
        if ((b and 0x80) != 0) {
            b = readU8()
            len = len or ((b and 0x7F) shl 7)
            if ((b and 0x80) != 0) {
                b = readU8()
                len = len or ((b and 0xFF) shl 14)
            }
        }
        return len
    }
}
