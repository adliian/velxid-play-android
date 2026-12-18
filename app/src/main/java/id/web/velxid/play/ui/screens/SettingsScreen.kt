package id.web.velxid.play.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.web.velxid.play.BuildConfig
import id.web.velxid.play.data.AppSettings
import id.web.velxid.play.data.DisplayMode
import id.web.velxid.play.data.QualityPreset
import id.web.velxid.play.ui.components.FlatPanel
import id.web.velxid.play.ui.components.SectionHeader
import id.web.velxid.play.ui.components.SegmentedSelector
import id.web.velxid.play.ui.theme.VelxidColors
import id.web.velxid.play.ui.theme.WatermarkStyle
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VelxidColors.Background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(VelxidColors.Surface)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Kembali",
                    tint = VelxidColors.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "Pengaturan",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = VelxidColors.TextPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "velxid",
                style = WatermarkStyle,
                modifier = Modifier.padding(end = 12.dp)
            )
        }
        HorizontalDivider(thickness = 1.dp, color = VelxidColors.Border)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionHeader("Tampilan & Stream")
            FlatPanel {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Kualitas Grafik Bawaan",
                            fontSize = 13.sp,
                            color = VelxidColors.TextPrimary
                        )
                        SegmentedSelector(
                            items = QualityPreset.entries,
                            selected = settings.defaultQuality,
                            labelOf = { it.label },
                            onSelect = { preset ->
                                onUpdateSettings { it.copy(defaultQuality = preset) }
                            }
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = VelxidColors.Border)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Rasio Layar",
                            fontSize = 13.sp,
                            color = VelxidColors.TextPrimary
                        )
                        SegmentedSelector(
                            items = DisplayMode.entries,
                            selected = settings.displayMode,
                            labelOf = { it.label },
                            onSelect = { mode ->
                                onUpdateSettings { it.copy(displayMode = mode) }
                            }
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = VelxidColors.Border)
                    ToggleRow(
                        title = "Layar Tetap Menyala",
                        subtitle = "Cegah layar tidur saat sesi bermain aktif",
                        checked = settings.keepScreenAwake,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(keepScreenAwake = v) } }
                    )
                }
            }

            SectionHeader("Kontrol")
            FlatPanel {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Deadzone Joystick",
                            fontSize = 13.sp,
                            color = VelxidColors.TextPrimary
                        )
                        Text(
                            text = String.format(Locale.US, "%d%%", (settings.joystickDeadzone * 100).toInt()),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = VelxidColors.Emerald
                        )
                    }
                    Slider(
                        value = settings.joystickDeadzone,
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(joystickDeadzone = v.coerceIn(0.05f, 0.45f)) }
                        },
                        valueRange = 0.05f..0.45f,
                        colors = SliderDefaults.colors(
                            thumbColor = VelxidColors.Emerald,
                            activeTrackColor = VelxidColors.Emerald,
                            inactiveTrackColor = VelxidColors.Border
                        )
                    )
                    HorizontalDivider(thickness = 1.dp, color = VelxidColors.Border)
                    ToggleRow(
                        title = "Umpan Balik Haptik",
                        subtitle = "Getaran ringan saat menekan tombol virtual",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hapticFeedback = v) } }
                    )
                    HorizontalDivider(thickness = 1.dp, color = VelxidColors.Border)
                    ToggleRow(
                        title = "Balik Sumbu Y Kamera",
                        subtitle = "Geser ke bawah untuk melihat ke atas",
                        checked = settings.invertY,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(invertY = v) } }
                    )
                }
            }

            SectionHeader("Tentang")
            FlatPanel {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoRow("Aplikasi", "VELXID Play")
                    HorizontalDivider(thickness = 1.dp, color = VelxidColors.Border)
                    InfoRow("Versi", "v${BuildConfig.VERSION_NAME}")
                    HorizontalDivider(thickness = 1.dp, color = VelxidColors.Border)
                    InfoRow("Paket", BuildConfig.APPLICATION_ID)
                    HorizontalDivider(thickness = 1.dp, color = VelxidColors.Border)
                    InfoRow("Protokol", "RFB 3.8 / WebSocket")
                    HorizontalDivider(thickness = 1.dp, color = VelxidColors.Border)
                    InfoRow("Developer", "Developer: velxid")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 13.sp, color = VelxidColors.TextPrimary)
            Text(text = subtitle, fontSize = 11.sp, color = VelxidColors.TextMuted)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VelxidColors.TextPrimary,
                checkedTrackColor = VelxidColors.Emerald,
                uncheckedThumbColor = VelxidColors.TextMuted,
                uncheckedTrackColor = VelxidColors.Card,
                uncheckedBorderColor = VelxidColors.Border
            )
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.sp, color = VelxidColors.TextMuted)
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            color = VelxidColors.TextPrimary
        )
    }
}
