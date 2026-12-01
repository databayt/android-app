package org.hogwarts.android.feature.assignments.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import kotlinx.coroutines.CancellationException
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.hogwarts.android.feature.assignments.data.remote.dto.ErrorBody
import org.hogwarts.android.feature.assignments.data.remote.dto.PresignRequest
import org.hogwarts.android.feature.assignments.data.remote.dto.SubmitRequest
import retrofit2.HttpException
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.hogwarts.android.core.data.tenant.TenantContext
import org.hogwarts.android.feature.assignments.data.remote.AssignmentsApi
import org.hogwarts.android.feature.assignments.data.remote.dto.AssignmentDto
import org.hogwarts.android.feature.assignments.data.remote.dto.AssignmentListResponse
import org.hogwarts.android.feature.assignments.data.remote.dto.SubmissionDto
import org.hogwarts.android.feature.assignments.domain.model.Assignment
import org.hogwarts.android.feature.assignments.domain.model.AssignmentsPage
import org.hogwarts.android.feature.assignments.domain.model.Attachment
import org.hogwarts.android.feature.assignments.domain.model.Submission
import timber.log.Timber
import java.io.File
import java.net.URLDecoder
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

interface AssignmentsRepository {
    /** One page from the server (page 1 is also saved for offline). Throws on failure. */
    suspend fun list(page: Int): AssignmentsPage

    /** The last first page this reader loaded, or null. */
    suspend fun cachedFirstPage(): AssignmentsPage?

    suspend fun get(id: String): Assignment

    /** Name, type and size of a picked file; null when it cannot be read. */
    suspend fun describe(uri: String): PickedFile?

    /** Uploads one picked file to the school's storage and returns its URL. Throws [SubmitException]. */
    suspend fun upload(file: PickedFile): String

    /** Hands in (or replaces, until graded). Throws [SubmitException]. */
    suspend fun submit(id: String, content: String?, attachmentUrls: List<String>): Submission
}

/** A file the student picked; [uploadedUrl] is set once it is in storage, so a retry never re-uploads it. */
data class PickedFile(
    val uri: String,
    val name: String,
    val mimeType: String,
    val size: Long,
    val uploadedUrl: String? = null,
)

const val MAX_ATTACHMENTS = 10
const val MAX_ATTACHMENT_BYTES = 25L * 1024 * 1024
const val MAX_CONTENT_CHARS = 20_000

@Singleton
class AssignmentsRepositoryImpl @Inject constructor(
    private val api: AssignmentsApi,
    private val json: Json,
    private val tenantContext: TenantContext,
    @ApplicationContext private val context: Context,
) : AssignmentsRepository {

    // One file per user, so another sign-in never sees someone else's homework.
    private fun cacheFile(): File? = tenantContext.userId?.let { File(context.filesDir, "assignments-$it.json") }

    override suspend fun list(page: Int): AssignmentsPage {
        val response = api.list(page = page, perPage = PER_PAGE)
        if (page == 1) {
            withContext(Dispatchers.IO) {
                runCatching { cacheFile()?.writeText(json.encodeToString(AssignmentListResponse.serializer(), response)) }
                    .onFailure { Timber.w(it, "Assignments cache not written") }
            }
        }
        return response.toDomain()
    }

    override suspend fun cachedFirstPage(): AssignmentsPage? = withContext(Dispatchers.IO) {
        runCatching {
            cacheFile()?.takeIf { it.exists() }?.readText()
                ?.let { json.decodeFromString(AssignmentListResponse.serializer(), it) }?.toDomain()
        }.onFailure { Timber.w(it, "Assignments cache unreadable") }.getOrNull()
    }

    override suspend fun get(id: String): Assignment = api.get(id).toDomain()

    override suspend fun describe(uri: String): PickedFile? = withContext(Dispatchers.IO) {
        runCatching {
            val u = Uri.parse(uri)
            var name: String? = null
            var size = -1L
            context.contentResolver.query(u, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    c.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { name = c.getString(it) }
                    c.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 && !c.isNull(it) }?.let { size = c.getLong(it) }
                }
            }
            val fileName = name ?: u.lastPathSegment ?: "file"
            val mime = context.contentResolver.getType(u)
                ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(fileName.substringAfterLast('.', "").lowercase())
                ?: "application/octet-stream"
            PickedFile(uri = uri, name = fileName, mimeType = mime, size = size)
        }.onFailure { Timber.w(it, "Picked file unreadable") }.getOrNull()
    }

    override suspend fun upload(file: PickedFile): String = withContext(Dispatchers.IO) {
        file.uploadedUrl?.let { return@withContext it }
        try {
            val bytes = context.contentResolver.openInputStream(Uri.parse(file.uri))?.use { readLimited(it) }
                ?: throw SubmitException(SubmitError.Invalid)
            val presigned = try {
                api.presign(PresignRequest(filename = file.name, contentType = file.mimeType, size = bytes.size.toLong()))
            } catch (e: HttpException) {
                // The presign route refuses a type or size it does not allow with a 400.
                throw SubmitException(if (e.code() == 400) SubmitError.Unsupported else submitErrorFor(e.code(), null), e)
            }
            // A presigned URL is signed for its exact headers and carries its own auth: a plain
            // client, with none of the app's Authorization interceptor, must make this call.
            val request = Request.Builder().url(presigned.uploadUrl)
                .put(bytes.toRequestBody(file.mimeType.toMediaTypeOrNull()))
                .apply { presigned.headers.forEach { (k, v) -> header(k, v) } }
                .build()
            storageClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw SubmitException(SubmitError.Server)
            }
            presigned.fileUrl
        } catch (e: SubmitException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Attachment upload failed")
            throw SubmitException(submitErrorFor(e), e)
        }
    }

    override suspend fun submit(id: String, content: String?, attachmentUrls: List<String>): Submission = try {
        api.submit(id, SubmitRequest(content = content?.trim()?.ifEmpty { null }, attachments = attachmentUrls)).toDomain()
    } catch (e: HttpException) {
        val code = runCatching { json.decodeFromString(ErrorBody.serializer(), e.response()?.errorBody()?.string().orEmpty()).error }.getOrNull()
        throw SubmitException(submitErrorFor(e.code(), code), e)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw SubmitException(submitErrorFor(e), e)
    }

    private val storageClient by lazy { OkHttpClient.Builder().callTimeout(120, TimeUnit.SECONDS).build() }

    /** Reads at most the cap plus one byte, so an oversized file is caught without loading all of it. */
    private fun readLimited(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            if (out.size() > MAX_ATTACHMENT_BYTES) throw SubmitException(SubmitError.TooLarge)
        }
        return out.toByteArray()
    }

    private companion object {
        const val PER_PAGE = 20
    }
}

internal fun AssignmentListResponse.toDomain() =
    AssignmentsPage(items = data.map { it.toDomain() }, total = total, page = page, perPage = perPage)

internal fun AssignmentDto.toDomain() = Assignment(
    id = id,
    title = title,
    description = description?.takeIf { it.isNotBlank() },
    instructions = instructions?.takeIf { it.isNotBlank() },
    type = type,
    status = status,
    totalPoints = totalPoints,
    dueDate = parseInstant(dueDate),
    isOverdue = isOverdue,
    className = className?.takeIf { it.isNotBlank() },
    subjectName = subjectName?.takeIf { it.isNotBlank() },
    submissionsCount = submissionsCount,
    attachments = attachmentsOf(attachments, attachmentUrls),
    submission = submission?.toDomain(),
)

internal fun SubmissionDto.toDomain() = Submission(
    status = status,
    submittedAt = parseInstant(submittedAt),
    content = content?.takeIf { it.isNotBlank() },
    attachments = attachmentsOf(attachments, attachmentUrls),
    score = score,
    feedback = feedback?.takeIf { it.isNotBlank() },
    gradedAt = parseInstant(gradedAt),
)

internal fun parseInstant(iso: String?): Instant? = iso?.let { runCatching { Instant.parse(it) }.getOrNull() }

/** Stored URLs name the file; the index-aligned signed URL opens it. */
internal fun attachmentsOf(stored: List<String>, signed: List<String>): List<Attachment> =
    stored.mapIndexed { i, url ->
        val name = url.substringBefore('?').substringAfterLast('/')
            .let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
            .ifBlank { url }
        Attachment(name = name, url = signed.getOrNull(i)?.takeIf { it.isNotBlank() })
    }
