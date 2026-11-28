package asia.ownbangdream.yunoseek.ui.screens.settings

internal enum class SettingsPreference {
    THEME,
    DYNAMIC_COLOR,
    LANGUAGE,
    NOTIFICATION_PERMISSION,
    HANDOFF,
    ARCHIVE,
    ABOUT
}

internal enum class SettingsSection(val titleKey: String) {
    APPEARANCE("groupAppearance"),
    GENERAL("groupGeneral"),
    NOTIFICATIONS("groupNotifications"),
    CONVERSATION("groupConversation"),
    ABOUT("groupAbout")
}

internal fun settingsSectionFor(preference: SettingsPreference): SettingsSection = when (preference) {
    SettingsPreference.THEME,
    SettingsPreference.DYNAMIC_COLOR -> SettingsSection.APPEARANCE
    SettingsPreference.LANGUAGE -> SettingsSection.GENERAL
    SettingsPreference.NOTIFICATION_PERMISSION -> SettingsSection.NOTIFICATIONS
    SettingsPreference.HANDOFF,
    SettingsPreference.ARCHIVE -> SettingsSection.CONVERSATION
    SettingsPreference.ABOUT -> SettingsSection.ABOUT
}
