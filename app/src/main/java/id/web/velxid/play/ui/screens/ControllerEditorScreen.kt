package id.web.velxid.play.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import id.web.velxid.play.data.ControlItem
import id.web.velxid.play.data.ControlKind
import id.web.velxid.play.data.DefaultLayouts
import id.web.velxid.play.data.GameType
import id.web.velxid.play.data.X11Keysyms
import id.web.velxid.play.ui.components.ControlButtonFace
import id.web.velxid.play.ui.components.JoystickFace
import id.web.velxid.play.ui.components.LandscapeImmersiveEffect
import id.web.velxid.play.ui.components.SegmentedSelector
import id.web.velxid.play.ui.theme.VelxidColors
import id.web.velxid.play.ui.theme.WatermarkStyle
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

private data class EditorBanner(
    val id: Long,
    val message: String,
    val isError: Boolean
)

private val BannerSuccessBg = Color(0xFF133A22)
private val BannerSuccessBorder = Color(0xFF2EA043)
private val BannerErrorBg = Color(0xFF3D161A)
private val BannerErrorBorder = Color(0xFFE5534B)
private val BannerText = Color(0xFFFFFFFF)

private const val TOOLBAR_HEIGHT_DP = 44f
private const val MIN_HITBOX_DP = 48f
private const val DRAG_SLOP_DP = 6f
private const val MIN_X = 0.04f
private const val MAX_X = 0.96f
private const val MIN_Y = 0.14f
private const val MAX_Y = 0.92f

@Composable
fun ControllerEditorScreen(
    initialGame: GameType,
    minecraftLayout: List<ControlItem>,
    robloxLayout: List<ControlItem>,
    onSave: (GameType, List<ControlItem>) -> Unit,
    onExportJson: (GameType, List<ControlItem>) -> String,
    onImportJson: (String) -> Result<Pair<GameType, List<ControlItem>>>,
    onBack: () -> Unit
) {
    LandscapeImmersiveEffect(keepScreenOn = false)

    val clipboard = LocalClipboardManager.current
    val density = LocalDensity.current
    val dragSlopPx = with(density) { DRAG_SLOP_DP.dp.toPx() }

    var activeGame by remember { mutableStateOf(initialGame) }
    var draft by remember {
        mutableStateOf(if (initialGame == GameType.MINECRAFT) minecraftLayout else robloxLayout)
    }
    var dirty by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var showMappingDialog by remember { mutableStateOf(false) }
    var banner by remember { mutableStateOf<EditorBanner?>(null) }
    var bannerVisible by remember { mutableStateOf(false) }
    var bannerNonce by remember { mutableLongStateOf(0L) }

    LaunchedEffect(minecraftLayout, robloxLayout) {
        if (!dirty) {
            draft = if (activeGame == GameType.MINECRAFT) minecraftLayout else robloxLayout
        }
    }

    LaunchedEffect(banner?.id) {
        val current = banner ?: return@LaunchedEffect
        bannerVisible = true
        delay(2600L)
        bannerVisible = false
        delay(220L)
        if (banner?.id == current.id) {
            banner = null
        }
    }

    val canvasSizeRef = rememberUpdatedState(canvasSize)
    val selectedItem = draft.firstOrNull { it.id == selectedId }

    fun showBanner(message: String, isError: Boolean = false) {
        bannerNonce += 1L
        banner = EditorBanner(
            id = bannerNonce,
            message = message,
            isError = isError
        )
    }

    fun updateItem(id: String, transform: (ControlItem) -> ControlItem) {
        dirty = true
        draft = draft.map { if (it.id == id) transform(it) else it }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VelxidColors.Background)
            .onSizeChanged { canvasSize = it }
    ) {
        // Dark alignment grid canvas — tapping empty space deselects the active control
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(0f)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = true)
                        selectedId = null
                    }
                }
        ) {
            val stepPx = 28.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(
                    color = VelxidColors.Border.copy(alpha = 0.45f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += stepPx
            }
            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = VelxidColors.Border.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
                y += stepPx
            }
            drawLine(
                color = VelxidColors.Emerald.copy(alpha = 0.22f),
                start = Offset(size.width / 2f, 0f),
                end = Offset(size.width / 2f, size.height),
                strokeWidth = 1.5f
            )
            drawLine(
                color = VelxidColors.Emerald.copy(alpha = 0.22f),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 1.5f
            )
        }

        // Draggable controls layer with generous minimum 48dp x 48dp touch hitboxes
        if (canvasSize.width > 0 && canvasSize.height > 0) {
            draft.forEach { item ->
                key(item.id) {
                    val itemRef = rememberUpdatedState(item)
                    val visualWDp = item.widthDp * item.scale
                    val visualHDp = item.heightDp * item.scale
                    val hitWDp = maxOf(visualWDp, MIN_HITBOX_DP)
                    val hitHDp = maxOf(visualHDp, MIN_HITBOX_DP)
                    val hitWPx = with(density) { hitWDp.dp.toPx() }
                    val hitHPx = with(density) { hitHDp.dp.toPx() }
                    val leftPx = (item.x * canvasSize.width - hitWPx / 2f).roundToInt()
                    val topPx = (item.y * canvasSize.height - hitHPx / 2f).roundToInt()
                    val isSelected = item.id == selectedId
                    val isDraggingThis = item.id == draggingId

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset { IntOffset(leftPx, topPx) }
                            .size(width = hitWDp.dp, height = hitHDp.dp)
                            .zIndex(if (isDraggingThis) 3f else if (isSelected) 2f else 1f)
                            .pointerInput(item.id) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    selectedId = item.id
                                    val pid = down.id
                                    var accumSlop = Offset.Zero
                                    var startedDrag = false

                                    fun applyDelta(delta: Offset) {
                                        val sz = canvasSizeRef.value
                                        if (sz.width <= 0 || sz.height <= 0) return
                                        val cur = itemRef.value
                                        val nx = (cur.x + delta.x / sz.width).coerceIn(MIN_X, MAX_X)
                                        val ny = (cur.y + delta.y / sz.height).coerceIn(MIN_Y, MAX_Y)
                                        if (nx != cur.x || ny != cur.y) {
                                            updateItem(cur.id) { it.copy(x = nx, y = ny) }
                                        }
                                    }

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == pid } ?: break
                                            if (!change.pressed) {
                                                change.consume()
                                                break
                                            }
                                            val step = change.positionChange()
                                            if (step != Offset.Zero) {
                                                change.consume()
                                                if (!startedDrag) {
                                                    accumSlop += step
                                                    if (accumSlop.getDistance() >= dragSlopPx) {
                                                        startedDrag = true
                                                        draggingId = item.id
                                                        applyDelta(accumSlop)
                                                    }
                                                } else {
                                                    applyDelta(step)
                                                }
                                            }
                                        }
                                    } finally {
                                        if (draggingId == item.id) {
                                            draggingId = null
                                        }
                                    }
                                }
                            }
                    ) {
                        if (item.kind == ControlKind.JOYSTICK) {
                            JoystickFace(
                                item = item,
                                knobOffset = Offset.Zero,
                                active = isDraggingThis,
                                selected = isSelected,
                                dimmed = !item.visible
                            )
                        } else {
                            ControlButtonFace(
                                item = item,
                                active = isDraggingThis,
                                selected = isSelected,
                                dimmed = !item.visible
                            )
                        }
                    }
                }
            }
        }

        // Slim 44dp top editor toolbar with velxid header
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(TOOLBAR_HEIGHT_DP.dp)
                .zIndex(10f)
                .background(VelxidColors.Surface)
                .border(1.dp, VelxidColors.Border)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(30.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Kembali",
                    tint = VelxidColors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "Editor Kontrol",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = VelxidColors.TextPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(text = "velxid", style = WatermarkStyle, maxLines = 1, softWrap = false)
            Spacer(modifier = Modifier.width(4.dp))
            SegmentedSelector(
                items = GameType.entries,
                selected = activeGame,
                labelOf = { it.displayName },
                onSelect = {
                    activeGame = it
                    draft = if (it == GameType.MINECRAFT) minecraftLayout else robloxLayout
                    dirty = false
                    selectedId = null
                    draggingId = null
                },
                modifier = Modifier.width(156.dp)
            )
            Spacer(modifier = Modifier.weight(1f))

            ToolbarChip(
                icon = Icons.Outlined.ContentCopy,
                label = "Ekspor",
                onClick = {
                    val json = onExportJson(activeGame, draft)
                    clipboard.setText(AnnotatedString(json))
                    showBanner("Kode tata letak berhasil disalin")
                }
            )
            ToolbarChip(
                icon = Icons.Outlined.ContentPaste,
                label = "Impor",
                onClick = {
                    val raw = clipboard.getText()?.text
                    if (raw.isNullOrBlank()) {
                        showBanner(
                            "Clipboard kosong atau format tata letak tidak valid",
                            isError = true
                        )
                    } else {
                        val res = onImportJson(raw)
                        res.onSuccess { (game, controls) ->
                            activeGame = game
                            draft = controls
                            dirty = true
                            selectedId = null
                            draggingId = null
                            showBanner("Tata letak berhasil ditempel — ketuk Simpan")
                        }.onFailure {
                            showBanner(
                                "Clipboard kosong atau format tata letak tidak valid",
                                isError = true
                            )
                        }
                    }
                }
            )
            ToolbarChip(
                icon = Icons.Outlined.RestartAlt,
                label = "Reset",
                onClick = {
                    draft = DefaultLayouts.forGame(activeGame)
                    dirty = true
                    selectedId = null
                    draggingId = null
                    showBanner("Posisi tombol dikembalikan ke bawaan")
                }
            )
            val saveShape = RoundedCornerShape(4.dp)
            Row(
                modifier = Modifier
                    .height(28.dp)
                    .clip(saveShape)
                    .background(VelxidColors.Emerald)
                    .clickable {
                        onSave(activeGame, draft)
                        dirty = false
                        showBanner("Tata letak berhasil disimpan")
                    }
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Save,
                    contentDescription = "Simpan",
                    tint = VelxidColors.Background,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Simpan",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = VelxidColors.Background,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Smart non-overlapping floating inspector bar (hidden while actively dragging)
        if (selectedItem != null && draggingId == null) {
            val anchorTop = selectedItem.y > 0.50f
            val shape = RoundedCornerShape(6.dp)
            Row(
                modifier = Modifier
                    .align(if (anchorTop) Alignment.TopCenter else Alignment.BottomCenter)
                    .padding(
                        top = if (anchorTop) (TOOLBAR_HEIGHT_DP + 6f).dp else 0.dp,
                        bottom = if (anchorTop) 0.dp else 10.dp,
                        start = 12.dp,
                        end = 12.dp
                    )
                    .zIndex(15f)
                    .clip(shape)
                    .background(VelxidColors.Surface.copy(alpha = 0.97f))
                    .border(1.dp, VelxidColors.Amber.copy(alpha = 0.75f), shape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column {
                    Text(
                        text = selectedItem.label,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = VelxidColors.Amber,
                        maxLines = 1
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f, %.2f", selectedItem.x, selectedItem.y),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = VelxidColors.TextMuted,
                        maxLines = 1
                    )
                }

                Column(modifier = Modifier.width(116.dp)) {
                    Text(
                        text = String.format(Locale.US, "Ukuran %.2fx", selectedItem.scale),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = VelxidColors.TextMuted,
                        maxLines = 1
                    )
                    Slider(
                        value = selectedItem.scale,
                        onValueChange = { v ->
                            updateItem(selectedItem.id) { it.copy(scale = v.coerceIn(0.6f, 1.6f)) }
                        },
                        valueRange = 0.6f..1.6f,
                        modifier = Modifier.height(24.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = VelxidColors.Emerald,
                            activeTrackColor = VelxidColors.Emerald,
                            inactiveTrackColor = VelxidColors.Border
                        )
                    )
                }

                Column(modifier = Modifier.width(116.dp)) {
                    Text(
                        text = "Transparansi ${(selectedItem.alpha * 100).roundToInt()}%",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = VelxidColors.TextMuted,
                        maxLines = 1
                    )
                    Slider(
                        value = selectedItem.alpha,
                        onValueChange = { v ->
                            updateItem(selectedItem.id) { it.copy(alpha = v.coerceIn(0.2f, 1.0f)) }
                        },
                        valueRange = 0.2f..1.0f,
                        modifier = Modifier.height(24.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = VelxidColors.Emerald,
                            activeTrackColor = VelxidColors.Emerald,
                            inactiveTrackColor = VelxidColors.Border
                        )
                    )
                }

                ToolbarChip(
                    icon = if (selectedItem.visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                    label = if (selectedItem.visible) "Tampil" else "Sembunyi",
                    onClick = { updateItem(selectedItem.id) { it.copy(visible = !it.visible) } }
                )

                if (selectedItem.kind == ControlKind.BUTTON) {
                    val mapShape = RoundedCornerShape(4.dp)
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(mapShape)
                            .background(VelxidColors.Card)
                            .border(1.dp, VelxidColors.Border, mapShape)
                            .clickable { showMappingDialog = true }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Key: ${selectedItem.action.label}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = VelxidColors.TextPrimary,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(mapShape)
                            .background(if (selectedItem.latch) VelxidColors.AmberDim else VelxidColors.Card)
                            .border(
                                1.dp,
                                if (selectedItem.latch) VelxidColors.Amber else VelxidColors.Border,
                                mapShape
                            )
                            .clickable { updateItem(selectedItem.id) { it.copy(latch = !it.latch) } }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (selectedItem.latch) "Toggle" else "Tahan",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = VelxidColors.TextPrimary,
                            maxLines = 1
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(VelxidColors.Card)
                        .border(1.dp, VelxidColors.Border, RoundedCornerShape(4.dp))
                        .clickable { selectedId = null },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Tutup inspektor",
                        tint = VelxidColors.TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // High-contrast floating status pill at highest z-index (never truncated or obscured)
        AnimatedVisibility(
            visible = bannerVisible && banner != null,
            enter = fadeIn(animationSpec = tween(durationMillis = 150)),
            exit = fadeOut(animationSpec = tween(durationMillis = 200)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = (TOOLBAR_HEIGHT_DP + 8f).dp, start = 16.dp, end = 16.dp)
                .zIndex(25f)
        ) {
            banner?.let { current ->
                val pillShape = RoundedCornerShape(6.dp)
                val bg = if (current.isError) BannerErrorBg else BannerSuccessBg
                val border = if (current.isError) BannerErrorBorder else BannerSuccessBorder
                val icon = if (current.isError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle
                Row(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .clip(pillShape)
                        .background(bg)
                        .border(1.5.dp, border, pillShape)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = border,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = current.message,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BannerText,
                        softWrap = true
                    )
                }
            }
        }
    }

    if (showMappingDialog && selectedItem != null && selectedItem.kind == ControlKind.BUTTON) {
        AlertDialog(
            onDismissRequest = { showMappingDialog = false },
            containerColor = VelxidColors.Surface,
            title = {
                Text(
                    text = "Mapping Tombol: ${selectedItem.label}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = VelxidColors.TextPrimary
                )
            },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.heightIn(max = 220.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(X11Keysyms.mappableActions) { action ->
                        val isCurrent = action == selectedItem.action
                        val chipShape = RoundedCornerShape(4.dp)
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(chipShape)
                                .background(if (isCurrent) VelxidColors.EmeraldDim else VelxidColors.Card)
                                .border(
                                    1.dp,
                                    if (isCurrent) VelxidColors.Emerald else VelxidColors.Border,
                                    chipShape
                                )
                                .clickable {
                                    updateItem(selectedItem.id) { it.copy(action = action) }
                                    showMappingDialog = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = action.label,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = VelxidColors.TextPrimary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMappingDialog = false }) {
                    Text("Tutup", color = VelxidColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun ToolbarChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(shape)
            .background(VelxidColors.Card)
            .border(1.dp, VelxidColors.Border, shape)
            .clickable { onClick() }
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = VelxidColors.TextPrimary,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = VelxidColors.TextPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}
