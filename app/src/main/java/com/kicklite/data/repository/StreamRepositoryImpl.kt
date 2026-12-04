package com.kicklite.data.repository

import com.kicklite.common.DebugLogger
import com.kicklite.data.remote.KickApi
import com.kicklite.data.remote.KickPublicApi
import com.kicklite.data.remote.OfficialApiParser
import com.kicklite.domain.common.Resource
import com.kicklite.domain.model.StreamsResponse
import com.kicklite.domain.repository.StreamRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import com.kicklite.domain.model.Pagination
import javax.inject.Singleton

@Singleton
class StreamRepositoryImpl @Inject constructor(
    private val officialApi: KickPublicApi,
    private val webApi: KickApi
) : StreamRepository {

    override suspend fun getPopularStreams(
        limit: Int,
        cursor: String?,
        language: String?
    ): Flow<Resource<StreamsResponse>> = flow {
        emit(Resource.Loading())
        var officialFailure: String? = null

        try {
            DebugLogger.logApi("Official KICK API /public/v2/livestreams limit=$limit cursor=$cursor language=$language")
            val response = officialApi.getLivestreams(
                limit = 1000,
                cursor = null,
                language = language
            )
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    val parsed = OfficialApiParser.livestreams(body)
                    // v2 has no sort option and lists oldest first, so rank by viewers here.
                    val streams = parsed.copy(
                        livestreams = parsed.livestreams.sortedByDescending { it.viewerCount }.take(limit.coerceAtLeast(60)),
                        pagination = Pagination(null)
                    )
                    if (streams.livestreams.isNotEmpty() || cursor != null) {
                        emit(Resource.Success(streams))
                        return@flow
                    }
                    officialFailure = "Official KICK API returned no livestreams"
                } else {
                    officialFailure = "Official KICK API returned an empty response"
                }
            } else {
                val details = runCatching { response.errorBody()?.string()?.take(300) }
                    .getOrNull()?.takeIf { it.isNotBlank() }
                officialFailure = "Official KICK API HTTP ${response.code()}: ${response.message()}" +
                    (details?.let { " — $it" } ?: "")
            }
        } catch (error: Exception) {
            officialFailure = error.localizedMessage ?: "Official KICK API request failed"
            DebugLogger.logApi("Official KICK API failed; trying public web fallback: $officialFailure")
        }

        // The public web livestream endpoint does not require the Cloudflare OAuth
        // gateway. Keep Home discovery available if its server-side credentials are
        // missing or the official API temporarily rejects the gateway token.
        try {
            DebugLogger.logApi("Trying KICK public web livestream fallback")
            val fallback = webApi.getPopularStreams(
                limit = limit.coerceIn(1, 100),
                sort = "viewer_count_desc",
                after = cursor,
                language = language
            )
            if (fallback.isSuccessful) {
                val body = fallback.body()
                val streams = body?.data?.toDomainModel()
                if (streams != null) {
                    emit(Resource.Success(streams))
                } else {
                    emit(Resource.Error("KICK returned an empty livestream response. Please try again."))
                }
            } else {
                val fallbackDetails = runCatching { fallback.errorBody()?.string()?.take(300) }
                    .getOrNull()?.takeIf { it.isNotBlank() }
                val message = "Unable to load live channels. Official API: ${officialFailure ?: "unavailable"}. " +
                    "Public feed HTTP ${fallback.code()}: ${fallback.message()}" +
                    (fallbackDetails?.let { " — $it" } ?: "")
                emit(Resource.Error(message))
            }
        } catch (error: Exception) {
            val reason = when (error) {
                is IOException -> "No network connection"
                is HttpException -> "HTTP ${error.code()}"
                else -> error.localizedMessage ?: "Unknown network error"
            }
            emit(Resource.Error("Unable to load live channels. $reason. Please retry."))
        }
    }
}
