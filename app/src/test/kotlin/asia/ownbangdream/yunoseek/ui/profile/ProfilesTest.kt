// app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/profile/ProfilesTest.kt
package asia.ownbangdream.yunoseek.ui.profile

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ProfilesTest {

    @Test
    fun `has exactly 5 profiles`() {
        assertThat(Profiles.ALL).hasSize(5)
    }

    @Test
    fun `miyako profile is correct`() {
        val p = Profiles.MIYAKO
        assertThat(p.key).isEqualTo("miyako")
        assertThat(p.themeColor).isEqualTo(0xFF6B73B8.toInt())
        assertThat(p.themeColorRgb).isNotNull()
    }

    @Test
    fun `yuno profile is correct`() {
        val p = Profiles.YUNO
        assertThat(p.key).isEqualTo("yuno")
        assertThat(p.themeColor).isEqualTo(0xFFE91E63.toInt())
    }

    @Test
    fun `ritsu profile is correct`() {
        val p = Profiles.RITSU
        assertThat(p.key).isEqualTo("ritsu")
        assertThat(p.themeColor).isEqualTo(0xFF4CAF50.toInt())
    }

    @Test
    fun `getByKey returns correct profile`() {
        assertThat(Profiles.getByKey("miyako")).isEqualTo(Profiles.MIYAKO)
        assertThat(Profiles.getByKey("yuno")).isEqualTo(Profiles.YUNO)
        assertThat(Profiles.getByKey("ritsu")).isEqualTo(Profiles.RITSU)
        assertThat(Profiles.getByKey("arale")).isEqualTo(Profiles.ARALE)
        assertThat(Profiles.getByKey("nonoka")).isEqualTo(Profiles.NONOKA)
    }

    @Test
    fun `getByKey returns null for unknown key`() {
        assertThat(Profiles.getByKey("unknown")).isNull()
    }

    @Test
    fun `all profiles have non-empty displayName`() {
        Profiles.ALL.forEach { p ->
            assertThat(p.displayName).isNotEmpty()
        }
    }
}
