// app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ApkUpdateRepositoryTest.kt
package asia.ownbangdream.yunoseek.data.repository

import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.remote.dto.ApkUpdateDto
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class ApkUpdateRepositoryTest {

    private val api: YunoSeekApi = mock()

    @Test
    fun `checkUpdate returns hasUpdate true when latestVersionCode greater`() = runTest {
        whenever(api.checkApkUpdate(100, "arm64-v8a")).thenReturn(
            ApkUpdateDto(
                latestVersion = "2.0",
                latestVersionCode = 200,
                changelog = "fix",
                forceUpdate = false,
                githubReleaseUrl = "https://github.com/example/app/releases/tag/v2.0"
            )
        )
        val repo = ApkUpdateRepository(api)
        val result = repo.checkUpdate(currentVersionCode = 100, abi = "arm64-v8a")
        assertThat(result.hasUpdate).isTrue()
        assertThat(result.latestVersion).isEqualTo("2.0")
        assertThat(result.latestVersionCode).isEqualTo(200)
        assertThat(result.forceUpdate).isFalse()
        assertThat(result.githubReleaseUrl)
            .isEqualTo("https://github.com/example/app/releases/tag/v2.0")
    }

    @Test
    fun `checkUpdate returns hasUpdate false when latestVersionCode equal or less`() = runTest {
        whenever(api.checkApkUpdate(200, "arm64-v8a")).thenReturn(
            ApkUpdateDto(latestVersion = "2.0", latestVersionCode = 200, changelog = null, forceUpdate = false)
        )
        val repo = ApkUpdateRepository(api)
        val result = repo.checkUpdate(currentVersionCode = 200, abi = "arm64-v8a")
        assertThat(result.hasUpdate).isFalse()
    }

    @Test
    fun `checkUpdate returns hasUpdate false on null latestVersionCode`() = runTest {
        whenever(api.checkApkUpdate(100, "arm64-v8a")).thenReturn(
            ApkUpdateDto(latestVersion = null, latestVersionCode = null, changelog = null, forceUpdate = false)
        )
        val repo = ApkUpdateRepository(api)
        val result = repo.checkUpdate(currentVersionCode = 100, abi = "arm64-v8a")
        assertThat(result.hasUpdate).isFalse()
    }

    @Test
    fun `downloadUrl constructed from base url and abi`() = runTest {
        val repo = ApkUpdateRepository(api)
        val url = repo.downloadUrl("arm64-v8a")
        assertThat(url).isEqualTo("https://yunoseek.ownbangdream.asia/api/apk/download?abi=arm64-v8a")
    }
}
