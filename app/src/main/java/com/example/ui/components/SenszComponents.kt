package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.SenszApplication
import com.example.data.AppPreferences
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPaletteColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun rememberNeonAccentColor(prefs: AppPreferences): Color {
    var cycleIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(prefs.neonCycleEnabled, prefs.neonSpeedMs) {
        if (prefs.neonCycleEnabled) {
            while (true) {
                delay(prefs.neonSpeedMs.coerceIn(300L, 2000L))
                cycleIdx = (cycleIdx + 1) % NeonPaletteColors.size
            }
        }
    }
    val target = if (prefs.neonCycleEnabled) {
        NeonPaletteColors[cycleIdx]
    } else {
        NeonPaletteColors[prefs.neonColorIndex.coerceIn(0, NeonPaletteColors.lastIndex)]
    }
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = if (prefs.neonCycleEnabled) 260 else 180),
        label = "neon_accent"
    )
    return animated
}

@Composable
fun SenszCircularLogo(
    logoVersion: Long,
    borderColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    borderWidth: Dp = 2.dp
) {
    val context = LocalContext.current
    val customBitmap = remember(logoVersion) {
        val app = context.applicationContext as SenszApplication
        if (app.container.logoStorage.hasCustomLogo()) {
            app.container.logoStorage.loadLogoBitmap()?.asImageBitmap()
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(ObsidianBg)
            .border(borderWidth, borderColor, CircleShape)
            .padding(2.dp)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (customBitmap != null) {
            Image(
                painter = remember(customBitmap) { BitmapPainter(customBitmap) },
                contentDescription = stringResource(R.string.cd_brand_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(R.drawable.img_sensz_logo),
                contentDescription = stringResource(R.string.cd_brand_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.06f)
            )
        }
    }
}

@Composable
fun OverlayStatusPill(
    isRunning: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillColor = if (isRunning) NeonEmerald else TextMuted
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = pillColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, if (isRunning) NeonEmerald.copy(alpha = 0.65f) else accentColor.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(pillColor)
            )
            Text(
                text = if (isRunning) "AKTIF" else "OFF",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (isRunning) NeonEmerald else TextSecondary
                )
            )
        }
    }
}

@Composable
fun StatMetricTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MonoFontFamily,
                    color = accentColor,
                    fontSize = 20.sp
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun LiveOverlayPreviewCard(
    prefs: AppPreferences,
    neonColor: Color,
    previewId: String,
    previewLabel: String,
    currentNumber: Int,
    totalCount: Int,
    showMinimized: Boolean,
    onToggleMinimized: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scaleFactor = (0.78f + (prefs.overlayScale - 0.7f) * 0.34f).coerceIn(0.78f, 1.08f)
    val panelAlpha = prefs.panelOpacity.coerceIn(0.6f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        neonColor.copy(alpha = 0.16f),
                        Color(0xFF0A0D18)
                    )
                )
            )
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .padding(vertical = 18.dp, horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        if (showMinimized) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clickable(onClick = onToggleMinimized)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    SenszCircularLogo(
                        logoVersion = prefs.customLogoVersion,
                        borderColor = neonColor,
                        size = (58.dp * scaleFactor).coerceIn(48.dp, 72.dp),
                        borderWidth = 2.5.dp
                    )
                }
                Text(
                    text = "Mode ikon bulat • Ketuk untuk buka panel",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                )
            }
        } else {
            Surface(
                modifier = Modifier
                    .width((248.dp * scaleFactor).coerceIn(200.dp, 286.dp)),
                shape = RoundedCornerShape(18.dp),
                color = ObsidianBg.copy(alpha = panelAlpha),
                border = BorderStroke(2.dp, neonColor)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SenszCircularLogo(
                            logoVersion = prefs.customLogoVersion,
                            borderColor = neonColor.copy(alpha = 0.7f),
                            size = 24.dp,
                            borderWidth = 1.dp
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "SENSZ COPY ID",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = DisplayFontFamily,
                                color = neonColor,
                                fontSize = 11.sp
                            ),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "—",
                            color = Color(0xFFFFD600),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onToggleMinimized)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                        Text(
                            text = "✕",
                            color = Color(0xFFFF5252),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }

                    Text(
                        text = if (totalCount > 0) "$currentNumber / $totalCount" else "0 / 0",
                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    LinearProgressIndicator(
                        progress = {
                            if (totalCount > 0) currentNumber.toFloat() / totalCount.toFloat() else 0f
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = neonColor,
                        trackColor = Color.White.copy(alpha = 0.14f)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianSurfaceElevated)
                            .border(1.dp, neonColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .padding(vertical = 8.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = previewId.ifEmpty { "1234567890" },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MonoFontFamily,
                                color = NeonEmerald,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (previewLabel.isNotEmpty() || previewId.isEmpty()) {
                            Text(
                                text = previewLabel.ifEmpty { "PlayerPro" },
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E253D)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("◀", color = Color.White, fontSize = 11.sp)
                        }
                        Row(
                            modifier = Modifier
                                .weight(2f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(neonColor),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = ObsidianBg,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "SALIN",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = DisplayFontFamily,
                                    color = ObsidianBg,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E253D)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("▶", color = Color.White, fontSize = 11.sp)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF151B30))
                            .border(1.dp, neonColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp)),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "CARI / LOMPAT",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFDCE4F7), fontSize = 9.5.sp)
                        )
                    }

                    Text(
                        text = "◢ tarik  •  ${"%.2f".format(prefs.overlayScale)}x",
                        style = MaterialTheme.typography.labelSmall.copy(color = TextMuted, fontSize = 9.5.sp),
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}
