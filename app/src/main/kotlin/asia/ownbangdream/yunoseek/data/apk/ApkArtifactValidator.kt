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
): Boolean = validateApkArtifact(metadata, expectation) == null

internal fun validateApkArtifact(
    metadata: ApkArtifactMetadata?,
    expectation: ApkArtifactExpectation
): String? {
    if (metadata == null) return "Invalid APK update"
    if (metadata.packageName != expectation.packageName) {
        return "APK package mismatch: expected ${expectation.packageName}, got ${metadata.packageName ?: "unknown"}"
    }
    if (metadata.versionCode != expectation.versionCode) {
        return "APK version mismatch: expected ${expectation.versionCode}, got ${metadata.versionCode ?: "unknown"}"
    }
    if (metadata.abis.isNotEmpty() && metadata.abis.none(expectation.supportedAbis::contains)) {
        return "APK ABI mismatch: supported ${expectation.supportedAbis.sorted().joinToString()}, got ${metadata.abis.sorted().joinToString()}"
    }
    return null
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
