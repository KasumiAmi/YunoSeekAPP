package asia.ownbangdream.yunoseek.data.repository

/**
 * Decides whether an optional APK update should be surfaced again.
 *
 * A postponed version is only suppressed for optional releases. Mandatory
 * releases must remain visible so a security or compatibility fix cannot be
 * hidden by an earlier "Later" action.
 */
internal fun shouldShowApkUpdate(
    info: ApkUpdateInfo,
    skippedVersionCode: Int?
): Boolean = info.hasUpdate && info.latestVersionCode != null && (
    info.forceUpdate || info.latestVersionCode != skippedVersionCode
)

/** Manual checks are explicit user intent, so they can revisit a postponed version. */
internal fun shouldShowManualApkUpdate(info: ApkUpdateInfo): Boolean =
    info.hasUpdate && info.latestVersionCode != null
