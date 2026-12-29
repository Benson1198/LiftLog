package com.liftlog.app.di

import com.liftlog.app.data.timer.RestTimerImpl
import com.liftlog.app.data.timer.VibrationRestAlert
import com.liftlog.app.domain.timer.RestAlert
import com.liftlog.app.domain.timer.RestTimer
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** A scope that lives as long as the app process, for work that must outlive a screen. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
object ScopeModule {
    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class TimerModule {
    @Binds
    abstract fun bindRestTimer(impl: RestTimerImpl): RestTimer

    @Binds
    abstract fun bindRestAlert(impl: VibrationRestAlert): RestAlert
}
