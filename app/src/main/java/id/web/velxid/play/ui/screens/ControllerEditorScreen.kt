package id.web.velxid.play.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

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
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var activeGame by remember { mutableStateOf(initialGame) }
    var draft by remember {
        mutableStateOf(if (initialGame == GameType.MINECRAFT) minecraftLayout else robloxLayout)
    }
    var dirty by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var showMappingDialog by remember { mutableStateOf(false) }

    LaunchedEffect(minecraftLayout, robloxLayout) {
        if (!dirty) {
            draft = if (activeGame == GameType.MINECRAFT) minecraftLayout else robloxLayout
        }
    }

    val canvasSizeRef = rememberUpdatedState(canvasSize)
    val selectedItem = draft.firstOrNull { it.id == selectedId }

    fun notify(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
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
        // Dark alignment grid canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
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

        // Draggable controls
        if (canvasSize.width > 0 && canvasSize.height > 0) {
            draft.forEach { item ->
                key(item.id) {
                    val itemRef = rememberUpdatedState(item)
                    val wPx = with(density) { (item.widthDp * item.scale).dp.toPx() }
                    val hPx = with(density) { (item.heightDp * item.scale).dp.toPx() }
                    val leftPx = (item.x * canvasSize.width - wPx / 2f).roundToInt()
                    val topPx = (item.y * canvasSize.height - hPx / 2f).roundToInt()

                    val dragModifier = Modifier
                        .offset { IntOffset(leftPx, topPx) }
                        .pointerInput(item.id) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                selectedId = item.id
                                var lastPos = down.position
                                val pid = down.id
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pid } ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }
                                    val delta = change.position - lastPos
                                    lastPos = change.position
                                    change.consume()
                                    val sz = canvasSizeRef.value
                                    if (sz.width > 0 && sz.height > 0 && (delta.x != 0f || delta.y != 0f)) {
                                        val cur = itemRef.value
                                        val nx = (cur.x + delta.x / sz.width).coerceIn(0.03f, 0.97f)
                                        val ny = (cur.y + delta.y / sz.height).coerceIn(0.06f, 0.95f)
                                        updateItem(cur.id) { it.copy(x = nx, y = ny) }
                                    }
                                }
                            }
                        }

                    if (item.kind == ControlKind.JOYSTICK) {
                        JoystickFace(
                            item = item,
                            knobOffset = Offset.Zero,
                            active = false,
                            selected = item.id == selectedId,
                            dimmed = !item.visible,
                            modifier = dragModifier
                        )
                    } else {
                        ControlButtonFace(
                            item = item,
                            active = false,
                            selected = item.id == selectedId,
                            dimmed = !item.visible,
                            modifier = dragModifier
                        )
                    }
                }
            }
        }

        // Top editor toolbar with velxid grid header
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(VelxidColors.Surface.copy(alpha = 0.94f))
                .border(1.dp, VelxidColors.Border)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = VelxidColors.TextPrimary
            )
            Text(text = "velxid", style = WatermarkStyle)
            Spacer(modifier = Modifier.width(6.dp))
            SegmentedSelector(
                items = GameType.entries,
                selected = activeGame,
                labelOf = { it.displayName },
                onSelect = {
                    activeGame = it
                    draft = if (it == GameType.MINECRAFT) minecraftLayout else robloxLayout
                    dirty = false
                    selectedId = null
                },
                modifier = Modifier.width(170.dp)
            )
            Spacer(modifier = Modifier.weight(1f))

            ToolbarChip(
                icon = Icons.Outlined.ContentCopy,
                label = "Ekspor",
                onClick = {
                    val json = onExportJson(activeGame, draft)
                    clipboard.setText(AnnotatedString(json))
                    notify("Layout disalin ke clipboard")
                }
            )
            ToolbarChip(
                icon = Icons.Outlined.ContentPaste,
                label = "Impor",
                onClick = {
                    val raw = clipboard.getText()?.text
                    if (raw.isNullOrBlank()) {
                        notify("Clipboard kosong")
                    } else {
                        val res = onImportJson(raw)
                        res.onSuccess { (game, controls) ->
                            activeGame = game
                            draft = controls
                            dirty = true
                            selectedId = null
                            notify("Layout ${game.displayName} dimuat")
                        }.onFailure { err ->
                            notify("JSON tidak valid: ${err.message ?: ""}".trim())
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
                    notify("Reset ke bawaan")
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
                        notify("Layout ${activeGame.displayName} disimpan")
                    }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Save,
                    contentDescription = "Simpan",
                    tint = VelxidColors.Background,
                    modifier = Modifier.size(14.dp)
                )
                Text("Simpan", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = VelxidColors.Background)
            }
        }

        // Floating inspector bar when a control is selected
        selectedItem?.let { sel ->
            val shape = RoundedCornerShape(6.dp)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp, start = 14.dp, end = 14.dp)
                    .clip(shape)
                    .background(VelxidColors.Surface.copy(alpha = 0.96f))
                    .border(1.dp, VelxidColors.Amber.copy(alpha = 0.7f), shape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = sel.label,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = VelxidColors.Amber
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f, %.2f", sel.x, sel.y),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = VelxidColors.TextMuted
                    )
                }

                Column(modifier = Modifier.width(120.dp)) {
                    Text(
                        text = String.format(Locale.US, "Ukuran %.1fx", sel.scale),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = VelxidColors.TextMuted
                    )
                    Slider(
                        value = sel.scale,
                        onValueChange = { v ->
                            updateItem(sel.id) { it.copy(scale = v.coerceIn(0.6f, 1.6f)) }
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

                Column(modifier = Modifier.width(120.dp)) {
                    Text(
                        text = "Transparansi ${(sel.alpha * 100).roundToInt()}%",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = VelxidColors.TextMuted
                    )
                    Slider(
                        value = sel.alpha,
                        onValueChange = { v ->
                            updateItem(sel.id) { it.copy(alpha = v.coerceIn(0.2f, 1.0f)) }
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
                    icon = if (sel.visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                    label = if (sel.visible) "Tampil" else "Sembunyi",
                    onClick = { updateItem(sel.id) { it.copy(visible = !it.visible) } }
                )

                if (sel.kind == ControlKind.BUTTON) {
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
                            text = "Key: ${sel.action.label}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = VelxidColors.TextPrimary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(mapShape)
                            .background(if (sel.latch) VelxidColors.AmberDim else VelxidColors.Card)
                            .border(1.dp, if (sel.latch) VelxidColors.Amber else VelxidColors.Border, mapShape)
                            .clickable { updateItem(sel.id) { it.copy(latch = !it.latch) } }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (sel.latch) "Toggle" else "Tahan",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = VelxidColors.TextPrimary
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 48.dp, end = 12.dp)
        )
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
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = VelxidColors.TextPrimary, modifier = Modifier.size(14.dp))
        Text(text = label, fontSize = 11.sp, color = VelxidColors.TextPrimary)
    }
}
