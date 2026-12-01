package org.hogwarts.android.feature.assignments.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.hogwarts.android.feature.assignments.data.remote.AssignmentsApi
import org.hogwarts.android.feature.assignments.data.repository.AssignmentsRepository
import org.hogwarts.android.feature.assignments.data.repository.AssignmentsRepositoryImpl
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AssignmentsModule {
    @Provides
    @Singleton
    fun provideAssignmentsApi(retrofit: Retrofit): AssignmentsApi = retrofit.create(AssignmentsApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AssignmentsBindings {
    @Binds
    @Singleton
    abstract fun bindAssignmentsRepository(impl: AssignmentsRepositoryImpl): AssignmentsRepository
}
