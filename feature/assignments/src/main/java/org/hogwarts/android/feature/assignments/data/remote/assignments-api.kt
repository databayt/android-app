package org.hogwarts.android.feature.assignments.data.remote

import org.hogwarts.android.feature.assignments.data.remote.dto.AssignmentDto
import org.hogwarts.android.feature.assignments.data.remote.dto.AssignmentListResponse
import org.hogwarts.android.feature.assignments.data.remote.dto.PresignRequest
import org.hogwarts.android.feature.assignments.data.remote.dto.PresignResponse
import org.hogwarts.android.feature.assignments.data.remote.dto.SubmissionDto
import org.hogwarts.android.feature.assignments.data.remote.dto.SubmitRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * `/api/mobile/assignments`. The school comes from the JWT. A student gets their own
 * assignments with their submission; a teacher the ones they set or teach; an admin all of them.
 * A guardian's list needs `student_id`, which this screen does not ask for yet.
 */
interface AssignmentsApi {

    @GET("api/mobile/assignments")
    suspend fun list(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20,
    ): AssignmentListResponse

    @GET("api/mobile/assignments/{id}")
    suspend fun get(@Path("id") id: String): AssignmentDto

    /** A student hands in (or replaces, until graded). 201 with the saved submission. */
    @POST("api/mobile/assignments/{id}/submissions")
    suspend fun submit(@Path("id") id: String, @Body body: SubmitRequest): SubmissionDto

    /** A direct-to-storage upload URL for one hand-in file. */
    @POST("api/mobile/upload/presign")
    suspend fun presign(@Body body: PresignRequest): PresignResponse
}
