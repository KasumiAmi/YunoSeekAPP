package asia.ownbangdream.yunoseek.data.ip

import asia.ownbangdream.yunoseek.data.remote.dto.IpInfoDto
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class IpInfoMapperTest {

    @Test
    fun mainlandLocationUsesMappedProvinceCityAndLocalizedIsp() {
        val result = IpInfoMapper.map(
            IpInfoDto(
                ip = "1.2.3.4",
                country = "China",
                region = "Guangdong",
                city = "Shenzhen",
                organization = "China Mobile"
            )
        )

        assertThat(result.location).isEqualTo("广东 深圳 · 中国移动")
        assertThat(result.isMainlandChina).isTrue()
        assertThat(result.ip).isEqualTo("1.2.3.4")
    }

    @Test
    fun specialRegionsUseThreeExplicitChineseLabels() {
        assertThat(IpInfoMapper.map(IpInfoDto(country = "Hong Kong")).location).isEqualTo("中国香港")
        assertThat(IpInfoMapper.map(IpInfoDto(country = "Macau")).location).isEqualTo("中国澳门")
        assertThat(IpInfoMapper.map(IpInfoDto(country = "Taiwan")).location).isEqualTo("中国台湾")
    }

    @Test
    fun unknownCountryKeepsUsefulRemoteFields() {
        val result = IpInfoMapper.map(
            IpInfoDto(
                country = "Japan",
                region = "Tokyo",
                city = "Tokyo",
                organization = "Example ISP"
            )
        )

        assertThat(result.location).isEqualTo("Japan Tokyo Tokyo · Example ISP")
        assertThat(result.isMainlandChina).isFalse()
    }
}
