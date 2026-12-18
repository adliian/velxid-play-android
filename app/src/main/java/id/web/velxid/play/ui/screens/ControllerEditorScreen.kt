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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import id.web.velxid.play.data.ControlAction
import id.web.velxid.play.data.ControlItem
import id.web.velxid.play.data.ControlKind
import id.web.velxid.play.data.DefaultLayouts
import id.web.velxid.play.data.GameType
import id.web.velxid.play.data.KeyBindingOption
import id.web.velxid.play.data.KeyCategory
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
    var showAddDialog by remember { mutableStateOf(false) }
    var showMappingDialog by remember { mutableStateOf(false) }
    var showLabelDialog by remember { mutableStateOf(false) }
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
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolbarChip(
                    icon = Icons.Outlined.Add,
                    label = "Tambah Tombol",
                    containerColor = VelxidColors.EmeraldDim,
                    borderColor = VelxidColors.Emerald,
                    onClick = { showAddDialog = true }
                )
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
                    ToolbarChip(
                        icon = Icons.Outlined.Edit,
                        label = "Label",
                        onClick = { showLabelDialog = true }
                    )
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
                    ToolbarChip(
                        icon = Icons.Outlined.Delete,
                        label = "Hapus",
                        containerColor = VelxidColors.DangerDim,
                        borderColor = VelxidColors.Danger,
                        onClick = {
                            val removedLabel = selectedItem.label
                            draft = DefaultLayouts.removeControl(draft, selectedItem.id)
                            dirty = true
                            selectedId = null
                            showBanner("Tombol \"$removedLabel\" dihapus")
                        }
                    )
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

    if (showAddDialog) {
        AddControlDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { action, label, isToggle ->
                val created = DefaultLayouts.createCustomButton(
                    existing = draft,
                    action = action,
                    rawLabel = label,
                    latch = isToggle
                )
                draft = DefaultLayouts.addCustomControl(draft, created)
                dirty = true
                selectedId = created.id
                showAddDialog = false
                showBanner("Tombol \"${created.label}\" ditambahkan")
            }
        )
    }

    if (showMappingDialog && selectedItem != null && selectedItem.kind == ControlKind.BUTTON) {
        KeyPickerDialog(
            title = "Ganti Tombol: ${selectedItem.label}",
            currentAction = selectedItem.action,
            onDismiss = { showMappingDialog = false },
            onSelect = { action ->
                updateItem(selectedItem.id) { it.copy(action = action) }
                showMappingDialog = false
            }
        )
    }

    if (showLabelDialog && selectedItem != null && selectedItem.kind == ControlKind.BUTTON) {
        var labelDraft by remember(selectedItem.id, showLabelDialog) {
            mutableStateOf(selectedItem.label)
        }
        AlertDialog(
            onDismissRequest = { showLabelDialog = false },
            containerColor = VelxidColors.Surface,
            title = {
                Text(
                    text = "Ubah Label Tombol",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = VelxidColors.TextPrimary
                )
            },
            text = {
                InlineTextField(
                    value = labelDraft,
                    onValueChange = { if (it.length <= 12) labelDraft = it },
                    placeholder = selectedItem.action.label,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = labelDraft.trim().ifEmpty { selectedItem.action.label }.take(12)
                    val newWidth = when {
                        clean.length <= 2 -> maxOf(selectedItem.widthDp, 44f)
                        clean.length <= 4 -> maxOf(selectedItem.widthDp, 52f)
                        clean.length <= 6 -> maxOf(selectedItem.widthDp, 62f)
                        else -> maxOf(selectedItem.widthDp, 74f)
                    }
                    updateItem(selectedItem.id) { it.copy(label = clean, widthDp = newWidth) }
                    showLabelDialog = false
                }) {
                    Text("Simpan", color = VelxidColors.Emerald)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLabelDialog = false }) {
                    Text("Batal", color = VelxidColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun AddControlDialog(
    onDismiss: () -> Unit,
    onAdd: (ControlAction, String, Boolean) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<KeyCategory?>(null) }
    var selectedOption by remember { mutableStateOf<KeyBindingOption?>(null) }
    var labelInput by remember { mutableStateOf("") }
    var labelEditedByUser by remember { mutableStateOf(false) }
    var isToggle by remember { mutableStateOf(false) }

    val shape = RoundedCornerShape(8.dp)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .widthIn(max = 580.dp)
                .heightIn(max = 350.dp)
                .clip(shape)
                .background(VelxidColors.Surface)
                .border(1.dp, VelxidColors.Border, shape)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Tambah Tombol ke HUD",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = VelxidColors.TextPrimary
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Tutup",
                        tint = VelxidColors.TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            KeyCatalogPicker(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                selectedCategory = selectedCategory,
                onCategoryChange = { selectedCategory = it },
                selectedAction = selectedOption?.action,
                onSelectOption = { option ->
                    selectedOption = option
                    if (!labelEditedByUser) {
                        labelInput = option.defaultLabel
                    }
                },
                modifier = Modifier.weight(1f)
            )

            HorizontalDivider(thickness = 1.dp, color = VelxidColors.Border)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InlineTextField(
                    value = labelInput,
                    onValueChange = { next ->
                        if (next.length <= 12) {
                            labelInput = next
                            labelEditedByUser = next.isNotBlank()
                        }
                    },
                    placeholder = "Label tombol",
                    modifier = Modifier.weight(1f)
                )

                val modeShape = RoundedCornerShape(4.dp)
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(modeShape)
                        .background(VelxidColors.Background)
                        .border(1.dp, VelxidColors.Border, modeShape)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ModeChip(
                        label = "Tahan",
                        selected = !isToggle,
                        activeColor = VelxidColors.Emerald,
                        onClick = { isToggle = false }
                    )
                    ModeChip(
                        label = "Toggle",
                        selected = isToggle,
                        activeColor = VelxidColors.Amber,
                        onClick = { isToggle = true }
                    )
                }

                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(modeShape)
                        .background(VelxidColors.Card)
                        .border(1.dp, VelxidColors.Border, modeShape)
                        .clickable { onDismiss() }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Batal", fontSize = 11.sp, color = VelxidColors.TextMuted)
                }

                val canAdd = selectedOption != null
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(modeShape)
                        .background(if (canAdd) VelxidColors.Emerald else VelxidColors.Card)
                        .border(
                            1.dp,
                            if (canAdd) VelxidColors.Emerald else VelxidColors.Border,
                            modeShape
                        )
                        .clickable(enabled = canAdd) {
                            val chosen = selectedOption ?: return@clickable
                            onAdd(chosen.action, labelInput, isToggle)
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tambahkan",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (canAdd) VelxidColors.Background else VelxidColors.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyPickerDialog(
    title: String,
    currentAction: ControlAction,
    onDismiss: () -> Unit,
    onSelect: (ControlAction) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<KeyCategory?>(null) }
    val shape = RoundedCornerShape(8.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .widthIn(max = 560.dp)
                .heightIn(max = 320.dp)
                .clip(shape)
                .background(VelxidColors.Surface)
                .border(1.dp, VelxidColors.Border, shape)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = VelxidColors.TextPrimary
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Tutup",
                        tint = VelxidColors.TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            KeyCatalogPicker(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                selectedCategory = selectedCategory,
                onCategoryChange = { selectedCategory = it },
                selectedAction = currentAction,
                onSelectOption = { onSelect(it.action) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KeyCatalogPicker(
    query: String,
    onQueryChange: (String) -> Unit,
    selectedCategory: KeyCategory?,
    onCategoryChange: (KeyCategory?) -> Unit,
    selectedAction: ControlAction?,
    onSelectOption: (KeyBindingOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val filtered = remember(selectedCategory, query) {
        X11Keysyms.filterCatalog(selectedCategory, query)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        InlineTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = "Cari tombol (F3, Shift, Q, Scroll...)",
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = VelxidColors.TextMuted,
                    modifier = Modifier.size(14.dp)
                )
            },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Bersihkan",
                        tint = VelxidColors.TextMuted,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { onQueryChange("") }
                    )
                }
            } else {
                null
            },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            CategoryChip(
                label = "Semua",
                selected = selectedCategory == null,
                onClick = { onCategoryChange(null) }
            )
            KeyCategory.entries.forEach { category ->
                CategoryChip(
                    label = category.label,
                    selected = selectedCategory == category,
                    onClick = { onCategoryChange(category) }
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tidak ada tombol yang cocok",
                    fontSize = 12.sp,
                    color = VelxidColors.TextMuted
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 66.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(filtered, key = { "${it.category.name}_${it.action.label}" }) { option ->
                    val isCurrent = option.action == selectedAction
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
                            .clickable { onSelectOption(option) }
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.action.label,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            color = VelxidColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .height(26.dp)
            .clip(shape)
            .background(if (selected) VelxidColors.EmeraldDim else VelxidColors.Card)
            .border(
                1.dp,
                if (selected) VelxidColors.Emerald else VelxidColors.Border,
                shape
            )
            .clickable { onClick() }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) VelxidColors.TextPrimary else VelxidColors.TextMuted,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(3.dp)
    Box(
        modifier = Modifier
            .height(28.dp)
            .clip(shape)
            .background(if (selected) activeColor.copy(alpha = 0.25f) else Color.Transparent)
            .border(
                1.dp,
                if (selected) activeColor else Color.Transparent,
                shape
            )
            .clickable { onClick() }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) VelxidColors.TextPrimary else VelxidColors.TextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun InlineTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier = modifier
            .height(32.dp)
            .clip(shape)
            .background(VelxidColors.Card)
            .border(1.dp, VelxidColors.Border, shape)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        leadingIcon?.invoke()
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 11.sp,
                    color = VelxidColors.Watermark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = VelxidColors.TextPrimary
                ),
                cursorBrush = SolidColor(VelxidColors.Emerald),
                modifier = Modifier.fillMaxWidth()
            )
        }
        trailingIcon?.invoke()
    }
}

@Composable
private fun ToolbarChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    containerColor: Color = VelxidColors.Card,
    borderColor: Color = VelxidColors.Border,
    contentColor: Color = VelxidColors.TextPrimary
) {
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape)
            .clickable { onClick() }
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = contentColor,
            maxLines = 1,
            softWrap = false
        )
    }
}
