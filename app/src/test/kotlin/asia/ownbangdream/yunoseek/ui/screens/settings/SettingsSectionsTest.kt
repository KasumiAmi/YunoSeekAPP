package asia.ownbangdream.yunoseek.ui.screens.settings

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SettingsSectionsTest {

    @Test
    fun `appearance section contains only visual preferences`() {
        assertThat(settingsSectionFor(SettingsPreference.THEME))
            .isEqualTo(SettingsSection.APPEARANCE)
        assertThat(settingsSectionFor(SettingsPreference.DYNAMIC_COLOR))
            .isEqualTo(SettingsSection.APPEARANCE)
        assertThat(settingsSectionFor(SettingsPreference.LANGUAGE))
            .isNotEqualTo(SettingsSection.APPEARANCE)
        assertThat(settingsSectionFor(SettingsPreference.NOTIFICATION_PERMISSION))
            .isNotEqualTo(SettingsSection.APPEARANCE)
    }

    @Test
    fun `language and notification preferences have dedicated sections`() {
        assertThat(settingsSectionFor(SettingsPreference.LANGUAGE))
            .isEqualTo(SettingsSection.GENERAL)
        assertThat(settingsSectionFor(SettingsPreference.NOTIFICATION_PERMISSION))
            .isEqualTo(SettingsSection.NOTIFICATIONS)
    }
}
