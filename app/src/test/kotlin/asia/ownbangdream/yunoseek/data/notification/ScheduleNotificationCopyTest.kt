package asia.ownbangdream.yunoseek.data.notification

import asia.ownbangdream.yunoseek.i18n.Locale
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ScheduleNotificationCopyTest {

    @Test
    fun `notification copy keeps the web schedule wording and episode`() {
        val copy = scheduleNotificationCopy(
            ScheduleNotificationPlan(
                targetAtMs = 0L,
                episodeNumber = 8,
                episodeTitleZh = "满分表现",
                episodeTitleJa = null,
                profileKey = "yuno",
                locale = Locale.ZH_CN
            )
        )

        assertThat(copy.title).isEqualTo("放送日程")
        assertThat(copy.body).contains("新一话开播啦", "第 8 话", "满分表现")
    }

    @Test
    fun `every built in profile has a localized permission prompt`() {
        listOf("miyako", "yuno", "ritsu", "arale", "nonoka", "viola").forEach { key ->
            val copy = notificationPermissionPrompt(key, Locale.ZH_CN)

            assertThat(copy.title).isNotBlank
            assertThat(copy.message).isNotBlank
            assertThat(copy.confirm).isNotBlank
            assertThat(copy.dismiss).isNotBlank
        }
    }

    @Test
    fun `yuno permission prompt keeps her restrained tone`() {
        val copy = notificationPermissionPrompt("yuno", Locale.ZH_CN)

        assertThat(copy.message).contains("别错过")
    }
}
