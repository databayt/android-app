package org.hogwarts.android.feature.magazine.data.remote

import org.hogwarts.android.feature.magazine.data.remote.dto.IssueResponse
import org.hogwarts.android.feature.magazine.data.remote.dto.IssuesResponse
import org.hogwarts.android.feature.magazine.data.remote.dto.OkResponse
import org.hogwarts.android.feature.magazine.data.remote.dto.ReadRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

/** Every call carries `X-School-Id`; the token's `schoolId` stays authoritative on the server. */
interface MagazineApi {

    @GET("api/mobile/magazine")
    suspend fun issues(@Header("X-School-Id") schoolId: String): Response<IssuesResponse>

    @GET("api/mobile/magazine/issues/{issueId}")
    suspend fun issue(
        @Path("issueId") issueId: String,
        @Header("X-School-Id") schoolId: String,
    ): Response<IssueResponse>

    @POST("api/mobile/magazine/issues/{issueId}/read")
    suspend fun saveRead(
        @Path("issueId") issueId: String,
        @Header("X-School-Id") schoolId: String,
        @Body body: ReadRequest,
    ): Response<OkResponse>
}
