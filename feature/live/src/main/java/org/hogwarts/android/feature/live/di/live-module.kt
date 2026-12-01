package org.hogwarts.android.feature.live.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import org.hogwarts.android.core.data.tenant.TenantContext
import org.hogwarts.android.feature.live.data.remote.LiveApi
import org.hogwarts.android.feature.live.data.repository.LandingCache
import org.hogwarts.android.feature.live.data.repository.LiveRepository
import org.hogwarts.android.feature.live.data.repository.LiveRepositoryImpl
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LiveModule {

    @Provides
    @Singleton
    fun provideLiveApi(retrofit: Retrofit): LiveApi = retrofit.create(LiveApi::class.java)

    @Provides
    @Singleton
    fun provideLandingCache(
        @ApplicationContext context: Context,
        tenantContext: TenantContext,
        json: Json,
    ): LandingCache = LandingCache(context, tenantContext, json)

    @Provides
    @Singleton
    fun provideLiveRepository(api: LiveApi, landingCache: LandingCache): LiveRepository =
        LiveRepositoryImpl(api, landingCache)
}
