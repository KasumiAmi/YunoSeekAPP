// app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/schedule/ScheduleViewModelTest.kt
package asia.ownbangdream.yunoseek.ui.screens.schedule

import asia.ownbangdream.yunoseek.data.remote.dto.AnimeDay
import asia.ownbangdream.yunoseek.data.remote.dto.AnimeItem
import asia.ownbangdream.yunoseek.data.remote.dto.AnimeScheduleDto
import asia.ownbangdream.yunoseek.data.repository.ScheduleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is Loading then Loaded on success`() = runTest(dispatcher) {
        val fake = FakeScheduleRepository(
            AnimeScheduleDto(
                schedule = listOf(
                    AnimeDay(day = "周一", anime = listOf(AnimeItem("A", "00:00")))
                )
            )
        )
        val vm = ScheduleViewModel(fake)
        advanceUntilIdle()

        val state = vm.state.value
        assertThat(state).isInstanceOf(ScheduleUiState.Loaded::class.java)
        val loaded = state as ScheduleUiState.Loaded
        assertThat(loaded.days).hasSize(1)
        assertThat(loaded.days[0].day).isEqualTo("周一")
        assertThat(loaded.days[0].anime[0].title).isEqualTo("A")
    }

    @Test
    fun `state is Error when repository throws`() = runTest(dispatcher) {
        val fake = FakeScheduleRepository(throwOnCall = RuntimeException("boom"))
        val vm = ScheduleViewModel(fake)
        advanceUntilIdle()

        val state = vm.state.value
        assertThat(state).isInstanceOf(ScheduleUiState.Error::class.java)
        assertThat((state as ScheduleUiState.Error).message).contains("boom")
    }

    @Test
    fun `load retry transitions from Error to Loaded`() = runTest(dispatcher) {
        val fake = FakeScheduleRepository(throwOnCall = RuntimeException("first"))
        val vm = ScheduleViewModel(fake)
        advanceUntilIdle()
        assertThat(vm.state.value).isInstanceOf(ScheduleUiState.Error::class.java)

        // 修复 fake，再 load()
        fake.throwOnCall = null
        fake.payload = AnimeScheduleDto(schedule = emptyList())
        vm.load()
        advanceUntilIdle()

        assertThat(vm.state.value).isInstanceOf(ScheduleUiState.Loaded::class.java)
    }
}

private class FakeScheduleRepository(
    var payload: AnimeScheduleDto = AnimeScheduleDto(emptyList()),
    var throwOnCall: Throwable? = null
) : ScheduleRepository {
    override suspend fun getAnimeSchedule(): AnimeScheduleDto {
        throwOnCall?.let { throw it }
        return payload
    }
}
