package org.hogwarts.android.feature.magazine.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.hogwarts.android.feature.magazine.data.remote.MagazineApi
import org.hogwarts.android.feature.magazine.data.repository.MagazineRepository
import org.hogwarts.android.feature.magazine.data.repository.MagazineRepositoryImpl
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MagazineModule {
    @Provides
    @Singleton
    fun provideMagazineApi(retrofit: Retrofit): MagazineApi = retrofit.create(MagazineApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class MagazineBindings {
    @Binds
    @Singleton
    abstract fun bindMagazineRepository(impl: MagazineRepositoryImpl): MagazineRepository
}
