package asia.ownbangdream.yunoseek.ui.screens.chat

import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.remote.dto.AnnouncementDto
import asia.ownbangdream.yunoseek.data.repository.AnnouncementRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class AnnouncementViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository: AnnouncementRepository = mock()
    private val settingsRepository: SettingsRepository = mock()
    private lateinit var settingsFlow: MutableStateFlow<Settings>

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        settingsFlow = MutableStateFlow(Settings())
        whenever(settingsRepository.settingsFlow).thenReturn(settingsFlow)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `does not refresh before the visible screen requests it`() = runTest(dispatcher) {
        AnnouncementViewModel(repository, settingsRepository)

        runCurrent()

        verify(repository, org.mockito.kotlin.never()).getAnnouncement()
    }

    @Test
    fun `successful refresh exposes announcement and unread state`() = runTest(dispatcher) {
        val item = AnnouncementDto("a1", "Title", "Body", "2026-08-01")
        whenever(repository.getAnnouncement()).thenReturn(item)
        val vm = AnnouncementViewModel(repository, settingsRepository)

        vm.refresh()
        runCurrent()

        assertThat(vm.state.value.announcement).isEqualTo(item)
        assertThat(vm.state.value.unread).isTrue()
    }

    @Test
    fun `successful refresh exposes complete history and newest announcement`() = runTest(dispatcher) {
        val latest = AnnouncementDto("a1", "Latest", "Body 1", updatedAt = 30L)
        val older = AnnouncementDto("a2", "Older", "Body 2", updatedAt = 20L)
        whenever(repository.getAnnouncement()).thenReturn(
            AnnouncementDto(
                title = latest.title,
                content = latest.content,
                updatedAt = latest.updatedAt,
                announcements = listOf(latest, older)
            )
        )
        val vm = AnnouncementViewModel(repository, settingsRepository)
        vm.refresh()

        runCurrent()

        assertThat(vm.state.value.announcement).isEqualTo(latest)
        assertThat(vm.state.value.history).containsExactly(latest, older)
    }

    @Test
    fun `refresh failure keeps previous announcement`() = runTest(dispatcher) {
        val item = AnnouncementDto("a1", "Title", "Body", "2026-08-01")
        whenever(repository.getAnnouncement()).thenReturn(item)
        val vm = AnnouncementViewModel(repository, settingsRepository)
        vm.refresh()
        runCurrent()
        whenever(repository.getAnnouncement()).thenThrow(IllegalStateException("offline"))

        vm.refresh()
        runCurrent()

        assertThat(vm.state.value.announcement).isEqualTo(item)
    }

    @Test
    fun `open details marks current identity as seen`() = runTest(dispatcher) {
        val item = AnnouncementDto("a1", "Title", "Body", "2026-08-01")
        whenever(repository.getAnnouncement()).thenReturn(item)
        val vm = AnnouncementViewModel(repository, settingsRepository)
        vm.refresh()
        runCurrent()

        vm.openDetails()
        runCurrent()

        assertThat(vm.state.value.detailVisible).isTrue()
        verify(settingsRepository).setAnnouncementSeen("a1|2026-08-01|Title|Body")
    }

    @Test
    fun `dismiss only hides the current banner and does not mark it read`() = runTest(dispatcher) {
        val item = AnnouncementDto("a1", "Title", "Body", "2026-08-01")
        whenever(repository.getAnnouncement()).thenReturn(item)
        val vm = AnnouncementViewModel(repository, settingsRepository)
        vm.refresh()
        runCurrent()

        vm.dismissBanner()
        runCurrent()

        assertThat(vm.state.value.bannerDismissed).isTrue()
        verify(settingsRepository, org.mockito.kotlin.never()).setAnnouncementSeen(any())
    }
}
