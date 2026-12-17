package com.bootscreen.debtnote.di
import com.bootscreen.debtnote.core.time.Clock
import com.bootscreen.debtnote.core.time.SystemClock
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {
 @Binds @Singleton abstract fun bindClock(implementation:SystemClock):Clock
}
