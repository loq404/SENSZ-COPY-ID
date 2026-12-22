package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.MainUiState
import com.example.ui.components.LiveOverlayPreviewCard
import com.example.ui.components.OverlayStatusPill
import com.example.ui.components.SenszCircularLogo
import com.example.ui.components.StatMetricTile
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    state: MainUiState,
    neonColor: Color,
    onToggleOverlay: () -> Unit,
    onCopyActive: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onOpenSearch: () -> Unit,
    onImportTxt: () -> Unit,
    onOpenBulkPaste: () -> Unit,
    onOpenListTab: () -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ===== Top Brand Bar =====
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SenszCircularLogo(
                        logoVersion = state.prefs.customLogoVersion,
                        borderColor = neonColor,
                        size = 46.dp,
                        borderWidth = 2.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.brand_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = DisplayFontFamily,
                                color = MaterialTheme.colorScheme.onBackground,
                                letterSpacing = 0.6.sp
                            )
                        )
                        Text(
                            text = stringResource(R.string.brand_subtitle),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = neonColor,
                                letterSpacing = 1.4.sp
                            )
                        )
                    }
                    OverlayStatusPill(
                        isRunning = state.isOverlayRunning,
                        accentColor = neonColor,
                        onClick = onToggleOverlay,
                        modifier = Modifier.testTag("header_overlay_status")
                    )
                }
            }

            // ===== Floating Overlay Launch Card =====
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(
                        1.dp,
                        if (state.isOverlayRunning) NeonEmerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        (if (state.isOverlayRunning) NeonEmerald else neonColor).copy(alpha = 0.14f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        (if (state.isOverlayRunning) NeonEmerald else neonColor).copy(alpha = 0.16f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (state.isOverlayRunning) Icons.Rounded.Layers else Icons.Rounded.LayersClear,
                                    contentDescription = null,
                                    tint = if (state.isOverlayRunning) NeonEmerald else neonColor,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (state.isOverlayRunning) "Overlay Mengambang Aktif" else "Siap Mengambang di Game",
                                    style = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface)
                                )
                                Text(
                                    text = when {
                                        state.isOverlayRunning -> "Panel salin cepat tampil di atas layar."
                                        !state.hasOverlayPermission -> "Izinkan tampil di atas aplikasi lain."
                                        else -> "Aktifkan widget neon untuk salin ID tanpa keluar game."
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                                    maxLines = 2
                                )
                            }
                        }

                        Button(
                            onClick = onToggleOverlay,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("toggle_overlay_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.isOverlayRunning) NeonRose else neonColor,
                                contentColor = if (state.isOverlayRunning) Color.White else ObsidianBg
                            )
                        ) {
                            Icon(
                                imageVector = if (state.isOverlayRunning) Icons.Rounded.LayersClear else Icons.Rounded.Layers,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    state.isOverlayRunning -> stringResource(R.string.action_stop_overlay).uppercase()
                                    !state.hasOverlayPermission -> stringResource(R.string.action_grant_overlay).uppercase()
                                    else -> stringResource(R.string.action_start_overlay).uppercase()
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // ===== Active ID Console Card =====
            item {
                if (state.entries.isEmpty()) {
                    EmptyConsoleBanner(
                        neonColor = neonColor,
                        onImportTxt = onImportTxt,
                        onOpenBulkPaste = onOpenBulkPaste
                    )
                } else {
                    ActiveIdConsoleCard(
                        state = state,
                        neonColor = neonColor,
                        onCopyActive = onCopyActive,
                        onPrev = onPrev,
                        onNext = onNext,
                        onOpenSearch = onOpenSearch
                    )
                }
            }

            // ===== Telemetry Stats Row =====
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricTile(
                        label = "Total ID",
                        value = "${state.entries.size}",
                        accentColor = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricTile(
                        label = "Posisi",
                        value = if (state.entries.isEmpty()) "0" else "#${state.safePos + 1}",
                        accentColor = NeonEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricTile(
                        label = "Disalin",
                        value = "${state.prefs.totalCopiedCount}",
                        accentColor = NeonAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ===== Quick Action Tiles =====
            item {
                Text(
                    text = "AKSI CEPAT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = TextMuted,
                        letterSpacing = 1.2.sp
                    )
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onImportTxt,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("home_import_txt_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = ObsidianSurfaceElevated,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp), tint = NeonCyan)
                        Spacer(Modifier.width(6.dp))
                        Text("Impor .txt", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = onOpenBulkPaste,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("home_paste_bulk_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = ObsidianSurfaceElevated,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp), tint = NeonEmerald)
                        Spacer(Modifier.width(6.dp))
                        Text("Tempel ID", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // ===== Live Overlay Preview =====
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PRATINJAU OVERLAY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = TextMuted,
                            letterSpacing = 1.2.sp
                        )
                    )
                    Text(
                        text = if (previewMinimized) "Ketuk ikon untuk buka" else "Ketuk — untuk kecilkan",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                }
                Spacer(Modifier.height(8.dp))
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

            item {
                OutlinedButton(
                    onClick = onOpenListTab,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("home_manage_list_btn"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text("Kelola Semua Daftar ID (${state.entries.size})")
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ActiveIdConsoleCard(
    state: MainUiState,
    neonColor: Color,
    onCopyActive: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onOpenSearch: () -> Unit
) {
    val total = state.entries.size
    val currentNum = state.safePos + 1
    val progress = if (total > 0) currentNum.toFloat() / total.toFloat() else 0f

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.8.dp, neonColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(neonColor.copy(alpha = 0.08f), Color.Transparent)
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ID AKTIF SAAT INI",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = neonColor,
                        letterSpacing = 1.2.sp
                    )
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ObsidianSurfaceHigh
                ) {
                    Text(
                        text = "$currentNum / $total",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = neonColor,
                trackColor = Color.White.copy(alpha = 0.1f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurfaceElevated)
                    .padding(vertical = 18.dp, horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = state.activeIdText.ifEmpty { "—" },
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = MonoFontFamily,
                        color = NeonEmerald,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (state.activeLabelText.isNotEmpty()) {
                    Text(
                        text = state.activeLabelText,
                        style = MaterialTheme.typography.titleMedium.copy(color = TextSecondary),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (state.prefs.copyIdOnly) "Mode salin: Hanya ID" else "Mode salin: Baris penuh",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onPrev,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("console_prev_btn"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ObsidianSurfaceHigh,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_prev_id),
                        modifier = Modifier.size(28.dp)
                    )
                }

                Button(
                    onClick = onCopyActive,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("console_copy_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonEmerald,
                        contentColor = ObsidianBg
                    )
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.prefs.copyIdOnly) {
                            stringResource(R.string.action_copy_id)
                        } else {
                            stringResource(R.string.action_copy_full)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                FilledTonalButton(
                    onClick = onNext,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("console_next_btn"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ObsidianSurfaceHigh,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.cd_next_id),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenSearch,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("console_search_jump_btn"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, neonColor.copy(alpha = 0.45f))
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = neonColor, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_search_jump), color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun EmptyConsoleBanner(
    neonColor: Color,
    onImportTxt: () -> Unit,
    onOpenBulkPaste: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, neonColor.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_empty_vault),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, ObsidianSurface)
                            )
                        )
                )
            }
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.empty_list_title),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = stringResource(R.string.empty_list_desc),
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onImportTxt,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = neonColor, contentColor = ObsidianBg)
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Impor .txt")
                    }
                    OutlinedButton(
                        onClick = onOpenBulkPaste,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Tempel ID")
                    }
                }
            }
        }
    }
}
