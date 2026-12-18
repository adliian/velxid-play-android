package id.web.velxid.play.vnc

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.os.SystemClock
import android.view.SurfaceHolder
import id.web.velxid.play.data.DisplayMode
import id.web.velxid.play.data.QualityPreset
import id.web.velxid.play.data.X11Keysyms
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.ArrayDeque
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import java.util.zip.Inflater
import kotlin.math.roundToInt

sealed interface RfbState {
    data object Idle : RfbState
    data class Connecting(val url: String) : RfbState
    data class Connected(val desktopName: String, val width: Int, val height: Int) : RfbState
    data object Disconnected : RfbState
    data class Error(val message: String) : RfbState
}

data class RfbStats(
    val fps: Int = 0,
    val rttMs: Int = 0,
    val width: Int = 0,
    val height: Int = 0
)

class RfbClient {

    private companion object {
        const val SEC_NONE = 1
        const val SEC_VNC_AUTH = 2

        const val ENC_RAW = RfbProtocol.ENC_RAW
        const val ENC_COPYRECT = RfbProtocol.ENC_COPYRECT
        const val ENC_ZLIB = RfbProtocol.ENC_ZLIB
        const val ENC_TIGHT = RfbProtocol.ENC_TIGHT
        const val ENC_DESKTOP_SIZE = RfbProtocol.ENC_DESKTOP_SIZE
        const val ENC_COMPRESS_BASE = RfbProtocol.ENC_COMPRESS_BASE
        const val ENC_QUALITY_BASE = RfbProtocol.ENC_QUALITY_BASE
        const val ENC_FENCE = RfbProtocol.ENC_FENCE
        const val ENC_CONTINUOUS_UPDATES = RfbProtocol.ENC_CONTINUOUS_UPDATES

        const val MSG_FRAMEBUFFER_UPDATE = RfbProtocol.MSG_FRAMEBUFFER_UPDATE
        const val MSG_SET_COLOUR_MAP = RfbProtocol.MSG_SET_COLOUR_MAP
        const val MSG_BELL = RfbProtocol.MSG_BELL
        const val MSG_SERVER_CUT_TEXT = RfbProtocol.MSG_SERVER_CUT_TEXT
        const val MSG_END_OF_CONTINUOUS_UPDATES = RfbProtocol.MSG_END_OF_CONTINUOUS_UPDATES
        const val MSG_FENCE = RfbProtocol.MSG_FENCE

        const val PROBE_INTERVAL_MS = 2000L
        const val PROBE_STALE_TIMEOUT_MS = 10_000L
    }

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var readerJob: Job? = null
    private var probeJob: Job? = null

    private val _state = MutableStateFlow<RfbState>(RfbState.Idle)
    val state: StateFlow<RfbState> = _state.asStateFlow()

    private val _stats = MutableStateFlow(RfbStats())
    val stats: StateFlow<RfbStats> = _stats.asStateFlow()

    private val sendLock = Any()
    private val bitmapLock = Any()
    private val decodeLock = Any()
    private val surfaceLock = Any()
    private val inputLock = Any()

    @Volatile
    private var webSocket: WebSocket? = null

    @Volatile
    private var stream: WebSocketBinaryStream? = null

    @Volatile
    private var surfaceHolder: SurfaceHolder? = null

    @Volatile
    private var displayMode: DisplayMode = DisplayMode.FIT

    @Volatile
    private var framebuffer: Bitmap? = null
    private var framebufferCanvas: Canvas? = null

    @Volatile
    private var fbWidth = 0

    @Volatile
    private var fbHeight = 0

    @Volatile
    private var desktopName = ""

    private val connected = AtomicBoolean(false)
    private val userClosing = AtomicBoolean(false)
    private val continuousUpdatesSupported = AtomicBoolean(false)
    private val continuousUpdatesActive = AtomicBoolean(false)
    private val heldKeys = HashSet<Int>()
    private var currentButtonMask = 0
    private var lastPointerX = 0
    private var lastPointerY = 0

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val fillPaint = Paint().apply { style = Paint.Style.FILL }
    private val srcRect = Rect()
    private val dstRect = Rect()

    private val frameTimestamps = ArrayDeque<Long>()
    private val pendingProbeSentAt = AtomicLong(0L)
    @Volatile
    private var lastRttMs = 0

    private var zlibInflater = Inflater()
    private var tightInflaters = Array(4) { Inflater() }
    private var tightJpegBuffer = ByteArray(0)
    private var tightJpegScratch: Bitmap? = null
    private val tightJpegOptions = BitmapFactory.Options().apply {
        inMutable = true
        inPreferredConfig = Bitmap.Config.ARGB_8888
        inSampleSize = 1
    }

    fun attachSurface(holder: SurfaceHolder) {
        synchronized(surfaceLock) {
            surfaceHolder = holder
        }
        renderToSurface()
    }

    fun detachSurface(holder: SurfaceHolder) {
        synchronized(surfaceLock) {
            if (surfaceHolder === holder) {
                surfaceHolder = null
            }
        }
    }

    fun setDisplayMode(mode: DisplayMode) {
        displayMode = mode
        renderToSurface()
    }

    fun connect(rawHost: String, password: String, quality: QualityPreset) {
        disconnectInternal(notifyState = false)
        userClosing.set(false)

        val wsUrl = try {
            EndpointNormalizer.normalize(rawHost)
        } catch (e: IllegalArgumentException) {
            _state.value = RfbState.Error(e.message ?: "Alamat server tidak valid")
            return
        }

        _state.value = RfbState.Connecting(wsUrl)
        _stats.value = RfbStats()

        val binaryStream = WebSocketBinaryStream()
        stream = binaryStream
        val openLatch = CountDownLatch(1)
        val openFailure = AtomicReference<String?>(null)

        val request = Request.Builder()
            .url(wsUrl)
            .header("Sec-WebSocket-Protocol", "binary")
            .build()

        val ws = okHttp.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                openLatch.countDown()
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                binaryStream.offer(bytes.toByteArray())
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
                val msg = if (reason.isNotBlank()) "Server menutup koneksi: $reason" else "Koneksi ditutup server ($code)"
                binaryStream.close(msg)
                if (openLatch.count > 0) {
                    openFailure.set(msg)
                    openLatch.countDown()
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                binaryStream.close("Koneksi ditutup ($code)")
                if (openLatch.count > 0) {
                    openFailure.set("Koneksi ditutup ($code)")
                    openLatch.countDown()
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val httpInfo = response?.let { " (HTTP ${it.code})" }.orEmpty()
                val msg = "Gagal terhubung$httpInfo: ${t.message ?: t.javaClass.simpleName}"
                binaryStream.close(msg, t)
                if (openLatch.count > 0) {
                    openFailure.set(msg)
                    openLatch.countDown()
                }
            }
        })
        webSocket = ws

        readerJob = scope.launch {
            try {
                if (!openLatch.await(16, TimeUnit.SECONDS)) {
                    throw IOException("Waktu tunggu koneksi habis")
                }
                openFailure.get()?.let { throw IOException(it) }

                resetInflaters()
                continuousUpdatesSupported.set(false)
                continuousUpdatesActive.set(false)
                pendingProbeSentAt.set(0L)
                performHandshake(binaryStream, password)
                sendSetPixelFormat()
                sendSetEncodings(quality)

                connected.set(true)
                _state.value = RfbState.Connected(desktopName, fbWidth, fbHeight)
                startRttProbe()

                sendFramebufferUpdateRequest(incremental = false, 0, 0, fbWidth, fbHeight)
                readLoop(binaryStream)
            } catch (_: CancellationException) {
                // Normal cancellation
            } catch (e: Exception) {
                if (!userClosing.get()) {
                    _state.value = RfbState.Error(e.message ?: "Koneksi terputus")
                }
            } finally {
                connected.set(false)
                continuousUpdatesSupported.set(false)
                continuousUpdatesActive.set(false)
                pendingProbeSentAt.set(0L)
                probeJob?.cancel()
                ws.close(1000, "bye")
                binaryStream.close("Sesi berakhir")
                if (userClosing.get()) {
                    _state.value = RfbState.Disconnected
                }
            }
        }
    }

    fun disconnect() {
        disconnectInternal(notifyState = true)
    }

    fun destroy() {
        disconnectInternal(notifyState = false)
        scope.cancel()
        synchronized(decodeLock) {
            tightJpegScratch?.recycle()
            tightJpegScratch = null
            tightJpegOptions.inBitmap = null
        }
        synchronized(bitmapLock) {
            framebufferCanvas = null
            framebuffer?.recycle()
            framebuffer = null
        }
        releaseInflaters()
        okHttp.dispatcher.executorService.shutdown()
        okHttp.connectionPool.evictAll()
    }

    private fun disconnectInternal(notifyState: Boolean) {
        userClosing.set(true)
        if (connected.get()) {
            runCatching { releaseAllInputs() }
        }
        connected.set(false)
        continuousUpdatesSupported.set(false)
        continuousUpdatesActive.set(false)
        pendingProbeSentAt.set(0L)
        probeJob?.cancel()
        probeJob = null
        stream?.close("Diputuskan pengguna")
        stream = null
        webSocket?.close(1000, "client disconnect")
        webSocket = null
        readerJob?.cancel()
        readerJob = null
        synchronized(inputLock) {
            heldKeys.clear()
            currentButtonMask = 0
        }
        if (notifyState) {
            _state.value = RfbState.Disconnected
        }
    }

    private fun startRttProbe() {
        probeJob?.cancel()
        probeJob = scope.launch {
            while (isActive && connected.get()) {
                delay(PROBE_INTERVAL_MS)
                val now = SystemClock.elapsedRealtime()
                val existing = pendingProbeSentAt.get()
                if (existing > 0L && now - existing > PROBE_STALE_TIMEOUT_MS) {
                    pendingProbeSentAt.compareAndSet(existing, 0L)
                }
                if (fbWidth > 0 && fbHeight > 0 && pendingProbeSentAt.compareAndSet(0L, now)) {
                    if (continuousUpdatesActive.get()) {
                        sendFence(RfbProtocol.FENCE_FLAG_REQUEST)
                    } else {
                        sendFramebufferUpdateRequest(incremental = false, 0, 0, 1, 1)
                    }
                }
            }
        }
    }

    private fun performHandshake(input: WebSocketBinaryStream, password: String) {
        val versionBytes = input.readBytes(12)
        val version = String(versionBytes, StandardCharsets.US_ASCII)
        if (!version.startsWith("RFB ")) {
            throw IOException("Bukan server RFB/VNC yang valid")
        }
        sendRaw("RFB 003.008\n".toByteArray(StandardCharsets.US_ASCII))

        val numSecTypes = input.readU8()
        if (numSecTypes == 0) {
            val reason = readReasonString(input)
            throw IOException("Server menolak koneksi: $reason")
        }
        val secTypes = input.readBytes(numSecTypes).map { it.toInt() and 0xFF }

        val chosen = when {
            password.isNotEmpty() && secTypes.contains(SEC_VNC_AUTH) -> SEC_VNC_AUTH
            secTypes.contains(SEC_NONE) -> SEC_NONE
            secTypes.contains(SEC_VNC_AUTH) -> SEC_VNC_AUTH
            else -> throw IOException("Tipe keamanan server tidak didukung: $secTypes")
        }
        sendRaw(byteArrayOf(chosen.toByte()))

        if (chosen == SEC_VNC_AUTH) {
            val challenge = input.readBytes(16)
            val response = RfbAuth.computeVncAuthResponse(password, challenge)
            sendRaw(response)
        }

        val secResult = input.readS32()
        if (secResult != 0) {
            val reason = runCatching { readReasonString(input) }.getOrDefault("Autentikasi gagal")
            throw IOException("Autentikasi VNC ditolak: $reason")
        }

        sendRaw(byteArrayOf(1)) // ClientInit(shared = 1)

        val width = input.readU16()
        val height = input.readU16()
        input.skip(16) // Server default pixel format
        val nameLen = input.readU32().coerceAtMost(4096L).toInt()
        desktopName = String(input.readBytes(nameLen), StandardCharsets.UTF_8)

        allocateFramebuffer(width, height)
        synchronized(inputLock) {
            lastPointerX = width / 2
            lastPointerY = height / 2
        }
    }

    private fun readReasonString(input: WebSocketBinaryStream): String {
        val len = input.readU32().coerceAtMost(4096L).toInt()
        return String(input.readBytes(len), StandardCharsets.UTF_8)
    }

    private fun sendSetPixelFormat() {
        val msg = ByteArray(20)
        msg[0] = 0 // SetPixelFormat
        msg[4] = 32 // bits-per-pixel
        msg[5] = 24 // depth
        msg[6] = 0 // big-endian flag (little endian)
        msg[7] = 1 // true-colour flag
        writeU16(msg, 8, 255) // red-max
        writeU16(msg, 10, 255) // green-max
        writeU16(msg, 12, 255) // blue-max
        msg[14] = 16 // red-shift
        msg[15] = 8 // green-shift
        msg[16] = 0 // blue-shift
        sendRaw(msg)
    }

    fun setQuality(preset: QualityPreset) {
        if (!connected.get()) return
        scope.launch {
            runCatching { sendSetEncodings(preset) }
        }
    }

    private fun sendSetEncodings(quality: QualityPreset) {
        val encodings = RfbProtocol.buildEncodingsList(
            compressLevel = quality.compressLevel,
            qualityLevel = quality.qualityLevel
        )
        sendRaw(RfbProtocol.encodeSetEncodings(encodings))
    }

    private fun sendEnableContinuousUpdates(
        enable: Boolean,
        x: Int,
        y: Int,
        w: Int,
        h: Int
    ) {
        if (w <= 0 || h <= 0) return
        sendRaw(RfbProtocol.encodeEnableContinuousUpdates(enable, x, y, w, h))
    }

    private fun sendFence(flags: Int, payload: ByteArray = ByteArray(0)) {
        sendRaw(RfbProtocol.encodeFence(flags, payload))
    }

    private fun sendFramebufferUpdateRequest(
        incremental: Boolean,
        x: Int,
        y: Int,
        w: Int,
        h: Int
    ) {
        if (w <= 0 || h <= 0) return
        val msg = ByteArray(10)
        msg[0] = 3 // FramebufferUpdateRequest
        msg[1] = if (incremental) 1 else 0
        writeU16(msg, 2, x)
        writeU16(msg, 4, y)
        writeU16(msg, 6, w)
        writeU16(msg, 8, h)
        sendRaw(msg)
    }

    private fun readLoop(input: WebSocketBinaryStream) {
        while (!userClosing.get()) {
            when (val msgType = input.readU8()) {
                MSG_FRAMEBUFFER_UPDATE -> {
                    input.readU8() // padding
                    val numRects = input.readU16()
                    var resized = false
                    for (i in 0 until numRects) {
                        val x = input.readU16()
                        val y = input.readU16()
                        val w = input.readU16()
                        val h = input.readU16()
                        val enc = input.readS32()
                        when (enc) {
                            ENC_RAW -> decodeRaw(input, x, y, w, h)
                            ENC_COPYRECT -> decodeCopyRect(input, x, y, w, h)
                            ENC_ZLIB -> decodeZlib(input, x, y, w, h)
                            ENC_TIGHT -> decodeTight(input, x, y, w, h)
                            ENC_DESKTOP_SIZE -> {
                                if (w > 0 && h > 0) {
                                    allocateFramebuffer(w, h)
                                    resized = true
                                    _state.value = RfbState.Connected(desktopName, w, h)
                                }
                            }
                            else -> throw IOException("Encoding RFB tidak didukung: $enc")
                        }
                    }
                    recordFrameMetrics()
                    renderToSurface()
                    if (continuousUpdatesActive.get()) {
                        if (resized) {
                            sendEnableContinuousUpdates(
                                enable = true,
                                x = 0,
                                y = 0,
                                w = fbWidth,
                                h = fbHeight
                            )
                        }
                    } else {
                        sendFramebufferUpdateRequest(
                            incremental = !resized,
                            x = 0,
                            y = 0,
                            w = fbWidth,
                            h = fbHeight
                        )
                    }
                }

                MSG_SET_COLOUR_MAP -> {
                    input.skip(3)
                    val numColors = input.readU16()
                    input.skip(numColors.toLong() * 6L)
                }

                MSG_BELL -> Unit

                MSG_SERVER_CUT_TEXT -> {
                    input.skip(3)
                    val len = input.readU32()
                    input.skip(len)
                }

                MSG_END_OF_CONTINUOUS_UPDATES -> {
                    continuousUpdatesSupported.set(true)
                    if (fbWidth > 0 && fbHeight > 0) {
                        sendEnableContinuousUpdates(
                            enable = true,
                            x = 0,
                            y = 0,
                            w = fbWidth,
                            h = fbHeight
                        )
                        continuousUpdatesActive.set(true)
                    }
                }

                MSG_FENCE -> {
                    val fence = RfbProtocol.readFenceBody(input)
                    if (fence.isRequest) {
                        sendFence(fence.replyFlags, fence.payload)
                    } else {
                        val probeStart = pendingProbeSentAt.getAndSet(0L)
                        if (probeStart > 0L) {
                            val rtt = (SystemClock.elapsedRealtime() - probeStart)
                                .coerceIn(1L, 9999L)
                                .toInt()
                            lastRttMs = rtt
                            val cur = _stats.value
                            _stats.value = cur.copy(
                                rttMs = rtt,
                                width = fbWidth,
                                height = fbHeight
                            )
                        }
                    }
                }

                else -> throw IOException("Tipe pesan RFB tidak dikenal: $msgType")
            }
        }
    }

    private fun recordFrameMetrics() {
        val now = SystemClock.elapsedRealtime()
        if (!continuousUpdatesActive.get()) {
            val probeStart = pendingProbeSentAt.getAndSet(0L)
            if (probeStart > 0L) {
                lastRttMs = (now - probeStart).coerceIn(1L, 9999L).toInt()
            }
        }
        synchronized(frameTimestamps) {
            frameTimestamps.addLast(now)
            val cutoff = now - 1000L
            while (frameTimestamps.isNotEmpty() && frameTimestamps.first() < cutoff) {
                frameTimestamps.removeFirst()
            }
            _stats.value = RfbStats(
                fps = frameTimestamps.size,
                rttMs = lastRttMs,
                width = fbWidth,
                height = fbHeight
            )
        }
    }

    private fun allocateFramebuffer(width: Int, height: Int) {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        synchronized(bitmapLock) {
            val existing = framebuffer
            if (existing != null && existing.width == safeW && existing.height == safeH) return
            val next = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
            next.eraseColor(Color.BLACK)
            framebuffer = next
            framebufferCanvas = Canvas(next)
            existing?.recycle()
        }
        fbWidth = safeW
        fbHeight = safeH
    }

    private fun decodeRaw(input: WebSocketBinaryStream, x: Int, y: Int, w: Int, h: Int) {
        val raw = input.readBytes(w * h * 4)
        val pixels = bgrxToArgb(raw, w * h)
        writePixels(pixels, x, y, w, h)
    }

    private fun decodeCopyRect(input: WebSocketBinaryStream, x: Int, y: Int, w: Int, h: Int) {
        val srcX = input.readU16()
        val srcY = input.readU16()
        synchronized(bitmapLock) {
            val bmp = framebuffer ?: return
            if (srcX + w > bmp.width || srcY + h > bmp.height) return
            if (x + w > bmp.width || y + h > bmp.height) return
            if (w <= 0 || h <= 0) return
            val buf = IntArray(w * h)
            bmp.getPixels(buf, 0, w, srcX, srcY, w, h)
            bmp.setPixels(buf, 0, w, x, y, w, h)
        }
    }

    private fun decodeZlib(input: WebSocketBinaryStream, x: Int, y: Int, w: Int, h: Int) {
        val compLen = input.readU32().toInt()
        val compressed = input.readBytes(compLen)
        val raw = inflateExact(zlibInflater, compressed, w * h * 4)
        val pixels = bgrxToArgb(raw, w * h)
        writePixels(pixels, x, y, w, h)
    }

    private fun decodeTight(input: WebSocketBinaryStream, x: Int, y: Int, w: Int, h: Int) {
        val compControl = input.readU8()
        for (i in 0 until 4) {
            if ((compControl and (1 shl i)) != 0) {
                tightInflaters[i].reset()
            }
        }

        val sub = (compControl ushr 4) and 0x0F
        when {
            sub == 0x08 -> {
                val rgb = input.readBytes(3)
                val color = (0xFF shl 24) or
                    ((rgb[0].toInt() and 0xFF) shl 16) or
                    ((rgb[1].toInt() and 0xFF) shl 8) or
                    (rgb[2].toInt() and 0xFF)
                synchronized(bitmapLock) {
                    val bmp = framebuffer ?: return
                    val canvas = framebufferCanvas ?: Canvas(bmp).also { framebufferCanvas = it }
                    if (w <= 0 || h <= 0 || x >= bmp.width || y >= bmp.height) return
                    val cw = minOf(w, bmp.width - x)
                    val ch = minOf(h, bmp.height - y)
                    fillPaint.color = color
                    canvas.drawRect(x.toFloat(), y.toFloat(), (x + cw).toFloat(), (y + ch).toFloat(), fillPaint)
                }
            }

            sub == 0x09 || sub == 0x0A -> {
                val len = input.readCompactLength()
                if (len <= 0) return
                var buf = tightJpegBuffer
                if (buf.size < len) {
                    buf = ByteArray(maxOf(len, buf.size * 2, 16 * 1024))
                    tightJpegBuffer = buf
                }
                input.readExact(buf, 0, len)

                synchronized(decodeLock) {
                    val neededBytes = w.toLong() * h.toLong() * 4L
                    val reusable = tightJpegScratch?.takeIf {
                        !it.isRecycled && it.isMutable && neededBytes in 1L..it.allocationByteCount.toLong()
                    }
                    tightJpegOptions.inBitmap = reusable
                    val decoded = try {
                        BitmapFactory.decodeByteArray(buf, 0, len, tightJpegOptions)
                    } catch (_: IllegalArgumentException) {
                        tightJpegOptions.inBitmap = null
                        BitmapFactory.decodeByteArray(buf, 0, len, tightJpegOptions)
                    } ?: return

                    if (decoded !== tightJpegScratch && decoded.isMutable && neededBytes > 0L) {
                        tightJpegScratch?.recycle()
                        tightJpegScratch = decoded
                    }
                    synchronized(bitmapLock) {
                        val bmp = framebuffer
                        if (bmp != null) {
                            val canvas = framebufferCanvas ?: Canvas(bmp).also { framebufferCanvas = it }
                            canvas.drawBitmap(decoded, x.toFloat(), y.toFloat(), null)
                        }
                    }
                    if (decoded !== tightJpegScratch) {
                        decoded.recycle()
                    }
                }
            }

            (sub and 0x08) == 0 -> {
                val streamId = sub and 0x03
                val filterId = if ((compControl and 0x40) != 0) input.readU8() else 0
                when (filterId) {
                    0 -> decodeTightCopy(input, streamId, x, y, w, h)
                    1 -> decodeTightPalette(input, streamId, x, y, w, h)
                    2 -> decodeTightGradient(input, streamId, x, y, w, h)
                    else -> throw IOException("Filter Tight tidak dikenal: $filterId")
                }
            }

            else -> throw IOException("Sub-encoding Tight tidak dikenal: $sub")
        }
    }

    private fun readTightData(input: WebSocketBinaryStream, streamId: Int, uncompressedLen: Int): ByteArray {
        if (uncompressedLen < 12) {
            return input.readBytes(uncompressedLen)
        }
        val compLen = input.readCompactLength()
        val compressed = input.readBytes(compLen)
        return inflateExact(tightInflaters[streamId], compressed, uncompressedLen)
    }

    private fun decodeTightCopy(
        input: WebSocketBinaryStream,
        streamId: Int,
        x: Int,
        y: Int,
        w: Int,
        h: Int
    ) {
        val count = w * h
        val data = readTightData(input, streamId, count * 3)
        val pixels = IntArray(count)
        var p = 0
        for (i in 0 until count) {
            val r = data[p].toInt() and 0xFF
            val g = data[p + 1].toInt() and 0xFF
            val b = data[p + 2].toInt() and 0xFF
            pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            p += 3
        }
        writePixels(pixels, x, y, w, h)
    }

    private fun decodeTightPalette(
        input: WebSocketBinaryStream,
        streamId: Int,
        x: Int,
        y: Int,
        w: Int,
        h: Int
    ) {
        val numColors = input.readU8() + 1
        val palBytes = input.readBytes(numColors * 3)
        val palette = IntArray(numColors)
        for (i in 0 until numColors) {
            val r = palBytes[i * 3].toInt() and 0xFF
            val g = palBytes[i * 3 + 1].toInt() and 0xFF
            val b = palBytes[i * 3 + 2].toInt() and 0xFF
            palette[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }

        val pixels = IntArray(w * h)
        if (numColors == 2) {
            val rowBytes = (w + 7) / 8
            val data = readTightData(input, streamId, rowBytes * h)
            for (row in 0 until h) {
                val rowOff = row * rowBytes
                val dstOff = row * w
                for (col in 0 until w) {
                    val byteVal = data[rowOff + (col ushr 3)].toInt() and 0xFF
                    val bit = (byteVal ushr (7 - (col and 7))) and 1
                    pixels[dstOff + col] = palette[bit]
                }
            }
        } else {
            val data = readTightData(input, streamId, w * h)
            for (i in pixels.indices) {
                val idx = data[i].toInt() and 0xFF
                pixels[i] = if (idx < numColors) palette[idx] else Color.BLACK
            }
        }
        writePixels(pixels, x, y, w, h)
    }

    private fun decodeTightGradient(
        input: WebSocketBinaryStream,
        streamId: Int,
        x: Int,
        y: Int,
        w: Int,
        h: Int
    ) {
        val data = readTightData(input, streamId, w * h * 3)
        val pixels = IntArray(w * h)
        var prevRow = IntArray(w * 3)
        var curRow = IntArray(w * 3)
        var src = 0

        for (row in 0 until h) {
            for (col in 0 until w) {
                val base = col * 3
                for (ch in 0 until 3) {
                    val delta = data[src++].toInt() and 0xFF
                    val est = when {
                        row == 0 && col == 0 -> 0
                        row == 0 -> curRow[base - 3 + ch]
                        col == 0 -> prevRow[base + ch]
                        else -> (prevRow[base + ch] + curRow[base - 3 + ch] - prevRow[base - 3 + ch])
                            .coerceIn(0, 255)
                    }
                    curRow[base + ch] = (est + delta) and 0xFF
                }
                pixels[row * w + col] = (0xFF shl 24) or
                    (curRow[base] shl 16) or
                    (curRow[base + 1] shl 8) or
                    curRow[base + 2]
            }
            val tmp = prevRow
            prevRow = curRow
            curRow = tmp
        }
        writePixels(pixels, x, y, w, h)
    }

    private fun inflateExact(inflater: Inflater, compressed: ByteArray, expectedLen: Int): ByteArray {
        val out = ByteArray(expectedLen)
        inflater.setInput(compressed)
        var total = 0
        while (total < expectedLen) {
            val n = inflater.inflate(out, total, expectedLen - total)
            if (n > 0) {
                total += n
            } else if (inflater.needsInput() || inflater.finished() || inflater.needsDictionary()) {
                break
            }
        }
        return out
    }

    private fun bgrxToArgb(raw: ByteArray, count: Int): IntArray {
        val pixels = IntArray(count)
        var p = 0
        for (i in 0 until count) {
            val b = raw[p].toInt() and 0xFF
            val g = raw[p + 1].toInt() and 0xFF
            val r = raw[p + 2].toInt() and 0xFF
            pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            p += 4
        }
        return pixels
    }

    private fun writePixels(pixels: IntArray, x: Int, y: Int, w: Int, h: Int) {
        synchronized(bitmapLock) {
            val bmp = framebuffer ?: return
            if (w <= 0 || h <= 0 || x >= bmp.width || y >= bmp.height) return
            val cw = minOf(w, bmp.width - x)
            val ch = minOf(h, bmp.height - y)
            bmp.setPixels(pixels, 0, w, x, y, cw, ch)
        }
    }

    private fun renderToSurface() {
        synchronized(surfaceLock) {
            val holder = surfaceHolder ?: return
            val surface = holder.surface ?: return
            if (!surface.isValid) return
            val canvas = try {
                holder.lockCanvas()
            } catch (_: Exception) {
                return
            } ?: return
            try {
                canvas.drawColor(Color.BLACK)
                synchronized(bitmapLock) {
                    val bmp = framebuffer ?: return@synchronized
                    srcRect.set(0, 0, bmp.width, bmp.height)
                    computeDestRect(canvas.width, canvas.height, bmp.width, bmp.height, dstRect)
                    canvas.drawBitmap(bmp, srcRect, dstRect, paint)
                }
            } finally {
                runCatching { holder.unlockCanvasAndPost(canvas) }
            }
        }
    }

    private fun computeDestRect(viewW: Int, viewH: Int, imgW: Int, imgH: Int, out: Rect) {
        if (viewW <= 0 || viewH <= 0 || imgW <= 0 || imgH <= 0) {
            out.set(0, 0, viewW, viewH)
            return
        }
        if (displayMode == DisplayMode.STRETCH) {
            out.set(0, 0, viewW, viewH)
            return
        }
        val viewAspect = viewW.toFloat() / viewH.toFloat()
        val imgAspect = imgW.toFloat() / imgH.toFloat()
        if (imgAspect > viewAspect) {
            val scaledH = (viewW / imgAspect).roundToInt()
            val top = (viewH - scaledH) / 2
            out.set(0, top, viewW, top + scaledH)
        } else {
            val scaledW = (viewH * imgAspect).roundToInt()
            val left = (viewW - scaledW) / 2
            out.set(left, 0, left + scaledW, viewH)
        }
    }

    fun viewToFramebuffer(viewX: Float, viewY: Float, viewW: Int, viewH: Int): Pair<Int, Int> {
        val w = fbWidth.coerceAtLeast(1)
        val h = fbHeight.coerceAtLeast(1)
        val rect = Rect()
        computeDestRect(viewW, viewH, w, h, rect)
        val rw = rect.width().coerceAtLeast(1)
        val rh = rect.height().coerceAtLeast(1)
        val fx = (((viewX - rect.left) / rw) * (w - 1)).roundToInt().coerceIn(0, w - 1)
        val fy = (((viewY - rect.top) / rh) * (h - 1)).roundToInt().coerceIn(0, h - 1)
        return fx to fy
    }

    fun framebufferSize(): Pair<Int, Int> = fbWidth to fbHeight

    fun sendKeyEvent(keysym: Int, down: Boolean) {
        if (!connected.get()) return
        synchronized(inputLock) {
            if (down) heldKeys.add(keysym) else heldKeys.remove(keysym)
        }
        val msg = ByteArray(8)
        msg[0] = 4 // KeyEvent
        msg[1] = if (down) 1 else 0
        writeS32(msg, 4, keysym)
        sendRaw(msg)
    }

    fun sendText(text: String) {
        if (!connected.get() || text.isEmpty()) return
        scope.launch {
            for (ch in text) {
                val keysym = X11Keysyms.fromChar(ch)
                sendKeyEvent(keysym, true)
                delay(12)
                sendKeyEvent(keysym, false)
                delay(12)
            }
        }
    }

    fun sendPointerEvent(buttonMask: Int, x: Int, y: Int) {
        if (!connected.get()) return
        val maxX = (fbWidth - 1).coerceAtLeast(0)
        val maxY = (fbHeight - 1).coerceAtLeast(0)
        val cx = x.coerceIn(0, maxX)
        val cy = y.coerceIn(0, maxY)
        synchronized(inputLock) {
            currentButtonMask = buttonMask
            lastPointerX = cx
            lastPointerY = cy
        }
        sendPointerWire(buttonMask, cx, cy)
    }

    fun movePointer(x: Int, y: Int) {
        val mask = synchronized(inputLock) { currentButtonMask }
        sendPointerEvent(mask, x, y)
    }

    fun setMouseButtonBit(maskBit: Int, down: Boolean, x: Int? = null, y: Int? = null) {
        if (!connected.get()) return
        val maxX = (fbWidth - 1).coerceAtLeast(0)
        val maxY = (fbHeight - 1).coerceAtLeast(0)
        val (mask, px, py) = synchronized(inputLock) {
            val nextMask = if (down) currentButtonMask or maskBit else currentButtonMask and maskBit.inv()
            val nx = (x ?: lastPointerX).coerceIn(0, maxX)
            val ny = (y ?: lastPointerY).coerceIn(0, maxY)
            currentButtonMask = nextMask
            lastPointerX = nx
            lastPointerY = ny
            Triple(nextMask, nx, ny)
        }
        sendPointerWire(mask, px, py)
    }

    fun currentPointerPosition(): Pair<Int, Int> = synchronized(inputLock) {
        lastPointerX to lastPointerY
    }

    fun releaseAllInputs() {
        val keysToRelease: List<Int>
        val px: Int
        val py: Int
        val hadButtons: Boolean
        synchronized(inputLock) {
            keysToRelease = heldKeys.toList()
            heldKeys.clear()
            hadButtons = currentButtonMask != 0
            currentButtonMask = 0
            px = lastPointerX
            py = lastPointerY
        }
        for (k in keysToRelease) {
            val msg = ByteArray(8)
            msg[0] = 4
            msg[1] = 0
            writeS32(msg, 4, k)
            sendRaw(msg)
        }
        if (hadButtons) {
            sendPointerWire(0, px, py)
        }
    }

    private fun sendPointerWire(buttonMask: Int, x: Int, y: Int) {
        val msg = ByteArray(6)
        msg[0] = 5 // PointerEvent
        msg[1] = (buttonMask and 0xFF).toByte()
        writeU16(msg, 2, x)
        writeU16(msg, 4, y)
        sendRaw(msg)
    }

    private fun sendRaw(bytes: ByteArray) {
        val ws = webSocket ?: return
        synchronized(sendLock) {
            ws.send(bytes.toByteString())
        }
    }

    private fun resetInflaters() {
        zlibInflater.reset()
        for (inf in tightInflaters) inf.reset()
    }

    private fun releaseInflaters() {
        zlibInflater.end()
        for (inf in tightInflaters) inf.end()
    }

    private fun writeU16(buf: ByteArray, offset: Int, value: Int) {
        RfbProtocol.writeU16(buf, offset, value)
    }

    private fun writeS32(buf: ByteArray, offset: Int, value: Int) {
        RfbProtocol.writeS32(buf, offset, value)
    }
}
