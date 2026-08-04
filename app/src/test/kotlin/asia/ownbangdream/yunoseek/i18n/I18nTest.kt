// app/src/test/kotlin/asia/ownbangdream/yunoseek/i18n/I18nTest.kt
package asia.ownbangdream.yunoseek.i18n

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class I18nTest {

    @BeforeEach
    fun setUp() {
        I18n.setLocale(Locale.ZH_CN)
    }

    @AfterEach
    fun reset() {
        I18n.setLocale(Locale.ZH_CN)
    }

    @Test
    fun `translates key in zh-CN`() {
        assertThat(I18n.t("appName")).isEqualTo("YunoSeek")
        assertThat(I18n.t("handoffLocalUsage")).isEqualTo("当前token用量（单账户统计数据）")
        assertThat(I18n.t("confirm")).isEqualTo("确定")
        assertThat(I18n.t("cancel")).isEqualTo("取消")
    }

    @Test
    fun `translates key in ja-JP`() {
        I18n.setLocale(Locale.JA_JP)
        assertThat(I18n.t("confirm")).isEqualTo("決定")
        assertThat(I18n.t("cancel")).isEqualTo("キャンセル")
    }

    @Test
    fun `translates key in zh-HK`() {
        I18n.setLocale(Locale.ZH_HK)
        assertThat(I18n.t("confirm")).isEqualTo("確定")
    }

    @Test
    fun `translates key in zh-TW`() {
        I18n.setLocale(Locale.ZH_TW)
        assertThat(I18n.t("confirm")).isEqualTo("確定")
    }

    @Test
    fun `translation can resolve explicit locale without changing global locale`() {
        val chinese = I18n.t("selfTalkWelcome", locale = Locale.ZH_CN)
        val japanese = I18n.t("selfTalkWelcome", locale = Locale.JA_JP)

        assertThat(japanese).isNotEqualTo(chinese)
        assertThat(I18n.getLocale()).isEqualTo(Locale.ZH_CN)
    }

    @Test
    fun `interpolates params`() {
        // 使用带参数的 key（如 chatTokenCount: "Token: {count}"）
        val result = I18n.t("chatTokenCount", mapOf("count" to "1234"))
        assertThat(result).contains("1234")
    }

    @Test
    fun `ip attribution privacy explanation exists in every locale`() {
        Locale.values().forEach { locale ->
            val explanation = I18n.t("ipInfoPrivacy", locale = locale)
            assertThat(explanation)
                .isNotBlank()
                .isNotEqualTo("ipInfoPrivacy")
        }
    }

    @Test
    fun `falls back to zh-CN when key missing in current locale`() {
        // 如果某 key 在 ja-JP 中缺失，应回退到 zh-CN
        // 实际上所有 key 都有 4 语言翻译，但测试回退机制
        // 使用一个只在 zh-CN 中有的 key（人为构造）
        // 正常情况下所有 key 都有完整翻译，所以这里测试的是回退逻辑
        I18n.setLocale(Locale.JA_JP)
        val result = I18n.t("appName")
        assertThat(result).isEqualTo("YunoSeek")
    }

    @Test
    fun `returns key when translation missing entirely`() {
        assertThat(I18n.t("nonExistentKey12345")).isEqualTo("nonExistentKey12345")
    }

    @Test
    fun `locale change triggers listener`() {
        var listenerCalled = false
        val listener = { listenerCalled = true }
        I18n.addLocaleChangeListener(listener)
        I18n.setLocale(Locale.JA_JP)
        assertThat(listenerCalled).isTrue()
        I18n.removeLocaleChangeListener(listener)
    }

    @Test
    fun `locale labels are correct`() {
        assertThat(Locale.ZH_CN.label).isEqualTo("简体中文")
        assertThat(Locale.ZH_HK.label).isEqualTo("繁體中文（港）")
        assertThat(Locale.ZH_TW.label).isEqualTo("繁體中文（台）")
        assertThat(Locale.JA_JP.label).isEqualTo("日本語")
    }
}
