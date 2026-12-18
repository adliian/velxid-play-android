package id.web.velxid.play.ui.screens

import android.os.SystemClock
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.KeyboardReturn
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.VideogameAsset
import androidx.compose.material.icons.outlined.VideogameAssetOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.web.velxid.play.data.AppSettings
import id.web.velxid.play.data.ControlAction
import id.web.velxid.play.data.ControlItem
import id.web.velxid.play.data.ControlKind
import id.web.velxid.play.data.DisplayMode
import id.web.velxid.play.data.GameType
import id.web.velxid.play.data.QualityPreset
import id.web.velxid.play.data.SessionConfig
import id.web.velxid.play.data.TouchMode
import id.web.velxid.play.data.X11Keysyms
import id.web.velxid.play.ui.components.ControlButtonFace
import id.web.velxid.play.ui.components.FlatPanel
import id.web.velxid.play.ui.components.JoystickFace
import id.web.velxid.play.ui.components.LandscapeImmersiveEffect
import id.web.velxid.play.ui.components.SegmentedSelector
import id.web.velxid.play.ui.components.rememberHapticTrigger
import id.web.velxid.play.ui.theme.VelxidColors
import id.web.velxid.play.vnc.RfbClient
import id.web.velxid.play.vnc.RfbState
import id.web.velxid.play.vnc.RfbStats
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

private data class TapRing(val id: Long, val position: Offset)

private const val MIN_KEY_HOLD_MS = 50L

@Composable
fun PlayScreen(
    session: SessionConfig,
    settings: AppSettings,
    controls: List<ControlItem>,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenEditor: () -> Unit,
    onExit: () -> Unit
) {
    LandscapeImmersiveEffect(keepScreenOn = settings.keepScreenAwake)

    val client = remember { RfbClient() }
    val rfbState by client.state.collectAsState()
    val stats by client.stats.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptic = rememberHapticTrigger(settings.hapticFeedback)

    var touchMode by remember { mutableStateOf(TouchMode.AUTO) }
    var hudExpanded by remember { mutableStateOf(true) }
    var gamepadVisible by remember { mutableStateOf(true) }
    var showKeyboard by remember { mutableStateOf(false) }
    var showQuickSettings by remember { mutableStateOf(false) }
    var activeQuality by remember { mutableStateOf(settings.defaultQuality) }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var tapRing by remember { mutableStateOf<TapRing?>(null) }
    var reconnectNonce by remember { mutableIntStateOf(0) }

    val sensitivityState = rememberUpdatedState(settings.sensitivityFor(session.game))
    val invertYState = rememberUpdatedState(settings.invertY)
    val deadzoneState = rememberUpdatedState(settings.joystickDeadzone)
    val viewSizeState = rememberUpdatedState(viewSize)
    val tapSlopPx = with(density) { 10.dp.toPx() }

    LaunchedEffect(settings.displayMode) {
        client.setDisplayMode(settings.displayMode)
    }

    LaunchedEffect(settings.defaultQuality) {
        activeQuality = settings.defaultQuality
    }

    LaunchedEffect(session.host, session.password, reconnectNonce) {
        client.setDisplayMode(settings.displayMode)
        client.connect(session.host, session.password, activeQuality)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                client.releaseAllInputs()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            client.destroy()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { viewSize = it }
    ) {
        // Zero-recomposition SurfaceView for VNC frame rendering
        AndroidView(
            factory = { ctx ->
                SurfaceView(ctx).apply {
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) {
                            client.attachSurface(holder)
                        }

                        override fun surfaceChanged(
                            holder: SurfaceHolder,
                            format: Int,
                            width: Int,
                            height: Int
                        ) {
                            client.attachSurface(holder)
                        }

                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            client.detachSurface(holder)
                        }
                    })
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Subtle non-touchable in-game corner watermark (28% opacity)
        Text(
            text = "velxid",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            letterSpacing = 1.5.sp,
            color = VelxidColors.TextPrimary.copy(alpha = 0.28f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 6.dp)
        )

        // Smart touch camera / tap / cursor layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(touchMode, session.game) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        val pointerId = down.id
                        val downPos = down.position
                        val downTime = SystemClock.uptimeMillis()
                        var lastPos = downPos
                        var isDragging = false
                        var accumDx = 0f
                        var accumDy = 0f
                        var lastSendMs = 0L
                        var rbxX = 0
                        var rbxY = 0
                        var lastCursorX = 0
                        var lastCursorY = 0

                        if (touchMode == TouchMode.CURSOR) {
                            val sz = viewSizeState.value
                            val (fx, fy) = client.viewToFramebuffer(downPos.x, downPos.y, sz.width, sz.height)
                            lastCursorX = fx
                            lastCursorY = fy
                            client.setMouseButtonBit(X11Keysyms.MOUSE_LMB, true, fx, fy)
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            if (change.position != lastPos) {
                                val delta = change.position - lastPos
                                lastPos = change.position
                                change.consume()

                                if (touchMode == TouchMode.CURSOR) {
                                    val sz = viewSizeState.value
                                    val (fx, fy) = client.viewToFramebuffer(
                                        change.position.x,
                                        change.position.y,
                                        sz.width,
                                        sz.height
                                    )
                                    lastCursorX = fx
                                    lastCursorY = fy
                                    client.movePointer(fx, fy)
                                } else {
                                    if (!isDragging && (change.position - downPos).getDistance() >= tapSlopPx) {
                                        isDragging = true
                                        val (fbW, fbH) = client.framebufferSize()
                                        val cx = fbW / 2
                                        val cy = fbH / 2
                                        if (session.game == GameType.ROBLOX) {
                                            rbxX = cx
                                            rbxY = cy
                                            client.setMouseButtonBit(X11Keysyms.MOUSE_RMB, true, cx, cy)
                                        } else {
                                            client.movePointer(cx, cy)
                                        }
                                        lastSendMs = SystemClock.uptimeMillis()
                                    }

                                    if (isDragging) {
                                        val sens = sensitivityState.value * 0.65f
                                        val ySign = if (invertYState.value) -1f else 1f
                                        accumDx += delta.x * sens
                                        accumDy += delta.y * sens * ySign
                                        val now = SystemClock.uptimeMillis()
                                        val (fbW, fbH) = client.framebufferSize()
                                        if (fbW > 0 && fbH > 0) {
                                            val cx = fbW / 2
                                            val cy = fbH / 2
                                            if (session.game == GameType.MINECRAFT) {
                                                if (now - lastSendMs >= 65L) {
                                                    val sx = accumDx.roundToInt()
                                                    val sy = accumDy.roundToInt()
                                                    if (sx != 0 || sy != 0) {
                                                        client.movePointer(cx + sx, cy + sy)
                                                    }
                                                    accumDx = 0f
                                                    accumDy = 0f
                                                    lastSendMs = now
                                                }
                                            } else {
                                                val sx = accumDx.roundToInt()
                                                val sy = accumDy.roundToInt()
                                                if (sx != 0 || sy != 0) {
                                                    val margin = 48
                                                    var nx = rbxX + sx
                                                    var ny = rbxY + sy
                                                    if (nx < margin || nx > fbW - margin || ny < margin || ny > fbH - margin) {
                                                        client.setMouseButtonBit(X11Keysyms.MOUSE_RMB, false, rbxX, rbxY)
                                                        client.setMouseButtonBit(X11Keysyms.MOUSE_RMB, true, cx, cy)
                                                        nx = (cx + sx).coerceIn(1, fbW - 1)
                                                        ny = (cy + sy).coerceIn(1, fbH - 1)
                                                    }
                                                    rbxX = nx
                                                    rbxY = ny
                                                    client.movePointer(rbxX, rbxY)
                                                    accumDx = 0f
                                                    accumDy = 0f
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Pointer released
                        if (touchMode == TouchMode.CURSOR) {
                            client.setMouseButtonBit(X11Keysyms.MOUSE_LMB, false, lastCursorX, lastCursorY)
                        } else if (!isDragging && SystemClock.uptimeMillis() - downTime < 220L) {
                            val sz = viewSizeState.value
                            val (fx, fy) = client.viewToFramebuffer(downPos.x, downPos.y, sz.width, sz.height)
                            tapRing = TapRing(SystemClock.uptimeMillis(), downPos)
                            scope.launch {
                                client.setMouseButtonBit(X11Keysyms.MOUSE_LMB, true, fx, fy)
                                delay(28L)
                                client.setMouseButtonBit(X11Keysyms.MOUSE_LMB, false, fx, fy)
                            }
                        } else if (isDragging) {
                            if (session.game == GameType.ROBLOX) {
                                client.setMouseButtonBit(X11Keysyms.MOUSE_RMB, false, rbxX, rbxY)
                            } else {
                                val (fbW, fbH) = client.framebufferSize()
                                val sx = accumDx.roundToInt()
                                val sy = accumDy.roundToInt()
                                if (fbW > 0 && fbH > 0 && (sx != 0 || sy != 0)) {
                                    client.movePointer(fbW / 2 + sx, fbH / 2 + sy)
                                }
                            }
                        }
                    }
                }
        )

        // Tap feedback ring (180ms)
        tapRing?.let { ring ->
            TapRingEffect(
                ring = ring,
                onFinished = {
                    if (tapRing?.id == ring.id) tapRing = null
                }
            )
        }

        // Multi-touch virtual gamepad overlay
        if (gamepadVisible && viewSize.width > 0 && viewSize.height > 0) {
            controls.filter { it.visible }.forEach { item ->
                key(item.id) {
                    val wPx = with(density) { (item.widthDp * item.scale).dp.toPx() }
                    val hPx = with(density) { (item.heightDp * item.scale).dp.toPx() }
                    val leftPx = (item.x * viewSize.width - wPx / 2f).roundToInt()
                    val topPx = (item.y * viewSize.height - hPx / 2f).roundToInt()

                    if (item.kind == ControlKind.JOYSTICK) {
                        LiveJoystick(
                            item = item,
                            deadzoneProvider = { deadzoneState.value },
                            onWasdChange = { w, a, s, d ->
                                client.sendKeyEvent('w'.code, w)
                                client.sendKeyEvent('a'.code, a)
                                client.sendKeyEvent('s'.code, s)
                                client.sendKeyEvent('d'.code, d)
                            },
                            modifier = Modifier.offset { IntOffset(leftPx, topPx) }
                        )
                    } else {
                        LiveButton(
                            item = item,
                            onHaptic = haptic,
                            onStateChange = { down ->
                                when (val act = item.action) {
                                    is ControlAction.Key -> client.sendKeyEvent(act.keysym, down)
                                    is ControlAction.Mouse -> client.setMouseButtonBit(act.buttonMask, down)
                                    ControlAction.WasdJoystick -> Unit
                                }
                            },
                            modifier = Modifier.offset { IntOffset(leftPx, topPx) }
                        )
                    }
                }
            }
        }

        // Collapsible top HUD pill
        TopHudPill(
            state = rfbState,
            stats = stats,
            expanded = hudExpanded,
            touchMode = touchMode,
            gamepadVisible = gamepadVisible,
            onToggleExpand = { hudExpanded = !hudExpanded },
            onToggleTouchMode = {
                touchMode = if (touchMode == TouchMode.AUTO) TouchMode.CURSOR else TouchMode.AUTO
                haptic()
            },
            onToggleGamepad = {
                gamepadVisible = !gamepadVisible
                if (!gamepadVisible) client.releaseAllInputs()
                haptic()
            },
            onToggleKeyboard = {
                showKeyboard = !showKeyboard
                if (showKeyboard) showQuickSettings = false
            },
            onToggleSettings = {
                showQuickSettings = !showQuickSettings
                if (showQuickSettings) showKeyboard = false
            },
            onDisconnect = {
                haptic()
                client.disconnect()
                onExit()
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
        )

        // Quick keyboard floating bar
        if (showKeyboard) {
            QuickKeyboardBar(
                onSendText = { text -> client.sendText(text) },
                onSendKey = { keysym ->
                    scope.launch {
                        client.sendKeyEvent(keysym, true)
                        delay(MIN_KEY_HOLD_MS)
                        client.sendKeyEvent(keysym, false)
                    }
                },
                onClose = { showKeyboard = false },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }

        // Live quick settings drawer
        if (showQuickSettings) {
            QuickSettingsDrawer(
                game = session.game,
                sensitivity = settings.sensitivityFor(session.game),
                quality = activeQuality,
                displayMode = settings.displayMode,
                onSensitivityChange = { value ->
                    onUpdateSettings { it.withSensitivity(session.game, value) }
                },
                onQualityChange = { preset ->
                    activeQuality = preset
                    client.setQuality(preset)
                    onUpdateSettings { it.copy(defaultQuality = preset) }
                },
                onDisplayModeChange = { mode ->
                    client.setDisplayMode(mode)
                    onUpdateSettings { it.copy(displayMode = mode) }
                },
                onOpenEditor = {
                    showQuickSettings = false
                    client.releaseAllInputs()
                    onOpenEditor()
                },
                onClose = { showQuickSettings = false },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(12.dp)
            )
        }

        // Connecting / error overlay
        when (val st = rfbState) {
            is RfbState.Connecting -> {
                StatusOverlay(
                    title = "Menghubungkan...",
                    detail = st.url,
                    isError = false,
                    onRetry = null,
                    onBack = {
                        client.disconnect()
                        onExit()
                    }
                )
            }

            is RfbState.Error -> {
                StatusOverlay(
                    title = "Koneksi Terputus",
                    detail = st.message,
                    isError = true,
                    onRetry = { reconnectNonce++ },
                    onBack = {
                        client.disconnect()
                        onExit()
                    }
                )
            }

            else -> Unit
        }
    }
}

@Composable
private fun LiveButton(
    item: ControlItem,
    onHaptic: () -> Unit,
    onStateChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    var latched by remember { mutableStateOf(false) }
    var sentDown by remember { mutableStateOf(false) }
    var releaseJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val onStateChangeRef = rememberUpdatedState(onStateChange)
    val onHapticRef = rememberUpdatedState(onHaptic)

    DisposableEffect(item.id, item.latch) {
        onDispose {
            releaseJob?.cancel()
            releaseJob = null
            if (sentDown || pressed || latched) {
                sentDown = false
                pressed = false
                latched = false
                onStateChangeRef.value(false)
            }
        }
    }

    ControlButtonFace(
        item = item,
        active = if (item.latch) latched else pressed,
        modifier = modifier.pointerInput(item.id, item.latch) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                onHapticRef.value()
                var downAtMs = 0L
                if (item.latch) {
                    releaseJob?.cancel()
                    releaseJob = null
                    val next = !latched
                    latched = next
                    sentDown = next
                    onStateChangeRef.value(next)
                } else {
                    if (releaseJob != null) {
                        releaseJob?.cancel()
                        releaseJob = null
                        if (sentDown) {
                            sentDown = false
                            onStateChangeRef.value(false)
                        }
                    }
                    downAtMs = SystemClock.uptimeMillis()
                    pressed = true
                    sentDown = true
                    onStateChangeRef.value(true)
                }
                val pid = down.id
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == pid } ?: break
                    if (!change.pressed) {
                        change.consume()
                        break
                    }
                    change.consume()
                }
                if (!item.latch) {
                    pressed = false
                    val elapsed = SystemClock.uptimeMillis() - downAtMs
                    val remaining = MIN_KEY_HOLD_MS - elapsed
                    if (remaining > 0L) {
                        releaseJob?.cancel()
                        releaseJob = scope.launch {
                            delay(remaining)
                            if (sentDown) {
                                sentDown = false
                                onStateChangeRef.value(false)
                            }
                            releaseJob = null
                        }
                    } else if (sentDown) {
                        sentDown = false
                        onStateChangeRef.value(false)
                    }
                }
            }
        }
    )
}

@Composable
private fun LiveJoystick(
    item: ControlItem,
    deadzoneProvider: () -> Float,
    onWasdChange: (Boolean, Boolean, Boolean, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }
    var lastW by remember { mutableStateOf(false) }
    var lastA by remember { mutableStateOf(false) }
    var lastS by remember { mutableStateOf(false) }
    var lastD by remember { mutableStateOf(false) }
    val deadzoneRef = rememberUpdatedState(deadzoneProvider)
    val callbackRef = rememberUpdatedState(onWasdChange)

    fun emitWasd(w: Boolean, a: Boolean, s: Boolean, d: Boolean) {
        if (w != lastW || a != lastA || s != lastS || d != lastD) {
            lastW = w
            lastA = a
            lastS = s
            lastD = d
            callbackRef.value(w, a, s, d)
        }
    }

    DisposableEffect(item.id) {
        onDispose {
            if (lastW || lastA || lastS || lastD) {
                callbackRef.value(false, false, false, false)
            }
        }
    }

    JoystickFace(
        item = item,
        knobOffset = knob,
        active = active,
        modifier = modifier.pointerInput(item.id) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                val pid = down.id
                active = true
                val radius = (size.width.coerceAtMost(size.height) / 2f).coerceAtLeast(1f)
                val center = Offset(size.width / 2f, size.height / 2f)

                fun update(pos: Offset) {
                    val dx = pos.x - center.x
                    val dy = pos.y - center.y
                    val dist = hypot(dx, dy)
                    val clampedDist = dist.coerceAtMost(radius)
                    val nx = if (dist > 0f) (dx / dist) * (clampedDist / radius) else 0f
                    val ny = if (dist > 0f) (dy / dist) * (clampedDist / radius) else 0f
                    knob = Offset(nx, ny)
                    val dz = deadzoneRef.value().coerceIn(0.05f, 0.45f)
                    emitWasd(
                        w = ny < -dz,
                        a = nx < -dz,
                        s = ny > dz,
                        d = nx > dz
                    )
                }

                update(down.position)
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == pid } ?: break
                    if (!change.pressed) {
                        change.consume()
                        break
                    }
                    change.consume()
                    update(change.position)
                }
                active = false
                knob = Offset.Zero
                emitWasd(false, false, false, false)
            }
        }
    )
}

@Composable
private fun TapRingEffect(ring: TapRing, onFinished: () -> Unit) {
    val progress = remember(ring.id) { Animatable(0f) }
    LaunchedEffect(ring.id) {
        progress.animateTo(1f, animationSpec = tween(durationMillis = 180))
        onFinished()
    }
    val p = progress.value
    Canvas(modifier = Modifier.fillMaxSize()) {
        val radius = 10f + p * 34f
        drawCircle(
            color = VelxidColors.Emerald.copy(alpha = (1f - p) * 0.85f),
            radius = radius,
            center = ring.position,
            style = Stroke(width = 2.5f)
        )
    }
}

@Composable
private fun TopHudPill(
    state: RfbState,
    stats: RfbStats,
    expanded: Boolean,
    touchMode: TouchMode,
    gamepadVisible: Boolean,
    onToggleExpand: () -> Unit,
    onToggleTouchMode: () -> Unit,
    onToggleGamepad: () -> Unit,
    onToggleKeyboard: () -> Unit,
    onToggleSettings: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor = when (state) {
        is RfbState.Connected -> VelxidColors.Emerald
        is RfbState.Connecting -> VelxidColors.Amber
        else -> VelxidColors.Danger
    }
    val shape = RoundedCornerShape(6.dp)

    if (!expanded) {
        Row(
            modifier = modifier
                .clip(shape)
                .background(VelxidColors.Surface.copy(alpha = 0.88f))
                .border(1.dp, VelxidColors.Border, shape)
                .clickable { onToggleExpand() }
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
            Text(
                text = "${stats.fps} FPS",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = VelxidColors.TextMuted
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Buka HUD",
                tint = VelxidColors.TextMuted,
                modifier = Modifier.size(14.dp)
            )
        }
        return
    }

    Row(
        modifier = modifier
            .height(34.dp)
            .clip(shape)
            .background(VelxidColors.Surface.copy(alpha = 0.92f))
            .border(1.dp, VelxidColors.Border, shape)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
        Text(
            text = "${stats.fps} FPS  ${stats.rttMs} ms",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = VelxidColors.TextPrimary
        )

        val modeShape = RoundedCornerShape(4.dp)
        val isAuto = touchMode == TouchMode.AUTO
        val modeAccent = if (isAuto) VelxidColors.Emerald else VelxidColors.Amber
        val modeBg = if (isAuto) VelxidColors.EmeraldDim else VelxidColors.AmberDim
        Box(
            modifier = Modifier
                .clip(modeShape)
                .background(modeBg)
                .border(1.dp, modeAccent, modeShape)
                .clickable { onToggleTouchMode() }
                .padding(horizontal = 8.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isAuto) "Auto" else "Kursor",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = VelxidColors.TextPrimary
            )
        }

        HudIconButton(
            icon = if (gamepadVisible) Icons.Outlined.VideogameAsset else Icons.Outlined.VideogameAssetOff,
            description = "Toggle Gamepad",
            tint = if (gamepadVisible) VelxidColors.TextPrimary else VelxidColors.TextMuted,
            onClick = onToggleGamepad
        )
        HudIconButton(
            icon = Icons.Outlined.Keyboard,
            description = "Keyboard",
            tint = VelxidColors.TextPrimary,
            onClick = onToggleKeyboard
        )
        HudIconButton(
            icon = Icons.Outlined.Settings,
            description = "Pengaturan Cepat",
            tint = VelxidColors.TextPrimary,
            onClick = onToggleSettings
        )
        HudIconButton(
            icon = Icons.Outlined.PowerSettingsNew,
            description = "Putuskan",
            tint = VelxidColors.Danger,
            onClick = onDisconnect
        )
        HudIconButton(
            icon = Icons.Outlined.KeyboardArrowUp,
            description = "Sembunyikan HUD",
            tint = VelxidColors.TextMuted,
            onClick = onToggleExpand
        )
    }
}

@Composable
private fun HudIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun QuickKeyboardBar(
    onSendText: (String) -> Unit,
    onSendKey: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    val shape = RoundedCornerShape(6.dp)

    fun submit() {
        if (input.isNotEmpty()) {
            onSendText(input)
            input = ""
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth(0.78f)
            .clip(shape)
            .background(VelxidColors.Surface)
            .border(1.dp, VelxidColors.Border, shape)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(VelxidColors.Card)
                .border(1.dp, VelxidColors.Border, RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (input.isEmpty()) {
                Text(
                    text = "Ketik teks atau perintah...",
                    fontSize = 12.sp,
                    color = VelxidColors.Watermark
                )
            }
            BasicTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                textStyle = TextStyle(fontSize = 12.sp, color = VelxidColors.TextPrimary),
                cursorBrush = SolidColor(VelxidColors.Emerald),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { submit() }),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Box(
            modifier = Modifier
                .height(34.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(VelxidColors.Emerald)
                .clickable { submit() }
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Send,
                    contentDescription = "Kirim",
                    tint = VelxidColors.Background,
                    modifier = Modifier.size(14.dp)
                )
                Text("Kirim", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = VelxidColors.Background)
            }
        }

        SmallKeyChip(
            icon = Icons.AutoMirrored.Outlined.KeyboardReturn,
            label = "Enter",
            onClick = { onSendKey(X11Keysyms.RETURN) }
        )
        SmallKeyChip(
            icon = Icons.AutoMirrored.Outlined.Backspace,
            label = "Hapus",
            onClick = { onSendKey(X11Keysyms.BACKSPACE) }
        )
        IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Tutup",
                tint = VelxidColors.TextMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SmallKeyChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(shape)
            .background(VelxidColors.Card)
            .border(1.dp, VelxidColors.Border, shape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = VelxidColors.TextPrimary, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun QuickSettingsDrawer(
    game: GameType,
    sensitivity: Float,
    quality: QualityPreset,
    displayMode: DisplayMode,
    onSensitivityChange: (Float) -> Unit,
    onQualityChange: (QualityPreset) -> Unit,
    onDisplayModeChange: (DisplayMode) -> Unit,
    onOpenEditor: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    FlatPanel(
        modifier = modifier
            .width(280.dp)
            .fillMaxHeight(0.88f),
        background = VelxidColors.Surface,
        padding = 12.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Pengaturan Cepat (${game.shortTag})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = VelxidColors.TextPrimary
                )
                IconButton(onClick = onClose, modifier = Modifier.size(26.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Tutup",
                        tint = VelxidColors.TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = VelxidColors.Border)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sensitivitas Kamera", fontSize = 12.sp, color = VelxidColors.TextPrimary)
                    Text(
                        text = String.format(Locale.US, "%.2fx", sensitivity),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = VelxidColors.Emerald
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SmallKeyChip(Icons.Outlined.Remove, "Kurangi") {
                        onSensitivityChange(((sensitivity - 0.25f) * 4f).roundToInt() / 4f)
                    }
                    Slider(
                        value = sensitivity,
                        onValueChange = { raw ->
                            val snapped = (raw * 4f).roundToInt() / 4f
                            onSensitivityChange(snapped)
                        },
                        valueRange = 0.5f..12.0f,
                        steps = 45,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = VelxidColors.Emerald,
                            activeTrackColor = VelxidColors.Emerald,
                            inactiveTrackColor = VelxidColors.Border
                        )
                    )
                    SmallKeyChip(Icons.Outlined.Add, "Tambah") {
                        onSensitivityChange(((sensitivity + 0.25f) * 4f).roundToInt() / 4f)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Kualitas Grafik", fontSize = 12.sp, color = VelxidColors.TextPrimary)
                SegmentedSelector(
                    items = QualityPreset.entries,
                    selected = quality,
                    labelOf = { it.label },
                    onSelect = onQualityChange
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Tampilan Layar", fontSize = 12.sp, color = VelxidColors.TextPrimary)
                SegmentedSelector(
                    items = DisplayMode.entries,
                    selected = displayMode,
                    labelOf = { it.label },
                    onSelect = onDisplayModeChange
                )
            }

            HorizontalDivider(thickness = 1.dp, color = VelxidColors.Border)

            val btnShape = RoundedCornerShape(5.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(btnShape)
                    .background(VelxidColors.Card)
                    .border(1.dp, VelxidColors.Border, btnShape)
                    .clickable { onOpenEditor() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.SportsEsports,
                    contentDescription = null,
                    tint = VelxidColors.TextPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Buka Editor Kontrol", fontSize = 12.sp, color = VelxidColors.TextPrimary)
            }
        }
    }
}

@Composable
private fun StatusOverlay(
    title: String,
    detail: String,
    isError: Boolean,
    onRetry: (() -> Unit)?,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VelxidColors.Background.copy(alpha = 0.88f)),
        contentAlignment = Alignment.Center
    ) {
        FlatPanel(modifier = Modifier.width(340.dp), padding = 18.dp) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isError) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = VelxidColors.Danger,
                        modifier = Modifier.size(28.dp)
                    )
                } else {
                    CircularProgressIndicator(
                        color = VelxidColors.Emerald,
                        trackColor = VelxidColors.Border,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = VelxidColors.TextPrimary
                )
                Text(
                    text = detail,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = VelxidColors.TextMuted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val shape = RoundedCornerShape(5.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(shape)
                            .background(VelxidColors.Card)
                            .border(1.dp, VelxidColors.Border, shape)
                            .clickable { onBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Kembali", fontSize = 12.sp, color = VelxidColors.TextPrimary)
                    }
                    if (onRetry != null) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(shape)
                                .background(VelxidColors.Emerald)
                                .clickable { onRetry() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                tint = VelxidColors.Background,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "Coba Lagi",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = VelxidColors.Background
                            )
                        }
                    }
                }
            }
        }
    }
}
