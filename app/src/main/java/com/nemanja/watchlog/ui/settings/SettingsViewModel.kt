package com.nemanja.watchlog.ui.settings

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.BuildConfig
import com.nemanja.watchlog.R
import com.nemanja.watchlog.data.backup.BackupFileStore
import com.nemanja.watchlog.data.backup.BackupFormatException
import com.nemanja.watchlog.data.backup.BackupProblem
import com.nemanja.watchlog.data.recap.RecapNotifier
import com.nemanja.watchlog.data.recap.RecapPreferences
import com.nemanja.watchlog.data.remote.NetworkStatus
import com.nemanja.watchlog.data.settings.AppLanguageManager
import com.nemanja.watchlog.domain.model.AppLanguage
import com.nemanja.watchlog.domain.model.BackupSummary
import com.nemanja.watchlog.domain.model.ThemeMode
import com.nemanja.watchlog.domain.repository.BackupRepository
import com.nemanja.watchlog.domain.repository.SettingsRepository
import com.nemanja.watchlog.domain.usecase.CreditsBackfill
import com.nemanja.watchlog.domain.usecase.ObserveRecapSourceUseCase
import com.nemanja.watchlog.ui.common.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val language: AppLanguage = AppLanguage.SYSTEM,
    /** Whether last month's recap is announced with a notification on the 1st. */
    val recapNotifications: Boolean = true,
    val isOnline: Boolean = false,
    val hasApiToken: Boolean = false,
    val isWorking: Boolean = false,
    /** Set while the user is being asked to confirm a restore; holds what the chosen file contains. */
    val pendingImport: BackupSummary? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val backupRepository: BackupRepository,
    private val fileStore: BackupFileStore,
    private val networkStatus: NetworkStatus,
    private val languageManager: AppLanguageManager,
    private val creditsBackfill: CreditsBackfill,
    private val recapPreferences: RecapPreferences,
    private val recapNotifier: RecapNotifier,
    private val recapSource: ObserveRecapSourceUseCase
) : ViewModel() {

    private val local = MutableStateFlow(
        SettingsUiState(
            language = languageManager.current(),
            isOnline = networkStatus.isOnline(),
            hasApiToken = BuildConfig.TMDB_READ_ACCESS_TOKEN.isNotBlank()
        )
    )
    private var pendingImportJson: String? = null

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 4)
    val messages: SharedFlow<UiText> = _messages.asSharedFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        local,
        settingsRepository.themeMode,
        recapPreferences.notificationsEnabled
    ) { state, theme, recapNotifications ->
        state.copy(themeMode = theme, recapNotifications = recapNotifications)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), local.value)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    /** Must run on the main thread; the activity is recreated so every screen picks up the new language. */
    fun setLanguage(language: AppLanguage) {
        if (language == local.value.language) return
        local.update { it.copy(language = language) }
        languageManager.set(language)
    }

    fun setRecapNotifications(enabled: Boolean) = recapPreferences.setNotificationsEnabled(enabled)

    /** Sends the notification of the newest recap right now, so the user can see it and know it arrives. */
    fun sendTestNotification() {
        viewModelScope.launch {
            val source = recapSource.current()
            val month = source.months().firstOrNull()
            when {
                month == null -> _messages.tryEmit(UiText.Res(R.string.settings_recap_test_empty))
                !recapNotifier.canNotify() -> _messages.tryEmit(UiText.Res(R.string.settings_recap_test_blocked))
                else -> {
                    recapNotifier.notify(source.recap(month))
                    _messages.tryEmit(UiText.Res(R.string.settings_recap_test_sent))
                }
            }
        }
    }

    fun refreshNetworkStatus() {
        local.update { it.copy(isOnline = networkStatus.isOnline()) }
    }

    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            local.update { it.copy(isWorking = true) }
            runCatching { fileStore.write(uri, backupRepository.exportJson()) }
                .onSuccess { _messages.tryEmit(UiText.Res(R.string.settings_exported)) }
                .onFailure { _messages.tryEmit(failure(R.string.settings_export_failed, it)) }
            local.update { it.copy(isWorking = false) }
        }
    }

    /** Reads and validates the chosen file, then asks for confirmation — nothing is changed yet. */
    fun importFrom(uri: Uri) {
        viewModelScope.launch {
            local.update { it.copy(isWorking = true) }
            val json = runCatching { fileStore.read(uri) }.getOrElse {
                _messages.tryEmit(UiText.Res(R.string.settings_read_failed))
                local.update { state -> state.copy(isWorking = false) }
                return@launch
            }
            backupRepository.inspect(json)
                .onSuccess { summary ->
                    pendingImportJson = json
                    local.update { it.copy(pendingImport = summary) }
                }
                .onFailure { _messages.tryEmit(describe(it)) }
            local.update { it.copy(isWorking = false) }
        }
    }

    fun confirmImport() {
        val json = pendingImportJson ?: return
        viewModelScope.launch {
            local.update { it.copy(isWorking = true, pendingImport = null) }
            pendingImportJson = null
            backupRepository.restore(json)
                .onSuccess {
                    // A restore replaces the movie rows, and the derived directors/actors go with them.
                    creditsBackfill.start()
                    _messages.tryEmit(UiText.Res(R.string.settings_imported))
                }
                .onFailure { _messages.tryEmit(failure(R.string.settings_import_failed, it)) }
            local.update { it.copy(isWorking = false) }
        }
    }

    fun cancelImport() {
        pendingImportJson = null
        local.update { it.copy(pendingImport = null) }
    }

    fun clearAllData() {
        viewModelScope.launch {
            local.update { it.copy(isWorking = true) }
            runCatching { backupRepository.clearAll() }
                .onSuccess { _messages.tryEmit(UiText.Res(R.string.settings_cleared)) }
                .onFailure { _messages.tryEmit(failure(R.string.settings_clear_failed, it)) }
            local.update { it.copy(isWorking = false) }
        }
    }

    private fun failure(@StringRes prefix: Int, error: Throwable): UiText = UiText.Res(prefix, listOf(describe(error)))

    private fun describe(error: Throwable): UiText = when {
        error is BackupFormatException -> UiText.Res(error.problem.messageRes())
        error is IOException -> UiText.Res(R.string.settings_file_error)
        else -> error.message?.let { UiText.Raw(it) } ?: UiText.Res(R.string.settings_unknown_error)
    }
}

@StringRes
private fun BackupProblem.messageRes(): Int = when (this) {
    BackupProblem.INVALID_FILE -> R.string.backup_invalid
    BackupProblem.NOT_WATCHLOG -> R.string.backup_not_watchlog
    BackupProblem.TOO_NEW -> R.string.backup_too_new
    BackupProblem.DUPLICATE_ENTRIES -> R.string.backup_duplicate_entries
    BackupProblem.ENTRY_MISSING_MOVIE -> R.string.backup_entry_missing_movie
    BackupProblem.RATING_OUT_OF_RANGE -> R.string.backup_bad_rating
    BackupProblem.SAVED_MOVIE_MISSING -> R.string.backup_saved_movie_missing
    BackupProblem.DUPLICATE_COLLECTIONS -> R.string.backup_duplicate_collections
    BackupProblem.COLLECTION_MOVIE_MISSING -> R.string.backup_collection_movie_missing
    BackupProblem.SAVED_SHOW_MISSING -> R.string.backup_saved_show_missing
    BackupProblem.COLLECTION_SHOW_MISSING -> R.string.backup_collection_show_missing
    BackupProblem.RANKING_INVALID -> R.string.backup_ranking_invalid
}
