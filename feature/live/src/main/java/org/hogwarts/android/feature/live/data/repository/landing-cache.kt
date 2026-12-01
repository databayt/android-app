package org.hogwarts.android.feature.live.data.repository

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.hogwarts.android.core.data.tenant.TenantContext
import org.hogwarts.android.feature.live.data.remote.dto.LiveLandingResponse
import timber.log.Timber
import java.io.File

/**
 * The last good `/live` landing, one file per user and language, so reopening the screen offline
 * shows the last list instead of an error — and a different sign-in never sees someone else's.
 */
class LandingCache(
    private val context: Context,
    private val tenantContext: TenantContext,
    private val json: Json,
) {
    private fun file(lang: String): File? =
        tenantContext.userId?.let { File(context.filesDir, "live-landing-$it-$lang.json") }

    suspend fun write(lang: String, response: LiveLandingResponse) = withContext(Dispatchers.IO) {
        runCatching { file(lang)?.writeText(json.encodeToString(LiveLandingResponse.serializer(), response)) }
            .onFailure { Timber.w(it, "Live landing cache not written") }
        Unit
    }

    suspend fun read(lang: String): LiveLandingResponse? = withContext(Dispatchers.IO) {
        runCatching {
            file(lang)?.takeIf { it.exists() }?.readText()?.let { json.decodeFromString(LiveLandingResponse.serializer(), it) }
        }.onFailure { Timber.w(it, "Live landing cache unreadable") }.getOrNull()
    }
}
