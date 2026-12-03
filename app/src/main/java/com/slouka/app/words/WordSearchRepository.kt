package com.slouka.app.words

import com.slouka.app.account.session.SessionManager
import com.slouka.app.network.api.WordSearchApi
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class WordSearchRepository @Inject internal constructor(
    private val api: WordSearchApi,
    private val sessionManager: SessionManager
) {
    suspend fun search(query: String, page: Int): Result<WordSearchPage> {
        return try {
            val session = checkNotNull(this.sessionManager.getTokens())
            val response = this.api.search(query, page, session)
            val results = response.items.map { entry ->
                WordSearchResult(
                    word = entry.word,
                    homonym = entry.homonym?.takeIf { it.isNotBlank() },
                    forms = entry.grammar?.trim()?.trimStart(',')?.trimStart()?.takeIf { it.isNotBlank() },
                    meanings = entry.definitions.filter { it.text.isNotBlank() }.map { definition ->
                        WordMeaning(
                            definition = definition.text,
                            examples = definition.examples.filter { it.text.isNotBlank() }.map { WordExample(it.text) }
                        )
                    },
                    dictionaryId = entry.source.dictionaryId,
                    dictionaryName = entry.source.dictionaryName,
                    articleId = entry.source.articleId
                )
            }
            val totalArticles = response.pagination.total.takeIf { response.pagination.relation == "eq" }
            Result.success(WordSearchPage(results, totalArticles))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Result.failure(failure)
        }
    }
}
