package com.slouka.app.account.session

import com.slouka.app.network.api.AccountApi
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
internal class AccountDataRequests @Inject constructor(
    private val accountApi: AccountApi,
    private val sessionManager: SessionManager
) {
    private val mutex = Mutex()
    val accountId = this.sessionManager.accountId

    @OptIn(ExperimentalCoroutinesApi::class)
    fun <T> observe(empty: T, read: (String) -> Flow<T>): Flow<T> = this.accountId.flatMapLatest { id ->
        if (id == null) flowOf(empty) else read(id)
    }

    fun checkSession(session: SessionTokens) {
        check(this.sessionManager.isCurrentSession(session))
    }

    suspend fun <T> save(session: SessionTokens, action: suspend () -> T): T = withContext(NonCancellable) {
        checkSession(session)
        action()
    }

    // Keep network snapshots and confirmed changes ordered across repositories that share Room.
    suspend fun <T> request(action: suspend (SessionTokens, String) -> T): Result<T> {
        return try {
            this.mutex.withLock {
                val session = withContext(Dispatchers.IO) { checkNotNull(sessionManager.getTokens()) }
                val id = this.accountId.value ?: this.accountApi.accountIdentity(session).id.also { id ->
                    check(id.isNotBlank())
                    withContext(Dispatchers.IO) { check(sessionManager.rememberAccountId(session, id)) }
                }
                this.checkSession(session)
                Result.success(action(session, id))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Result.failure(failure)
        }
    }
}
