package com.drdisagree.teledrive.presentation.preview

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.files.DeleteConsentRequest
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.media.LocalStreamServer
import com.drdisagree.teledrive.core.media.MediaSourceFactory
import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.LinkMetadata
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.PlaybackPositionRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.presentation.common.UserNotices
import com.drdisagree.teledrive.presentation.common.toUiText
import com.drdisagree.teledrive.presentation.navigation.Route
import com.drdisagree.teledrive.presentation.files.createPermanentShareLink
import com.drdisagree.teledrive.resources.preview_fetch_failed
import com.drdisagree.teledrive.resources.files_share_public_mixed_selection
import com.drdisagree.teledrive.resources.files_share_public_encrypted
import com.drdisagree.teledrive.resources.files_share_public_channel_missing
import com.drdisagree.teledrive.resources.files_share_not_published
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.message_download_queued
import com.drdisagree.teledrive.resources.message_file_deleted
import com.drdisagree.teledrive.resources.message_moved_to_trash
import com.drdisagree.teledrive.resources.message_renamed
import com.drdisagree.teledrive.resources.message_upload_queued
import com.drdisagree.teledrive.resources.preview_added_favorites
import com.drdisagree.teledrive.resources.preview_archived
import com.drdisagree.teledrive.resources.preview_hidden
import com.drdisagree.teledrive.resources.preview_local_copy_removed
import com.drdisagree.teledrive.resources.preview_nothing_to_remove
import com.drdisagree.teledrive.resources.preview_removed_favorites
import com.drdisagree.teledrive.resources.preview_unarchived
import com.drdisagree.teledrive.resources.preview_unhidden
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PreviewViewModel(
    savedStateHandle: SavedStateHandle,
    private val fileRepository: FileRepository,
    private val trashRepository: TrashRepository,
    private val transferRepository: TransferRepository,
    private val settingsRepository: SettingsRepository,
    private val contentResolver: PreviewContentResolver,
    private val mediaSourceFactory: MediaSourceFactory,
    private val localStreamServer: LocalStreamServer,
    private val notices: UserNotices,
    private val playbackPositions: PlaybackPositionRepository,
    private val telegramClient: TelegramClient
) : ViewModel() {

    private val route: Route.Preview = savedStateHandle.toRoute()

    private val _uiState = MutableStateFlow(PreviewUiState())
    val uiState: StateFlow<PreviewUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private val _infoTarget = MutableStateFlow<DriveFile?>(null)
    val infoTarget: StateFlow<DriveFile?> = _infoTarget.asStateFlow()

    private val _shareLinkRequests = Channel<String>(Channel.BUFFERED)
    val shareLinkRequests = _shareLinkRequests.receiveAsFlow()

    private val contentCache = mutableMapOf<String, StateFlow<PreviewContent>>()

    private val removedHere = mutableSetOf<String>()
    private var publicShareFile: DriveFile? = null

    init {
        viewModelScope.launch {
            val shareUsername = route.remoteChannelUsername
            val shareMessageId = route.remoteMessageId
            val target = if (!shareUsername.isNullOrBlank() && shareMessageId != null) {
                val chatId = telegramClient.resolvePublicChannel(shareUsername)
                val remote = chatId?.let { telegramClient.getDocument(it, shareMessageId) }
                remote?.takeIf { it.chatId == chatId }?.let(::toPublicShareFile)?.also {
                    publicShareFile = it
                }
            } else {
                fileRepository.getFile(route.fileId)
            }
            if (target == null) {
                _uiState.update { it.copy(closed = true) }
                return@launch
            }

            val prefs = settingsRepository.preferences.first()
            val categories = route.categories
                ?.split(CATEGORY_SEPARATOR)
                ?.mapNotNull { name -> runCatching { FileCategory.valueOf(name) }.getOrNull() }
                .orEmpty()
            val sortField = route.sortField
                ?.let { name -> runCatching { FileSortField.valueOf(name) }.getOrNull() }
                ?: prefs.sortField

            val spec = FileQuerySpec(
                folderId = route.folderId,
                filterByFolder = route.filterByFolder,
                categories = categories,
                nameQuery = route.nameQuery,
                favoritesOnly = route.favoritesOnly,
                availableOfflineOnly = route.availableOfflineOnly,
                hiddenOnly = route.hiddenOnly,
                archivedOnly = route.archivedOnly,
                showHidden = route.hiddenOnly || route.showHidden || target.isHidden,
                showArchived = route.archivedOnly || route.showArchived || target.isArchived,
                sortField = sortField,
                sortDirection = if (route.sortDescending) {
                    SortDirection.DESCENDING
                } else {
                    SortDirection.ASCENDING
                }
            )

            val files = if (publicShareFile?.id == target.id) {
                listOf(target)
            } else {
                val ids = fileRepository.fileIds(spec)
                val position = ids.indexOf(target.id)
                if (position < 0) {
                    listOf(target)
                } else {
                    val opened = PageWindow(ids, position, PAGE_WINDOW)
                    window = opened
                    filesFor(opened.initial)
                }
            }

            _uiState.update {
                it.copy(
                    files = files,
                    initialIndex = files.indexOfFirst { file -> file.id == target.id }
                        .coerceAtLeast(0),
                    ready = true
                )
            }
        }
    }


    private fun toPublicShareFile(remote: RemoteDocument): DriveFile {
        val timestamp = remote.dateSeconds.toLong() * 1_000L
        return DriveFile(
            id = "public-share-${remote.chatId}-${remote.messageId}",
            folderId = null,
            name = remote.fileName.ifBlank { "Shared file" },
            sizeBytes = remote.sizeBytes,
            mimeType = remote.mimeType.ifBlank { "application/octet-stream" },
            category = FileCategory.fromMimeType(remote.mimeType, remote.fileName),
            localPath = null,
            contentHash = null,
            chatId = remote.chatId,
            messageId = remote.messageId,
            remoteFileId = remote.remoteFileId,
            remoteUniqueId = remote.uniqueFileId,
            backupState = BackupState.BACKED_UP,
            isHidden = false,
            isArchived = false,
            isFavorite = false,
            isEncrypted = false,
            width = null,
            height = null,
            durationMs = null,
            trashedAt = null,
            createdAt = timestamp,
            modifiedAt = timestamp,
            addedAt = timestamp
        )
    }

    private var window: PageWindow? = null
    private var extending = false

    private suspend fun filesFor(ids: List<String>): List<DriveFile> {
        val byId = fileRepository.getFiles(ids).associateBy { it.id }
        return ids.mapNotNull { id -> byId[id]?.takeIf { it.id !in removedHere } }
    }

    fun onPageShown(fileId: String) {
        val files = _uiState.value.files
        val index = files.indexOfFirst { it.id == fileId }
        if (index < 0) return

        val nearby = files.subList(
            (index - CONTENT_KEPT).coerceAtLeast(0),
            (index + CONTENT_KEPT + 1).coerceAtMost(files.size)
        ).mapTo(HashSet()) { it.id }
        contentCache.keys.retainAll(nearby)

        val window = window ?: return
        if (extending) return

        if (window.keepAround(fileId, PAGE_WINDOW * 2)) {
            _uiState.update { state -> state.copy(files = state.files.filter { window.covers(it.id) }) }
        }

        val kept = _uiState.value.files
        val position = kept.indexOfFirst { it.id == fileId }
        val forward = position >= kept.size - PAGE_MARGIN && window.hasAfter
        val backward = position < PAGE_MARGIN && window.hasBefore
        if (!forward && !backward) return

        extending = true
        viewModelScope.launch {
            if (forward) {
                val more = filesFor(window.after())
                _uiState.update { state -> state.copy(files = state.files + more) }
            }

            if (backward) {
                val more = filesFor(window.before())
                _uiState.update { state -> state.copy(files = more + state.files) }
            }

            extending = false
        }
    }

    val backgroundPlayback: StateFlow<Boolean> = settingsRepository.preferences
        .map { it.backgroundPlayback }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val preferredAudioLanguage: StateFlow<String> = settingsRepository.preferences
        .map { it.preferredAudioLanguage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val preferredSubtitleLanguage: StateFlow<String> = settingsRepository.preferences
        .map { it.preferredSubtitleLanguage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    suspend fun resumePosition(fileId: String): Long = playbackPositions.resumePosition(fileId)

    fun savePosition(fileId: String, positionMs: Long, durationMs: Long) =
        playbackPositions.save(fileId, positionMs, durationMs)

    fun setPreferredAudioLanguage(language: String) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(preferredAudioLanguage = language) }
        }
    }

    fun setPreferredSubtitleLanguage(language: String) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(preferredSubtitleLanguage = language) }
        }
    }

    /**
     * Follows the row and transfer queue, so a started download shows progress and the viewer
     * switches when it lands.
     */
    fun contentFor(file: DriveFile): StateFlow<PreviewContent> =
        contentCache.getOrPut(file.id) {
            combine(
                fileRepository.observeFile(file.id),
                transferRepository.observeActiveForFile(file.id)
            ) { latest, transfer ->
                val incoming = transfer?.takeIf { it.type.isIncoming }
                (latest ?: file) to incoming
            }
                .distinctUntilChanged()
                .flatMapLatest { (latest, incoming) ->
                    if (incoming != null) {
                        flowOf(
                            PreviewContent.DownloadProgress(
                                transferred = incoming.transferredBytes,
                                total = incoming.sizeBytes
                            )
                        )
                    } else {
                        contentResolver.resolve(latest)
                    }
                }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(5_000),
                    PreviewContent.Loading
                )
        }

    fun copyableImagePath(file: DriveFile): String? {
        if (!MimeTypes.isImage(file.mimeType)) return null
        val content = contentCache[file.id]?.value as? PreviewContent.Image ?: return null
        return (content.model as? File)?.absolutePath
    }

    fun openablePath(file: DriveFile): String? =
        file.localPath?.takeIf { File(it).isFile } ?: contentResolver.cachedPathOf(file.id)

    suspend fun externalStreamUrl(file: DriveFile): String? {
        val source = mediaSourceFactory.sourceFor(file) ?: return null
        return localStreamServer.serve(file.name, file.mimeType, source)
    }

    fun observeFile(fileId: String): Flow<DriveFile?> {
        val shared = publicShareFile
        if (shared?.id == fileId) return flowOf(shared)

        return flow {
            fileRepository.reconcileLocalCopies(listOf(fileId))
            emitAll(
                fileRepository.observeFile(fileId).onEach { file ->
                    if (file == null || file.isTrashed) onFileGone(fileId)
                }
            )
        }
    }

    private fun onFileGone(fileId: String) {
        if (publicShareFile?.id == fileId || fileId in removedHere) return
        val files = _uiState.value.files
        if (files.none { it.id == fileId }) return

        removedHere += fileId
        notices.post(UiText.Resource(Res.string.message_file_deleted))

        val remaining = files.filterNot { it.id == fileId }
        _uiState.update { it.copy(files = remaining, closed = remaining.isEmpty()) }
    }

    fun shareLink(file: DriveFile) {
        viewModelScope.launch {
            val preferences = settingsRepository.preferences.first()
            val publicChatId = preferences.publicShareChatId
            val publicUsername = preferences.publicShareUsername

            if (publicChatId == null) {
                _messages.tryEmit(UiText.Resource(Res.string.files_share_public_channel_missing))
                return@launch
            }
            if (file.chatId != publicChatId) {
                _messages.tryEmit(UiText.Resource(Res.string.files_share_public_mixed_selection))
                return@launch
            }
            if (file.messageId == null) {
                _messages.tryEmit(UiText.Resource(Res.string.files_share_not_published))
                return@launch
            }
            if (file.isEncrypted) {
                _messages.tryEmit(UiText.Resource(Res.string.files_share_public_encrypted))
                return@launch
            }
            if (publicUsername.isNullOrBlank()) {
                _messages.tryEmit(UiText.Resource(Res.string.files_share_public_channel_missing))
                return@launch
            }

            try {
                val link = createPermanentShareLink(
                    name = file.name,
                    mimeType = file.mimeType,
                    sizeBytes = file.sizeBytes,
                    telegramUsername = publicUsername,
                    messageId = requireNotNull(file.messageId).toString()
                )
                _shareLinkRequests.send(link)
            } catch (error: Throwable) {
                _messages.tryEmit(
                    UiText.Plain(error.message ?: "تعذر إنشاء رابط المشاركة. تحقق من اتصال Firebase.")
                )
            }
        }
    }

    fun download(file: DriveFile) {
        if (publicShareFile?.id == file.id) {
            if (file.remoteFileId == null) {
                _messages.tryEmit(UiText.Resource(Res.string.preview_fetch_failed))
                return
            }
            viewModelScope.launch {
                runCatching {
                    val cached = contentResolver.fetchPublicShare(file)
                        ?: error("Telegram did not produce a readable cached file")
                    val updated = file.copy(localPath = cached.absolutePath)
                    publicShareFile = updated
                    contentCache.remove(file.id)
                    _uiState.update { state ->
                        state.copy(files = state.files.map {
                            if (it.id == file.id) updated else it
                        })
                    }
                }.onFailure {
                    _messages.tryEmit(UiText.Resource(Res.string.preview_fetch_failed))
                }
            }
            return
        }

        viewModelScope.launch {
            when (val result = transferRepository.enqueueDownload(file.id)) {
                is AppResult.Success -> _messages.tryEmit(UiText.Resource(Res.string.message_download_queued))
                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    fun upload(file: DriveFile) {
        if (publicShareFile?.id == file.id) return
        viewModelScope.launch {
            when (val result = transferRepository.enqueueUpload(file.id)) {
                is AppResult.Success -> _messages.tryEmit(UiText.Resource(Res.string.message_upload_queued))
                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    private val _deleteConsentRequests =
        MutableSharedFlow<DeleteConsentRequest>(extraBufferCapacity = 1)
    val deleteConsentRequests = _deleteConsentRequests.asSharedFlow()
    private var pendingLocalCopyId: String? = null

    fun freeUpSpace(file: DriveFile) {
        if (publicShareFile?.id == file.id) return
        removeLocalCopy(file.id)
    }

    fun retryLocalCopyRemoval() {
        pendingLocalCopyId?.let(::removeLocalCopy)
    }

    private suspend fun refreshFile(fileId: String) {
        val updated = fileRepository.getFiles(listOf(fileId)).firstOrNull() ?: return
        _uiState.update { state ->
            state.copy(files = state.files.map { if (it.id == fileId) updated else it })
        }
    }

    private fun removeLocalCopy(fileId: String) {
        viewModelScope.launch {
            when (val result = fileRepository.deleteLocalCopy(listOf(fileId))) {
                is AppResult.Success -> {
                    val consent = result.value.consentRequest

                    if (consent != null) {
                        pendingLocalCopyId = fileId
                        _deleteConsentRequests.tryEmit(consent)
                    } else {
                        pendingLocalCopyId = null
                        _messages.tryEmit(
                            if (result.value.deletedCount > 0) {
                                UiText.Resource(Res.string.preview_local_copy_removed)
                            } else {
                                UiText.Resource(Res.string.preview_nothing_to_remove)
                            }
                        )
                    }

                    refreshFile(fileId)
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    fun setFavorite(file: DriveFile, favorite: Boolean) {
        if (publicShareFile?.id == file.id) return
        viewModelScope.launch {
            fileRepository.setFilesFavorite(listOf(file.id), favorite)
            refreshFile(file.id)
            _messages.tryEmit(
                if (favorite) UiText.Resource(Res.string.preview_added_favorites) else UiText.Resource(
                    Res.string.preview_removed_favorites
                )
            )
        }
    }

    fun setHidden(file: DriveFile, hidden: Boolean) {
        if (publicShareFile?.id == file.id) return
        viewModelScope.launch {
            fileRepository.setFilesHidden(listOf(file.id), hidden)
            refreshFile(file.id)
            _messages.tryEmit(
                if (hidden) UiText.Resource(Res.string.preview_hidden) else UiText.Resource(
                    Res.string.preview_unhidden
                )
            )
        }
    }

    fun setArchived(file: DriveFile, archived: Boolean) {
        if (publicShareFile?.id == file.id) return
        viewModelScope.launch {
            fileRepository.setFilesArchived(listOf(file.id), archived)
            refreshFile(file.id)
            _messages.tryEmit(
                if (archived) UiText.Resource(Res.string.preview_archived) else UiText.Resource(
                    Res.string.preview_unarchived
                )
            )
        }
    }

    fun rename(file: DriveFile, newName: String) {
        if (publicShareFile?.id == file.id) return
        viewModelScope.launch {
            when (val result = fileRepository.renameFile(file.id, newName)) {
                is AppResult.Success -> {
                    refreshFile(file.id)
                    _messages.tryEmit(UiText.Resource(Res.string.message_renamed))
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    fun moveToTrash(file: DriveFile) {
        if (publicShareFile?.id == file.id) return
        removedHere += file.id

        viewModelScope.launch {
            trashRepository.moveFilesToTrash(listOf(file.id))
            _messages.tryEmit(UiText.Resource(Res.string.message_moved_to_trash))

            val remaining = _uiState.value.files.filterNot { it.id == file.id }
            if (remaining.isEmpty()) {
                _uiState.update { it.copy(closed = true) }
            } else {
                _uiState.update { it.copy(files = remaining) }
            }
        }
    }

    val textScale: StateFlow<Float> = settingsRepository.preferences
        .map { it.textPreviewScale }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 1f)

    fun setTextScale(scale: Float) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(textPreviewScale = scale) }
        }
    }

    private val linkCache = mutableMapOf<String, LinkMetadata?>()

    suspend fun linkPreview(url: String): LinkMetadata? {
        if (linkCache.containsKey(url)) return linkCache[url]
        return fileRepository.linkPreview(url).also { linkCache[url] = it }
    }

    fun showInfo(file: DriveFile) {
        viewModelScope.launch {
            _infoTarget.update { fileRepository.getFile(file.id) ?: file }
        }
    }

    fun dismissInfo() = _infoTarget.update { null }

    companion object {
        private const val PAGE_WINDOW = 100
        private const val PAGE_MARGIN = 20
        private const val CONTENT_KEPT = 5
    }
}
