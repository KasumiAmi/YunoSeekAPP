package asia.ownbangdream.yunoseek.data.local

import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

class YunoSeekDatabaseMigrationTest {

    @Test
    fun `message version migration is registered from schema one to two`() {
        assertThat(YunoSeekDatabase.MIGRATION_1_2.startVersion).isEqualTo(1)
        assertThat(YunoSeekDatabase.MIGRATION_1_2.endVersion).isEqualTo(2)
    }
}
