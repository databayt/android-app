package org.hogwarts.android.feature.magazine.data.repository

import org.hogwarts.android.core.data.tenant.TenantContext
import org.hogwarts.android.feature.magazine.data.remote.MagazineApi
import org.hogwarts.android.feature.magazine.data.remote.dto.IssueDetailDto
import org.hogwarts.android.feature.magazine.data.remote.dto.IssuePageDto
import org.hogwarts.android.feature.magazine.data.remote.dto.IssueResponse
import org.hogwarts.android.feature.magazine.data.remote.dto.IssueSummaryDto
import org.hogwarts.android.feature.magazine.data.remote.dto.IssuesResponse
import org.hogwarts.android.feature.magazine.data.remote.dto.OkResponse
import org.hogwarts.android.feature.magazine.data.remote.dto.ReadRequest
import org.hogwarts.android.feature.magazine.domain.model.IssueDetail
import org.hogwarts.android.feature.magazine.domain.model.IssuePage
import org.hogwarts.android.feature.magazine.domain.model.IssueSummary
import org.hogwarts.android.feature.magazine.domain.model.MagazineResult
import org.hogwarts.android.feature.magazine.domain.model.PageKind
import retrofit2.Response
import java.io.IOException
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

interface MagazineRepository {
    /** Published issues, newest first: the first is the latest, the rest is the archive. */
    suspend fun issues(): MagazineResult<List<IssueSummary>>

    /** Also the way to get fresh signed image URLs: call it again when an image answers 403. */
    suspend fun issue(issueId: String): MagazineResult<IssueDetail>

    /** [lastPage] is 0-based; the first call flips `isRead`. */
    suspend fun saveRead(issueId: String, lastPage: Int): MagazineResult<Unit>
}

@Singleton
class MagazineRepositoryImpl @Inject constructor(
    private val api: MagazineApi,
    private val tenantContext: TenantContext,
) : MagazineRepository {

    private suspend fun <D, T> call(
        map: (D) -> T,
        request: suspend (schoolId: String) -> Response<D>,
    ): MagazineResult<T> {
        val schoolId = tenantContext.schoolId ?: return MagazineResult.Failed("no school")
        return try {
            val response = request(schoolId)
            val body = response.body()
            when {
                response.isSuccessful && body != null -> MagazineResult.Ok(map(body))
                response.code() == 404 || response.code() == 403 -> MagazineResult.NotFound
                else -> MagazineResult.Failed("HTTP ${response.code()}")
            }
        } catch (e: IOException) {
            MagazineResult.Failed(e.message)
        }
    }

    override suspend fun issues() = call(IssuesResponse::toDomain) { api.issues(it) }

    override suspend fun issue(issueId: String) = call(IssueResponse::toDomain) { api.issue(issueId, it) }

    override suspend fun saveRead(issueId: String, lastPage: Int) =
        call({ _: OkResponse -> Unit }) { api.saveRead(issueId, it, ReadRequest(lastPage)) }
}

private fun parseInstant(value: String?): Instant? = value?.let { runCatching { Instant.parse(it) }.getOrNull() }

internal fun IssueSummaryDto.toDomain() = IssueSummary(
    id = id,
    number = number,
    title = title,
    coverUrl = coverUrl,
    accentColor = accentColor,
    publishedAt = parseInstant(publishedAt),
    pageCount = pageCount,
    gameCount = gameCount,
    lastPage = lastPage,
    isRead = isRead,
)

internal fun IssuePageDto.toDomain() = IssuePage(
    id = id,
    order = order,
    imageUrl = imageUrl,
    width = width,
    height = height,
    section = section,
    title = title,
    summary = summary,
    kind = if (kind.equals("GAME", ignoreCase = true)) PageKind.GAME else PageKind.PAGE,
)

internal fun IssueDetailDto.toDomain() = IssueDetail(
    issue = IssueSummary(
        id = id, number = number, title = title, coverUrl = coverUrl, accentColor = accentColor,
        publishedAt = parseInstant(publishedAt), pageCount = pageCount, gameCount = gameCount,
        lastPage = lastPage, isRead = isRead,
    ),
    editorLetter = editorLetter,
    pdfUrl = pdfUrl,
    pages = pages.map { it.toDomain() }.sortedBy { it.order },
)

internal fun IssuesResponse.toDomain() = issues.map { it.toDomain() }

internal fun IssueResponse.toDomain() = issue.toDomain()
