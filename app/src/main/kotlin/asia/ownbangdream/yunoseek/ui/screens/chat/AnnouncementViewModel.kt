package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.remote.dto.AnnouncementDto
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import asia.ownbangdream.yunoseek.ui.components.announcementIdentity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class AnnouncementUiState(
    val announcement: AnnouncementDto? = null,
    val history: List<AnnouncementDto> = emptyList(),
    val unread: Boolean = false,
    val bannerDismissed: Boolean = false,
    val detailVisible: Boolean = false,
    val loading: Boolean = false
)

@HiltViewModel
class AnnouncementViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val announcementHistory = MutableStateFlow<List<AnnouncementDto>>(emptyList())
    private val dismissedIdentity = MutableStateFlow<String?>(null)
    private val detailVisible = MutableStateFlow(false)
    private val loading = MutableStateFlow(false)
    private val refreshMutex = Mutex()

    val state: StateFlow<AnnouncementUiState> = combine(
        announcementHistory,
        dismissedIdentity,
        detailVisible,
        loading,
        settingsRepository.settingsFlow
    ) { items, dismissed, details, isLoading, settings ->
        val latest = items.firstOrNull()
        val identity = announcementIdentity(latest)
        AnnouncementUiState(
            announcement = latest,
            history = items,
            unread = identity != null && identity != settings.announcementSeen,
            bannerDismissed = identity != null && identity == dismissed,
            detailVisible = details,
            loading = isLoading
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        AnnouncementUiState()
    )

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { refreshNow() }
    }

    fun openDetails() {
        detailVisible.value = true
        val identity = announcementIdentity(announcementHistory.value.firstOrNull()) ?: return
        viewModelScope.launch {
            runCatching { settingsRepository.setAnnouncementSeen(identity) }
        }
    }

    fun closeDetails() {
        detailVisible.value = false
    }

    fun dismissBanner() {
        dismissedIdentity.value = announcementIdentity(announcementHistory.value.firstOrNull())
    }

    private suspend fun refreshNow() {
        refreshMutex.withLock {
            loading.value = true
            try {
                val next = chatRepository.getAnnouncement().toAnnouncementHistory()
                val previousIdentity = announcementIdentity(announcementHistory.value.firstOrNull())
                val nextIdentity = announcementIdentity(next.firstOrNull())
                announcementHistory.value = next
                if (previousIdentity != nextIdentity) {
                    dismissedIdentity.value = null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Keep the last successful announcement and leave the chat usable.
            } finally {
                loading.value = false
            }
        }
    }

}
