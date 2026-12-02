package org.hogwarts.android.feature.podcast.data.remote

import org.hogwarts.android.feature.podcast.data.remote.dto.EpisodeResponse
import org.hogwarts.android.feature.podcast.data.remote.dto.FollowRequest
import org.hogwarts.android.feature.podcast.data.remote.dto.FollowResponse
import org.hogwarts.android.feature.podcast.data.remote.dto.HomeResponse
import org.hogwarts.android.feature.podcast.data.remote.dto.LibraryResponse
import org.hogwarts.android.feature.podcast.data.remote.dto.OkResponse
import org.hogwarts.android.feature.podcast.data.remote.dto.ProgressRequest
import org.hogwarts.android.feature.podcast.data.remote.dto.ShowResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Every call carries `X-School-Id`; the token's `schoolId` stays authoritative on the server. */
interface PodcastApi {

    @GET("api/mobile/podcast")
    suspend fun home(
        @Header("X-School-Id") schoolId: String,
        @Query("lang") lang: String? = null,
    ): Response<HomeResponse>

    @GET("api/mobile/podcast/shows/{showId}")
    suspend fun show(
        @Path("showId") showId: String,
        @Header("X-School-Id") schoolId: String,
        @Query("lang") lang: String? = null,
    ): Response<ShowResponse>

    @GET("api/mobile/podcast/episodes/{episodeId}")
    suspend fun episode(
        @Path("episodeId") episodeId: String,
        @Header("X-School-Id") schoolId: String,
        @Query("lang") lang: String? = null,
    ): Response<EpisodeResponse>

    @GET("api/mobile/podcast/library")
    suspend fun library(
        @Header("X-School-Id") schoolId: String,
        @Query("lang") lang: String? = null,
    ): Response<LibraryResponse>

    @POST("api/mobile/podcast/shows/{showId}/follow")
    suspend fun follow(
        @Path("showId") showId: String,
        @Header("X-School-Id") schoolId: String,
        @Body body: FollowRequest,
    ): Response<FollowResponse>

    @POST("api/mobile/podcast/episodes/{episodeId}/progress")
    suspend fun saveProgress(
        @Path("episodeId") episodeId: String,
        @Header("X-School-Id") schoolId: String,
        @Body body: ProgressRequest,
    ): Response<OkResponse>
}
