package org.hogwarts.android.feature.podcast.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.hogwarts.android.feature.podcast.data.remote.PodcastApi
import org.hogwarts.android.feature.podcast.data.repository.PodcastRepository
import org.hogwarts.android.feature.podcast.data.repository.PodcastRepositoryImpl
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PodcastModule {
    @Provides
    @Singleton
    fun providePodcastApi(retrofit: Retrofit): PodcastApi = retrofit.create(PodcastApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class PodcastBindings {
    @Binds
    @Singleton
    abstract fun bindPodcastRepository(impl: PodcastRepositoryImpl): PodcastRepository
}
