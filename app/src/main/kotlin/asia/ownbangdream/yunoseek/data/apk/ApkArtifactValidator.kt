package asia.ownbangdream.yunoseek.data.apk

import android.content.Context
import android.os.Build
import java.io.File
import java.util.zip.ZipFile

internal data class ApkArtifactMetadata(
    val packageName: String?,
    val versionCode: Long?,
    val abis: Set<String>
)

internal data class ApkArtifactExpectation(
    val packageName: String,
    val versionCode: Long,
    val supportedAbis: Set<String>
)

internal fun isValidApkArtifact(
    metadata: ApkArtifactMetadata?,
    expectation: ApkArtifactExpectation
): Boolean {
    if (metadata == null) return false
    if (metadata.packageName != expectation.packageName) return false
    if (metadata.versionCode != expectation.versionCode) return false
    return metadata.abis.isEmpty() || metadata.abis.any(expectation.supportedAbis::contains)
}

internal fun inspectApkArtifact(
    context: Context,
    file: File
): ApkArtifactMetadata? {
    if (!file.isFile || file.length() <= 0L) return null
    val packageInfo = context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
        ?: return null
    val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        packageInfo.longVersionCode
    } else {
        @Suppress("DEPRECATION")
        packageInfo.versionCode.toLong()
    }
    val abis = runCatching {
        ZipFile(file).use { zip ->
            zip.entries().asSequence()
                .mapNotNull { entry ->
                    Regex("^lib/([^/]+)/.+$").matchEntire(entry.name)?.groupValues?.get(1)
                }
                .toSet()
        }
    }.getOrDefault(emptySet())
    return ApkArtifactMetadata(
        packageName = packageInfo.packageName,
        versionCode = versionCode,
        abis = abis
    )
}
