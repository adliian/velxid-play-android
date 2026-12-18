package id.web.velxid.play.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.web.velxid.play.data.GameType
import id.web.velxid.play.data.ServerProfile
import id.web.velxid.play.data.SessionConfig
import id.web.velxid.play.ui.components.CompactInputField
import id.web.velxid.play.ui.components.FlatPanel
import id.web.velxid.play.ui.components.SectionHeader
import id.web.velxid.play.ui.components.SegmentedSelector
import id.web.velxid.play.ui.components.rememberHapticTrigger
import id.web.velxid.play.ui.theme.VelxidColors
import id.web.velxid.play.ui.theme.WatermarkStyle
import id.web.velxid.play.vnc.EndpointNormalizer
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    profiles: List<ServerProfile>,
    hapticEnabled: Boolean,
    onConnect: (SessionConfig) -> Unit,
    onSaveProfile: (ServerProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onOpenEditor: (GameType) -> Unit,
    onOpenSettings: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptic = rememberHapticTrigger(hapticEnabled)

    var selectedGameName by rememberSaveable { mutableStateOf(GameType.MINECRAFT.name) }
    val selectedGame = GameType.valueOf(selectedGameName)
    var host by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var editingProfileId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingProfileName by rememberSaveable { mutableStateOf("") }
    var showSaveDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<ServerProfile?>(null) }

    fun notify(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun startConnection() {
        val trimmedHost = host.trim()
        if (trimmedHost.isEmpty()) {
            notify("Isi alamat server terlebih dahulu")
            return
        }
        val check = runCatching { EndpointNormalizer.normalize(trimmedHost) }
        if (check.isFailure) {
            notify(check.exceptionOrNull()?.message ?: "Alamat server tidak valid")
            return
        }
        haptic()
        onConnect(
            SessionConfig(
                host = trimmedHost,
                username = username.trim(),
                password = password,
                game = selectedGame,
                title = editingProfileName.ifBlank { EndpointNormalizer.extractHostLabel(trimmedHost) }
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VelxidColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(VelxidColors.Surface)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(VelxidColors.Emerald)
                    )
                    Text(
                        text = "VELXID Play",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = VelxidColors.TextPrimary
                    )
                    Text(
                        text = "velxid",
                        style = WatermarkStyle
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = {
                        haptic()
                        onOpenEditor(selectedGame)
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SportsEsports,
                        contentDescription = "Editor Kontrol",
                        tint = VelxidColors.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = {
                        haptic()
                        onOpenSettings()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Pengaturan",
                        tint = VelxidColors.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = VelxidColors.Border)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SectionHeader("Koneksi Langsung")
                }

                item {
                    FlatPanel {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SegmentedSelector(
                                items = GameType.entries,
                                selected = selectedGame,
                                labelOf = { it.displayName },
                                onSelect = { selectedGameName = it.name }
                            )

                            CompactInputField(
                                label = "Alamat Server / Cloudflared",
                                value = host,
                                onValueChange = { host = it },
                                placeholder = "contoh-tunnel.trycloudflare.com",
                                monospace = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Next
                                ),
                                trailing = {
                                    IconButton(
                                        onClick = {
                                            val clip = clipboard.getText()?.text?.trim()
                                            if (!clip.isNullOrEmpty()) {
                                                host = clip
                                                haptic()
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentPaste,
                                            contentDescription = "Tempel",
                                            tint = VelxidColors.TextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompactInputField(
                                    label = "Username (opsional)",
                                    value = username,
                                    onValueChange = { username = it },
                                    placeholder = "opsional",
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                                )
                                CompactInputField(
                                    label = "Password VNC",
                                    value = password,
                                    onValueChange = { password = it },
                                    placeholder = "maks. 8 karakter",
                                    modifier = Modifier.weight(1f),
                                    visualTransformation = if (showPassword) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { startConnection() }),
                                    trailing = {
                                        IconButton(
                                            onClick = { showPassword = !showPassword },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (showPassword) {
                                                    Icons.Outlined.VisibilityOff
                                                } else {
                                                    Icons.Outlined.Visibility
                                                },
                                                contentDescription = "Tampilkan password",
                                                tint = VelxidColors.TextMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val btnShape = RoundedCornerShape(5.dp)
                                Row(
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .height(40.dp)
                                        .clip(btnShape)
                                        .background(VelxidColors.Emerald)
                                        .clickable { startConnection() },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayArrow,
                                        contentDescription = null,
                                        tint = VelxidColors.Background,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Hubungkan",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = VelxidColors.Background
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(btnShape)
                                        .background(VelxidColors.Card)
                                        .border(1.dp, VelxidColors.Border, btnShape)
                                        .clickable {
                                            if (host.trim().isEmpty()) {
                                                notify("Isi alamat server untuk menyimpan")
                                            } else {
                                                haptic()
                                                if (editingProfileName.isBlank()) {
                                                    editingProfileName = EndpointNormalizer.extractHostLabel(host)
                                                }
                                                showSaveDialog = true
                                            }
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Save,
                                        contentDescription = null,
                                        tint = VelxidColors.TextPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (editingProfileId != null) "Perbarui" else "Simpan Profil",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = VelxidColors.TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader("Profil Tersimpan")
                        Text(
                            text = "${profiles.size}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = VelxidColors.TextMuted
                        )
                    }
                }

                if (profiles.isEmpty()) {
                    item {
                        FlatPanel(background = VelxidColors.Surface, padding = 16.dp) {
                            Text(
                                text = "Belum ada profil tersimpan. Profil disimpan lokal dan dapat dikelola tanpa internet.",
                                fontSize = 12.sp,
                                color = VelxidColors.TextMuted
                            )
                        }
                    }
                } else {
                    items(profiles, key = { it.id }) { profile ->
                        ProfileRow(
                            profile = profile,
                            onPopulate = {
                                selectedGameName = profile.game.name
                                host = profile.host
                                username = profile.username
                                password = profile.password
                                editingProfileId = profile.id
                                editingProfileName = profile.name
                                haptic()
                            },
                            onQuickConnect = {
                                haptic()
                                onConnect(
                                    SessionConfig(
                                        host = profile.host,
                                        username = profile.username,
                                        password = profile.password,
                                        game = profile.game,
                                        title = profile.name
                                    )
                                )
                            },
                            onEdit = {
                                selectedGameName = profile.game.name
                                host = profile.host
                                username = profile.username
                                password = profile.password
                                editingProfileId = profile.id
                                editingProfileName = profile.name
                                showSaveDialog = true
                            },
                            onDelete = { pendingDelete = profile }
                        )
                    }
                }

                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "velxid", style = WatermarkStyle)
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
        )
    }

    if (showSaveDialog) {
        var nameInput by remember(showSaveDialog) { mutableStateOf(editingProfileName) }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = VelxidColors.Surface,
            titleContentColor = VelxidColors.TextPrimary,
            textContentColor = VelxidColors.TextPrimary,
            title = {
                Text(
                    text = if (editingProfileId != null) "Perbarui Profil" else "Simpan Profil",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                CompactInputField(
                    label = "Nama Profil",
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    placeholder = "Server Minecraft"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val finalName = nameInput.trim().ifEmpty {
                        EndpointNormalizer.extractHostLabel(host)
                    }
                    val profile = if (editingProfileId != null) {
                        ServerProfile(
                            id = editingProfileId!!,
                            name = finalName,
                            host = host.trim(),
                            username = username.trim(),
                            password = password,
                            game = selectedGame
                        )
                    } else {
                        ServerProfile(
                            name = finalName,
                            host = host.trim(),
                            username = username.trim(),
                            password = password,
                            game = selectedGame
                        )
                    }
                    onSaveProfile(profile)
                    editingProfileName = finalName
                    showSaveDialog = false
                    notify("Profil disimpan")
                }) {
                    Text("Simpan", color = VelxidColors.Emerald)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Batal", color = VelxidColors.TextMuted)
                }
            }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = VelxidColors.Surface,
            title = {
                Text(
                    text = "Hapus Profil",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = VelxidColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = "Hapus \"${target.name}\" dari daftar tersimpan?",
                    fontSize = 13.sp,
                    color = VelxidColors.TextMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteProfile(target.id)
                    if (editingProfileId == target.id) {
                        editingProfileId = null
                        editingProfileName = ""
                    }
                    pendingDelete = null
                    notify("Profil dihapus")
                }) {
                    Text("Hapus", color = VelxidColors.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Batal", color = VelxidColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun ProfileRow(
    profile: ServerProfile,
    onPopulate: () -> Unit,
    onQuickConnect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    val tagShape = RoundedCornerShape(4.dp)
    val tagColor = if (profile.game == GameType.MINECRAFT) VelxidColors.Emerald else VelxidColors.Amber
    val tagBg = if (profile.game == GameType.MINECRAFT) VelxidColors.EmeraldDim else VelxidColors.AmberDim

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(VelxidColors.Surface)
            .border(1.dp, VelxidColors.Border, shape)
            .clickable { onPopulate() }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(24.dp)
                .clip(tagShape)
                .background(tagBg)
                .border(1.dp, tagColor.copy(alpha = 0.7f), tagShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = profile.game.shortTag,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = VelxidColors.TextPrimary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = profile.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = VelxidColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = profile.host,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = VelxidColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = "Ubah",
                tint = VelxidColors.TextMuted,
                modifier = Modifier.size(16.dp)
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = "Hapus",
                tint = VelxidColors.TextMuted,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(2.dp))
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(tagShape)
                .background(VelxidColors.EmeraldDim)
                .border(1.dp, VelxidColors.Emerald, tagShape)
                .clickable { onQuickConnect() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.PlayArrow,
                contentDescription = "Hubungkan",
                tint = VelxidColors.TextPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
