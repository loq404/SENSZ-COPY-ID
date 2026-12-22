package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainUiState
import com.example.ui.components.LiveOverlayPreviewCard
import com.example.ui.components.SenszCircularLogo
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPaletteColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    state: MainUiState,
    neonColor: Color,
    onPickCustomLogo: () -> Unit,
    onResetCustomLogo: () -> Unit,
    onScaleChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onNeonCycleToggle: (Boolean) -> Unit,
    onNeonColorSelect: (Int) -> Unit,
    onNeonSpeedSelect: (Long) -> Unit,
    onAutoAdvanceToggle: (Boolean) -> Unit,
    onCopyIdOnlyToggle: (Boolean) -> Unit,
    onHapticsToggle: (Boolean) -> Unit,
    onResetPosition: () -> Unit,
    onResetOverlayCoords: () -> Unit,
    onResetStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    var previewMinimized by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Studio Overlay",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Atur logo kustom, ukuran jendela, warna neon, dan perilaku salin",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                }
            }

            // ===== Live Preview =====
            item {
                LiveOverlayPreviewCard(
                    prefs = state.prefs,
                    neonColor = neonColor,
                    previewId = state.activeIdText,
                    previewLabel = state.activeLabelText,
                    currentNumber = if (state.entries.isEmpty()) 0 else state.safePos + 1,
                    totalCount = state.entries.size,
                    showMinimized = previewMinimized,
                    onToggleMinimized = { previewMinimized = !previewMinimized }
                )
            }

            // ===== Logo Studio =====
            item {
                SettingsSectionCard(title = "LOGO OVERLAY BULAT") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SenszCircularLogo(
                            logoVersion = state.prefs.customLogoVersion,
                            borderColor = neonColor,
                            size = 60.dp,
                            borderWidth = 2.5.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (state.hasCustomLogo) "Logo Kustom Aktif" else "Logo Default SENSZ",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Pengganti sensz.jpg — pilih gambar langsung dari galeri tanpa izin penyimpanan penuh.",
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPickCustomLogo,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_logo_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = neonColor, contentColor = ObsidianBg)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pilih Logo")
                        }
                        if (state.hasCustomLogo) {
                            OutlinedButton(
                                onClick = onResetCustomLogo,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("reset_logo_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset")
                            }
                        }
                    }
                }
            }

            // ===== Appearance & Scale =====
            item {
                SettingsSectionCard(title = "UKURAN & TRANSPARANSI") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Skala Panel", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${"%.2f".format(state.prefs.overlayScale)}x",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, color = neonColor)
                        )
                    }
                    Slider(
                        value = state.prefs.overlayScale,
                        onValueChange = onScaleChange,
                        valueRange = 0.7f..1.6f,
                        colors = SliderDefaults.colors(
                            thumbColor = neonColor,
                            activeTrackColor = neonColor
                        )
                    )
                    Text(
                        text = "Bisa juga ditarik langsung lewat sudut ◢ tarik di jendela overlay.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Opasitas Latar", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${(state.prefs.panelOpacity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, color = neonColor)
                        )
                    }
                    Slider(
                        value = state.prefs.panelOpacity,
                        onValueChange = onOpacityChange,
                        valueRange = 0.6f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = neonColor,
                            activeTrackColor = neonColor
                        )
                    )
                }
            }

            // ===== Neon Border Settings =====
            item {
                SettingsSectionCard(title = "BORDER NEON") {
                    SettingsSwitchRow(
                        title = "Siklus Warna Neon RGB",
                        subtitle = "Ubah warna bingkai secara otomatis seperti script asli",
                        checked = state.prefs.neonCycleEnabled,
                        accentColor = neonColor,
                        onCheckedChange = onNeonCycleToggle
                    )

                    Spacer(Modifier.height(10.dp))

                    if (state.prefs.neonCycleEnabled) {
                        Text("Kecepatan Transisi", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(500L to "Cepat", 900L to "Sedang", 1500L to "Santai").forEach { (ms, label) ->
                                FilterChip(
                                    selected = state.prefs.neonSpeedMs == ms,
                                    onClick = { onNeonSpeedSelect(ms) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    } else {
                        Text("Pilih Warna Statis", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            NeonPaletteColors.forEachIndexed { idx, color ->
                                val selected = state.prefs.neonColorIndex == idx
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) Color.White else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { onNeonColorSelect(idx) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Terpilih",
                                            tint = ObsidianBg,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ===== Copy Behavior =====
            item {
                SettingsSectionCard(title = "PERILAKU SALIN") {
                    SettingsSwitchRow(
                        title = "Salin Hanya ID",
                        subtitle = "Abaikan nama pemain setelah spasi, |, koma, atau ;",
                        checked = state.prefs.copyIdOnly,
                        accentColor = NeonEmerald,
                        onCheckedChange = onCopyIdOnlyToggle
                    )
                    Spacer(Modifier.height(10.dp))
                    SettingsSwitchRow(
                        title = "Auto-Lanjut Setelah Salin",
                        subtitle = "Otomatis geser ke ID berikutnya usai menekan SALIN",
                        checked = state.prefs.autoAdvanceOnCopy,
                        accentColor = NeonEmerald,
                        onCheckedChange = onAutoAdvanceToggle
                    )
                    Spacer(Modifier.height(10.dp))
                    SettingsSwitchRow(
                        title = "Getar Haptik",
                        subtitle = "Umpan balik getar ringan saat ID berhasil disalin",
                        checked = state.prefs.hapticsEnabled,
                        accentColor = neonColor,
                        onCheckedChange = onHapticsToggle
                    )
                }
            }

            // ===== Quick Resets & Format Guide =====
            item {
                SettingsSectionCard(title = "RESET & FORMAT ID.TXT") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onResetPosition,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Ke #1", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onResetOverlayCoords,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Reset Posisi", maxLines = 1)
                        }
                    }
                    if (state.prefs.totalCopiedCount > 0) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onResetStats,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Reset Statistik Salinan (${state.prefs.totalCopiedCount})")
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianSurfaceElevated)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Format yang didukung (1 baris = 1 ID):\n123456789\n123456789 PlayerOne\n987654321|SquadLeader\n55667788,Rookie\n44332211;Sniper",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = MonoFontFamily,
                                color = TextSecondary,
                                lineHeight = 19.sp
                            )
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = TextMuted,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = accentColor
            )
        )
    }
}
