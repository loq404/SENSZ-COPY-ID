package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameIdEntity
import com.example.ui.MainUiState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.IdParser

@Composable
fun ListScreen(
    state: MainUiState,
    neonColor: Color,
    onSearchChange: (String) -> Unit,
    onSelectEntry: (Int) -> Unit,
    onCopyEntry: (Int, GameIdEntity) -> Unit,
    onEditEntry: (GameIdEntity) -> Unit,
    onDeleteEntry: (GameIdEntity) -> Unit,
    onAddSingle: () -> Unit,
    onOpenBulkPaste: () -> Unit,
    onImportTxt: () -> Unit,
    onExportTxt: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuOpen by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp)
        ) {
            // ===== Header =====
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daftar ID Game",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = if (state.entries.isEmpty()) {
                            "Belum ada entri tersimpan"
                        } else {
                            "${state.entries.size} ID • Aktif #${state.safePos + 1}"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                }

                IconButton(
                    onClick = onAddSingle,
                    modifier = Modifier.testTag("list_add_single_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add_single), tint = neonColor)
                }

                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.testTag("list_more_menu_btn")
                    ) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Menu lainnya", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = ObsidianSurfaceElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_import_txt)) },
                            leadingIcon = { Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = NeonCyan) },
                            onClick = {
                                menuOpen = false
                                onImportTxt()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_paste_bulk)) },
                            leadingIcon = { Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = NeonEmerald) },
                            onClick = {
                                menuOpen = false
                                onOpenBulkPaste()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_export_txt)) },
                            leadingIcon = { Icon(Icons.Rounded.FileDownload, contentDescription = null) },
                            enabled = state.entries.isNotEmpty(),
                            onClick = {
                                menuOpen = false
                                onExportTxt()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Hapus Semua", color = NeonRose) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = NeonRose) },
                            enabled = state.entries.isNotEmpty(),
                            onClick = {
                                menuOpen = false
                                onClearAll()
                            }
                        )
                    }
                }
            }

            // ===== Search / #Jump Field =====
            OutlinedTextField(
                value = state.listSearchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(stringResource(R.string.hint_search_jump)) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted)
                },
                trailingIcon = {
                    if (state.listSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Bersihkan pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianSurface,
                    unfocusedContainerColor = ObsidianSurface,
                    focusedBorderColor = neonColor,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("list_search_field")
            )

            Spacer(Modifier.height(10.dp))

            // ===== Quick Toolbar =====
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onImportTxt,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeonCyan)
                    Spacer(Modifier.width(6.dp))
                    Text("Impor .txt", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenBulkPaste,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeonEmerald)
                    Spacer(Modifier.width(6.dp))
                    Text("Tempel", maxLines = 1)
                }
            }

            Spacer(Modifier.height(12.dp))

            // ===== Entries List / Empty State =====
            val filtered = state.filteredEntries
            if (state.entries.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(bottom = 20.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_empty_vault),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.empty_list_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tambahkan ID satu per satu, tempel banyak baris, atau impor file id.txt.",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onOpenBulkPaste,
                            colors = ButtonDefaults.buttonColors(containerColor = neonColor, contentColor = ObsidianBg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tempel Daftar ID")
                        }
                    }
                }
            } else if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tidak ada ID cocok dengan \"${state.listSearchQuery}\"",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 90.dp)
                ) {
                    items(
                        items = filtered,
                        key = { it.value.id }
                    ) { indexed ->
                        val actualIndex = indexed.index
                        val entity = indexed.value
                        val isActive = actualIndex == state.safePos
                        val parsedId = IdParser.extractId(entity.rawText)
                        val label = IdParser.extractLabel(entity.rawText)

                        GameIdRowCard(
                            index = actualIndex,
                            parsedId = parsedId,
                            label = label,
                            isActive = isActive,
                            neonColor = neonColor,
                            onClick = { onSelectEntry(actualIndex) },
                            onCopy = { onCopyEntry(actualIndex, entity) },
                            onEdit = { onEditEntry(entity) },
                            onDelete = { onDeleteEntry(entity) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameIdRowCard(
    index: Int,
    parsedId: String,
    label: String,
    isActive: Boolean,
    neonColor: Color,
    onClick: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) ObsidianSurfaceElevated else ObsidianSurface,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) neonColor else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isActive) neonColor.copy(alpha = 0.2f) else ObsidianSurfaceHigh)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#${(index + 1).toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) neonColor else TextSecondary
                    )
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = parsedId.ifEmpty { "—" },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) NeonEmerald else MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (label.isNotEmpty()) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.cd_copy_id),
                    tint = if (isActive) NeonEmerald else NeonCyan,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.cd_edit_id),
                    tint = TextSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_id),
                    tint = NeonRose.copy(alpha = 0.85f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
