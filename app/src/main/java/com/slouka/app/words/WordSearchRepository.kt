package com.slouka.app.words

import com.slouka.app.account.session.SessionManager
import com.slouka.app.account.session.SessionTokens
import com.slouka.app.network.api.WordSearchApi
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException

class WordSearchRepository @Inject internal constructor(
    private val api: WordSearchApi,
    private val sessionManager: SessionManager
) {
    suspend fun search(query: String, request: WordSearchRequest): Result<WordSearchPage> = withSession { session ->
        when (request) {
            is WordSearchRequest.Words -> api.words(query, request.limit, request.offset, session).toPage()
            is WordSearchRequest.Translation -> api.translate(query, request.page, session).toPage(request.page)
        }
    }

    suspend fun detail(id: UUID): Result<WordDetail> = withSession { session ->
        api.detail(id, session).toDetail().also { check(it.id == id) }
    }

    private suspend fun <T> withSession(block: suspend (SessionTokens) -> T): Result<T> =
        try {
            Result.success(block(checkNotNull(sessionManager.getTokens())))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Result.failure(failure)
        }
}
