package asia.ownbangdream.yunoseek.data.repository

import kotlinx.serialization.json.Json
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ServiceRouteTest {

    @Test
    fun `maps primary and fallback states to the displayed routes`() {
        assertThat(ServiceRoute.fromJson(Json.parseToJsonElement("{\"state\":\"primary\"}")))
            .isEqualTo(ServiceRoute.PRIMARY)
        assertThat(ServiceRoute.fromJson(Json.parseToJsonElement("{\"state\":\"fallback\"}")))
            .isEqualTo(ServiceRoute.FALLBACK)
    }

    @Test
    fun `does not label an outage as a healthy fallback route`() {
        assertThat(ServiceRoute.fromJson(Json.parseToJsonElement("{\"state\":\"outage\"}")))
            .isEqualTo(ServiceRoute.UNKNOWN)
    }
}
