// app/src/main/kotlin/asia/ownbangdream/yunoseek/di/ScheduleModule.kt
package asia.ownbangdream.yunoseek.di

import asia.ownbangdream.yunoseek.data.repository.ScheduleRepository
import asia.ownbangdream.yunoseek.data.repository.ScheduleRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Schedule Hilt 模块：绑定接口到实现。
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ScheduleModule {

    @Binds
    @Singleton
    abstract fun bindScheduleRepository(impl: ScheduleRepositoryImpl): ScheduleRepository
}
