package com.example.ui

import android.app.Application
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.SenszApplication
import com.example.data.AppPreferences
import com.example.data.GameIdEntity
import com.example.util.IdParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MainUiState(
    val entries: List<GameIdEntity> = emptyList(),
    val prefs: AppPreferences = AppPreferences(),
    val isOverlayRunning: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val listSearchQuery: String = "",
    val hasCustomLogo: Boolean = false,
    val isBusy: Boolean = false
) {
    val safePos: Int
        get() = IdParser.clampIndex(prefs.currentPos, entries.size)

    val activeEntry: GameIdEntity?
        get() = if (entries.isEmpty()) null else entries[safePos]

    val activeIdText: String
        get() = activeEntry?.let { IdParser.extractId(it.rawText) }.orEmpty()

    val activeLabelText: String
        get() = activeEntry?.let { IdParser.extractLabel(it.rawText) }.orEmpty()

    val filteredEntries: List<IndexedValue<GameIdEntity>>
        get() {
            val q = listSearchQuery.trim()
            val indexed = entries.withIndex().toList()
            if (q.isEmpty()) return indexed
            return if (q.startsWith("#")) {
                val target = q.substring(1).trim().toIntOrNull()?.minus(1)
                if (target != null && target in entries.indices) {
                    listOf(indexed[target])
                } else {
                    emptyList()
                }
            } else {
                val lower = q.lowercase()
                indexed.filter { it.value.rawText.lowercase().contains(lower) }
            }
        }
}

sealed interface UiMessage {
    data class ToastText(val text: String) : UiMessage
    data class RequestOverlayPermission(val openSettingsDirectly: Boolean = false) : UiMessage
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SenszApplication
    private val container = app.container
    private val repo = container.gameIdRepository
    private val prefsRepo = container.preferencesRepository
    private val logoStorage = container.logoStorage

    private val listSearchQuery = MutableStateFlow("")
    private val hasOverlayPermission = MutableStateFlow(Settings.canDrawOverlays(app))
    private val isBusy = MutableStateFlow(false)

    private val _events = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val events: SharedFlow<UiMessage> = _events.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        repo.entriesFlow,
        prefsRepo.preferencesFlow,
        container.isOverlayRunning,
        hasOverlayPermission,
        listSearchQuery,
    ) { entries, prefs, running, permission, query ->
        MainUiState(
            entries = entries,
            prefs = prefs,
            isOverlayRunning = running,
            hasOverlayPermission = permission,
            listSearchQuery = query,
            hasCustomLogo = logoStorage.hasCustomLogo()
        )
    }.combine(isBusy) { state, busy ->
        state.copy(isBusy = busy)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(
            hasOverlayPermission = Settings.canDrawOverlays(app),
            hasCustomLogo = logoStorage.hasCustomLogo()
        )
    )

    fun refreshOverlayPermission() {
        hasOverlayPermission.value = Settings.canDrawOverlays(app)
    }

    fun updateListSearch(query: String) {
        listSearchQuery.value = query
    }

    fun stepActive(delta: Int) {
        val entries = uiState.value.entries
        if (entries.isEmpty()) return
        val next = IdParser.wrapIndex(uiState.value.safePos + delta, entries.size)
        viewModelScope.launch { prefsRepo.setCurrentPos(next) }
    }

    fun selectPosition(index: Int) {
        val entries = uiState.value.entries
        if (entries.isEmpty()) return
        val safe = IdParser.clampIndex(index, entries.size)
        viewModelScope.launch { prefsRepo.setCurrentPos(safe) }
    }

    fun copyActiveEntry() {
        val state = uiState.value
        val active = state.activeEntry ?: return
        val text = IdParser.textToCopy(active.rawText, state.prefs.copyIdOnly)
        if (text.isEmpty()) return

        IdParser.copyToClipboard(app, text)
        if (state.prefs.hapticsEnabled) IdParser.triggerCopyHaptic(app)
        emitToast(app.getString(R.string.toast_copied_prefix, text))

        viewModelScope.launch {
            prefsRepo.incrementCopiedCount()
            if (state.prefs.autoAdvanceOnCopy && state.entries.size > 1) {
                val next = IdParser.wrapIndex(state.safePos + 1, state.entries.size)
                prefsRepo.setCurrentPos(next)
            }
        }
    }

    fun copySpecificEntry(index: Int, entity: GameIdEntity) {
        val state = uiState.value
        val text = IdParser.textToCopy(entity.rawText, state.prefs.copyIdOnly)
        if (text.isEmpty()) return

        IdParser.copyToClipboard(app, text)
        if (state.prefs.hapticsEnabled) IdParser.triggerCopyHaptic(app)
        emitToast(app.getString(R.string.toast_copied_prefix, text))

        viewModelScope.launch {
            prefsRepo.incrementCopiedCount()
            prefsRepo.setCurrentPos(IdParser.clampIndex(index, state.entries.size))
        }
    }

    fun searchAndJump(query: String): Boolean {
        val entries = uiState.value.entries
        val match = IdParser.findMatchIndex(entries, query)
        if (match < 0) {
            emitToast(app.getString(R.string.toast_not_found))
            return false
        }
        viewModelScope.launch { prefsRepo.setCurrentPos(match) }
        emitToast("Melompat ke #${match + 1}: ${IdParser.extractId(entries[match].rawText)}")
        return true
    }

    fun addSingleEntry(rawText: String) {
        viewModelScope.launch {
            if (repo.addSingle(rawText)) {
                emitToast("ID ditambahkan")
            }
        }
    }

    fun updateEntry(entity: GameIdEntity, newText: String) {
        viewModelScope.launch {
            if (repo.updateEntry(entity, newText)) {
                emitToast("ID diperbarui")
            }
        }
    }

    fun deleteEntry(entity: GameIdEntity) {
        viewModelScope.launch {
            repo.deleteById(entity.id)
            val remaining = (uiState.value.entries.size - 1).coerceAtLeast(0)
            if (remaining == 0) {
                prefsRepo.setCurrentPos(0)
            } else if (uiState.value.safePos >= remaining) {
                prefsRepo.setCurrentPos(remaining - 1)
            }
            emitToast("ID dihapus")
        }
    }

    fun clearAllEntries() {
        viewModelScope.launch {
            repo.clearAll()
            prefsRepo.setCurrentPos(0)
            emitToast("Semua ID dihapus")
        }
    }

    fun importRawText(rawContent: String, replaceExisting: Boolean) {
        viewModelScope.launch {
            isBusy.value = true
            val count = repo.importLines(rawContent, replaceExisting)
            if (count > 0) {
                if (replaceExisting) prefsRepo.setCurrentPos(0)
                emitToast(app.getString(R.string.toast_import_success, count))
            } else {
                emitToast(app.getString(R.string.toast_import_empty))
            }
            isBusy.value = false
        }
    }

    fun importFromUri(uri: Uri, replaceExisting: Boolean) {
        viewModelScope.launch {
            isBusy.value = true
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
            if (text.isNullOrBlank()) {
                emitToast(app.getString(R.string.toast_import_empty))
            } else {
                val count = repo.importLines(text, replaceExisting)
                if (count > 0) {
                    if (replaceExisting) prefsRepo.setCurrentPos(0)
                    emitToast(app.getString(R.string.toast_import_success, count))
                } else {
                    emitToast(app.getString(R.string.toast_import_empty))
                }
            }
            isBusy.value = false
        }
    }

    fun exportToUri(uri: Uri) {
        viewModelScope.launch {
            val content = repo.exportToTxt(uiState.value.entries)
            if (content.isBlank()) {
                emitToast(app.getString(R.string.empty_list_title))
                return@launch
            }
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) }
                    true
                }.getOrDefault(false)
            }
            emitToast(if (ok) app.getString(R.string.toast_export_success) else "Gagal mengekspor file")
        }
    }

    fun saveCustomLogo(uri: Uri) {
        viewModelScope.launch {
            isBusy.value = true
            val saved = logoStorage.saveLogoFromUri(uri)
            if (saved) {
                prefsRepo.bumpCustomLogoVersion()
                emitToast(app.getString(R.string.toast_logo_updated))
            } else {
                emitToast("Gagal memuat gambar logo")
            }
            isBusy.value = false
        }
    }

    fun resetCustomLogo() {
        viewModelScope.launch {
            logoStorage.clearCustomLogo()
            prefsRepo.bumpCustomLogoVersion()
            emitToast(app.getString(R.string.toast_logo_reset))
        }
    }

    fun setOverlayScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setOverlayScale(scale) }
    }

    fun setPanelOpacity(opacity: Float) {
        viewModelScope.launch { prefsRepo.setPanelOpacity(opacity) }
    }

    fun setNeonCycleEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setNeonCycleEnabled(enabled) }
    }

    fun setNeonColorIndex(index: Int) {
        viewModelScope.launch { prefsRepo.setNeonColorIndex(index) }
    }

    fun setNeonSpeedMs(speedMs: Long) {
        viewModelScope.launch { prefsRepo.setNeonSpeedMs(speedMs) }
    }

    fun setAutoAdvanceOnCopy(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoAdvanceOnCopy(enabled) }
    }

    fun setCopyIdOnly(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setCopyIdOnly(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    }

    fun resetPositionToStart() {
        viewModelScope.launch {
            prefsRepo.setCurrentPos(0)
            emitToast("Posisi direset ke #1")
        }
    }

    fun resetOverlayCoordinates() {
        viewModelScope.launch {
            prefsRepo.setOverlayPosition(40, 220)
            prefsRepo.setOverlayScale(1.0f)
            emitToast("Posisi & ukuran overlay direset")
        }
    }

    fun resetCopiedStats() {
        viewModelScope.launch {
            prefsRepo.resetCopiedCount()
            emitToast("Statistik salinan direset")
        }
    }

    private fun emitToast(text: String) {
        _events.tryEmit(UiMessage.ToastText(text))
    }
}
