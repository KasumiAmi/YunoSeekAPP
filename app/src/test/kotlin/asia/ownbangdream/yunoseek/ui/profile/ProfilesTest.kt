package asia.ownbangdream.yunoseek.ui.profile

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ProfilesTest {

    @Test
    fun `has exactly 6 profiles`() {
        assertThat(Profiles.ALL).hasSize(6)
    }

    @Test
    fun `miyako profile is correct`() {
        val p = Profiles.MIYAKO
        assertThat(p.key).isEqualTo("miyako")
        assertThat(p.themeColor).isEqualTo(0xFF9977CC.toInt())
        assertThat(p.themeColorRgb).isNotNull()
    }

    @Test
    fun `yuno profile is correct`() {
        val p = Profiles.YUNO
        assertThat(p.key).isEqualTo("yuno")
        assertThat(p.themeColor).isEqualTo(0xFFEE5577.toInt())
    }

    @Test
    fun `ritsu profile is correct`() {
        val p = Profiles.RITSU
        assertThat(p.key).isEqualTo("ritsu")
        assertThat(p.themeColor).isEqualTo(0xFF4477CC.toInt())
    }

    @Test
    fun `getByKey returns correct profile`() {
        assertThat(Profiles.getByKey("miyako")).isEqualTo(Profiles.MIYAKO)
        assertThat(Profiles.getByKey("yuno")).isEqualTo(Profiles.YUNO)
        assertThat(Profiles.getByKey("ritsu")).isEqualTo(Profiles.RITSU)
        assertThat(Profiles.getByKey("arale")).isEqualTo(Profiles.ARALE)
        assertThat(Profiles.getByKey("nonoka")).isEqualTo(Profiles.NONOKA)
        assertThat(Profiles.getByKey("viola")).isEqualTo(Profiles.VIOLA)
    }

    @Test
    fun `getByKey returns null for unknown key`() {
        assertThat(Profiles.getByKey("unknown")).isNull()
    }

    @Test
    fun `all profiles have non-empty name`() {
        Profiles.ALL.forEach { p ->
            assertThat(p.name).isNotEmpty()
        }
    }

    @Test
    fun `all profiles have non-empty avatar URL`() {
        Profiles.ALL.forEach { p ->
            assertThat(p.avatar).isNotEmpty()
        }
    }

    @Test
    fun `all profiles have bio with non-empty role and tagline`() {
        Profiles.ALL.forEach { p ->
            assertThat(p.bioZhCn.role).isNotEmpty()
            assertThat(p.bioZhCn.tagline).isNotEmpty()
        }
    }

    @Test
    fun `randomProfile excludes given key`() {
        repeat(20) {
            val p = Profiles.randomProfile(excludeKey = "yuno")
            assertThat(p.key).isNotEqualTo("yuno")
        }
    }
}
