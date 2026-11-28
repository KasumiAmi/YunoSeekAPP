// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ApkUpdateRepository.kt
package asia.ownbangdream.yunoseek.data.repository

import asia.ownbangdream.yunoseek.data.remote.ServiceEndpoint
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi

/**
 * APK 自更新检查结果。
 */
data class ApkUpdateInfo(
    val hasUpdate: Boolean,
    val latestVersion: String?,
    val latestVersionCode: Int?,
    val changelog: String?,
    val forceUpdate: Boolean,
    val githubReleaseUrl: String? = null
)

/**
 * APK 自更新 Repository（spec Phase 5.4）。
 *
 * 通过 [YunoSeekApi.checkApkUpdate] 查询服务端最新版本，并与本地 versionCode 比较决定是否需要更新。
 */
class ApkUpdateRepository(
    private val api: YunoSeekApi
) {
    companion object {
        private const val BASE_URL = ServiceEndpoint.BASE_URL
    }

    suspend fun checkUpdate(currentVersionCode: Int, abi: String): ApkUpdateInfo {
        val dto = api.checkApkUpdate(currentVersionCode, abi)
        val hasUpdate = dto.latestVersionCode != null && dto.latestVersionCode > currentVersionCode
        return ApkUpdateInfo(
            hasUpdate = hasUpdate,
            latestVersion = dto.latestVersion,
            latestVersionCode = dto.latestVersionCode,
            changelog = dto.changelog,
            forceUpdate = dto.forceUpdate,
            githubReleaseUrl = dto.githubReleaseUrl
        )
    }

    fun downloadUrl(abi: String): String = "$BASE_URL/api/apk/download?abi=$abi"
}
