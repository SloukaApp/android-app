package com.slouka.app.words

import com.slouka.app.account.session.SessionManager
import com.slouka.app.network.api.WordSearchApi
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class WordSearchRepository @Inject internal constructor(
    private val api: WordSearchApi,
    private val sessionManager: SessionManager
) {
    suspend fun search(mode: WordSearchMode, query: String, page: Int): Result<WordSearchPage> {
        return try {
            val session = checkNotNull(this.sessionManager.getTokens())
            val results = when (mode) {
                WordSearchMode.DICTIONARY -> this.api.search(query, page, session).toPage { it.toResult() }
                WordSearchMode.TRANSLATION -> this.api.translate(query, page, session).toPage { it.toResult() }
                WordSearchMode.SYNONYMS -> this.api.synonyms(query, page, session).toPage { it.toResult() }
            }
            Result.success(results)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Result.failure(failure)
        }
    }
}
