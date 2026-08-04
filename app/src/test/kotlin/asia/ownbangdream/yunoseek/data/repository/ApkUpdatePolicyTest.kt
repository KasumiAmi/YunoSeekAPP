package asia.ownbangdream.yunoseek.data.repository

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ApkUpdatePolicyTest {

    @Test
    fun `optional update is shown when it has not been skipped`() {
        val info = ApkUpdateInfo(
            hasUpdate = true,
            latestVersion = "2.1.0",
            latestVersionCode = 8,
            changelog = "fixes",
            forceUpdate = false
        )

        assertThat(shouldShowApkUpdate(info, skippedVersionCode = null)).isTrue()
    }

    @Test
    fun `optional update is hidden after user postpones that version`() {
        val info = ApkUpdateInfo(
            hasUpdate = true,
            latestVersion = "2.1.0",
            latestVersionCode = 8,
            changelog = null,
            forceUpdate = false
        )

        assertThat(shouldShowApkUpdate(info, skippedVersionCode = 8)).isFalse()
    }

    @Test
    fun `forced update ignores postponed version`() {
        val info = ApkUpdateInfo(
            hasUpdate = true,
            latestVersion = "2.1.0",
            latestVersionCode = 8,
            changelog = null,
            forceUpdate = true
        )

        assertThat(shouldShowApkUpdate(info, skippedVersionCode = 8)).isTrue()
    }

    @Test
    fun `missing or stale update is never shown`() {
        assertThat(
            shouldShowApkUpdate(
                ApkUpdateInfo(false, "2.1.0", 8, null, false),
                skippedVersionCode = null
            )
        ).isFalse()
        assertThat(
            shouldShowApkUpdate(
                ApkUpdateInfo(true, "2.1.0", null, null, false),
                skippedVersionCode = null
            )
        ).isFalse()
    }

    @Test
    fun `manual update check ignores postponed version but still requires a usable update`() {
        val available = ApkUpdateInfo(
            hasUpdate = true,
            latestVersion = "2.1.0",
            latestVersionCode = 8,
            changelog = "fixes",
            forceUpdate = false
        )

        assertThat(shouldShowApkUpdate(available, skippedVersionCode = 8)).isFalse()
        assertThat(shouldShowManualApkUpdate(available)).isTrue()
        assertThat(
            shouldShowManualApkUpdate(
                available.copy(hasUpdate = false)
            )
        ).isFalse()
        assertThat(
            shouldShowManualApkUpdate(
                available.copy(latestVersionCode = null)
            )
        ).isFalse()
    }
}
