package com.dvrviewer.app.di

import android.content.Context
import com.dvrviewer.app.player.ExoStreamPlayerFactory
import com.dvrviewer.app.player.StreamPlayerFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideStreamPlayerFactory(
        @ApplicationContext context: Context
    ): StreamPlayerFactory = ExoStreamPlayerFactory(context)
}
