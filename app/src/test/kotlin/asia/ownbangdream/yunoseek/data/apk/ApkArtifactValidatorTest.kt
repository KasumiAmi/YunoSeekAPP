package asia.ownbangdream.yunoseek.data.apk

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ApkArtifactValidatorTest {

    private val expectation = ApkArtifactExpectation(
        packageName = "asia.ownbangdream.yunoseek",
        versionCode = 8,
        supportedAbis = setOf("x86_64", "arm64-v8a")
    )

    @Test
    fun `accepts matching package version and abi`() {
        assertThat(
            isValidApkArtifact(
                ApkArtifactMetadata(
                    packageName = "asia.ownbangdream.yunoseek",
                    versionCode = 8,
                    abis = setOf("x86_64")
                ),
                expectation
            )
        ).isTrue()
    }

    @Test
    fun `rejects package mismatch`() {
        assertThat(
            isValidApkArtifact(
                ApkArtifactMetadata("com.example.other", 8, setOf("x86_64")),
                expectation
            )
        ).isFalse()
    }

    @Test
    fun `rejects version mismatch`() {
        assertThat(
            isValidApkArtifact(
                ApkArtifactMetadata("asia.ownbangdream.yunoseek", 7, setOf("x86_64")),
                expectation
            )
        ).isFalse()
    }

    @Test
    fun `reports the actual and expected version when an update artifact is stale`() {
        assertThat(
            validateApkArtifact(
                ApkArtifactMetadata("asia.ownbangdream.yunoseek", 7, setOf("x86_64")),
                expectation
            )
        ).isEqualTo("APK version mismatch: expected 8, got 7")
    }

    @Test
    fun `rejects abi mismatch when artifact contains native libraries`() {
        assertThat(
            isValidApkArtifact(
                ApkArtifactMetadata("asia.ownbangdream.yunoseek", 8, setOf("armeabi-v7a")),
                expectation
            )
        ).isFalse()
    }

    @Test
    fun `accepts a pure kotlin artifact without native libraries`() {
        assertThat(
            isValidApkArtifact(
                ApkArtifactMetadata("asia.ownbangdream.yunoseek", 8, emptySet()),
                expectation
            )
        ).isTrue()
    }
}
