package asia.ownbangdream.yunoseek.data.remote

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ServiceEndpointTest {

    @Test
    fun `production base urls keep the expected slash contract`() {
        assertThat(ServiceEndpoint.BASE_URL)
            .isEqualTo("https://yunoseek.ownbangdream.asia")
        assertThat(ServiceEndpoint.BASE_URL_WITH_SLASH)
            .isEqualTo("https://yunoseek.ownbangdream.asia/")
    }
}
