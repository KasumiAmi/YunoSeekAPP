package asia.ownbangdream.yunoseek.ui.profile

import asia.ownbangdream.yunoseek.i18n.I18n
import asia.ownbangdream.yunoseek.i18n.Locale
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ProfileL10nTest {

    @BeforeEach
    fun setup() {
        I18n.setLocale(Locale.ZH_CN)
    }

    @AfterEach
    fun teardown() {
        I18n.setLocale(Locale.ZH_CN)
    }

    @Test
    fun `profileDisplayName returns localized name for ja-JP`() {
        I18n.setLocale(Locale.JA_JP)
        val yuno = Profiles.getByKey("yuno")!!
        assertThat(profileDisplayName(yuno)).isEqualTo("千石 由乃")
    }

    @Test
    fun `profileDisplayName falls back to canonical name when no L10N entry`() {
        val yuno = Profiles.getByKey("yuno")!!
        assertThat(profileDisplayName(yuno)).isEqualTo("千石由乃")
    }

    @Test
    fun `profileBio returns localized bio for zh-TW`() {
        I18n.setLocale(Locale.ZH_TW)
        val miyako = Profiles.getByKey("miyako")!!
        val bio = profileBio(miyako)
        assertThat(bio.role).isEqualTo("鍵盤手")
        assertThat(bio.tagline).contains("富士見夜子")
    }

    @Test
    fun `profileBio falls back to zh-CN canonical when no L10N entry`() {
        val yuno = Profiles.getByKey("yuno")!!
        val bio = profileBio(yuno)
        assertThat(bio.role).isEqualTo("DJ / Manipulator")
    }

    @Test
    fun `welcomeTitleForProfile yuno returns selfTalkWelcome`() {
        val yuno = Profiles.getByKey("yuno")!!
        val title = welcomeTitleForProfile(yuno)
        assertThat(title).isNotBlank()
        assertThat(title).isNotEqualTo("welcome")
    }

    @Test
    fun `profile localization can resolve explicit locale without changing global locale`() {
        val yuno = Profiles.getByKey("yuno")!!
        val chinese = welcomeTitleForProfile(yuno, Locale.ZH_CN)
        val japanese = welcomeTitleForProfile(yuno, Locale.JA_JP)

        assertThat(japanese).isNotEqualTo(chinese)
        assertThat(I18n.getLocale()).isEqualTo(Locale.ZH_CN)
    }

    @Test
    fun `welcomeTitleForProfile miyako returns profile-specific line`() {
        val miyako = Profiles.getByKey("miyako")!!
        val title = welcomeTitleForProfile(miyako)
        assertThat(title).isEqualTo("那个……我是藤都子")
    }

    @Test
    fun `welcomeTitleForProfile ja-JP miyako returns Japanese line`() {
        I18n.setLocale(Locale.JA_JP)
        val miyako = Profiles.getByKey("miyako")!!
        val title = welcomeTitleForProfile(miyako)
        assertThat(title).isEqualTo("あの……藤都子です")
    }

    @Test
    fun `welcomeTitleForProfile viola returns signature line`() {
        val viola = Profiles.getByKey("viola")!!
        val title = welcomeTitleForProfile(viola)
        assertThat(title).isEqualTo("火种燃尽之后会怎么样呢？")
    }

    @Test
    fun `randomProfile excludes current key`() {
        repeat(20) {
            val p = Profiles.randomProfile(excludeKey = "yuno")
            assertThat(p.key).isNotEqualTo("yuno")
        }
    }
}
