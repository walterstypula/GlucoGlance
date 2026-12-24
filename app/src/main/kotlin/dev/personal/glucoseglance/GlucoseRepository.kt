package dev.personal.glucoseglance

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

object GlucoseRepository {
    private const val MIN_GAP_MS = 30_000L
    private const val NO_READINGS_MS = 30 * 60_000L
    private val lock = Mutex()
    private var lastAttemptMs = 0L

    /** Checks new sign-in details with Dexcom and saves them only if they work. */
    suspend fun signIn(context: Context, username: String, password: String): String? =
        withContext(Dispatchers.IO) {
            lock.withLock {
                val client = ShareClient()
                try {
                    val account = client.accountId(username, password)
                    val session = client.sessionId(account, password)
                    val store = Store(context)
                    store.clear()
                    store.username = username
                    store.password = password
                    store.accountId = account
                    store.sessionId = session
                    lastAttemptMs = 0L
                    null
                } catch (e: SignInException) {
                    e.message
                } catch (e: SessionException) {
                    "Dexcom didn't start a session. Try again."
                } catch (e: IOException) {
                    "Couldn't reach Dexcom. Check the watch's connection."
                }
            }
        }

    suspend fun signOut(context: Context) = lock.withLock { Store(context).clear() }

    /** Fetches a reading if a new one is due. Failures keep the last reading, which then expires. */
    suspend fun refresh(context: Context) = withContext(Dispatchers.IO) {
        lock.withLock {
            val store = Store(context)
            val now = System.currentTimeMillis()
            val current = store.reading
            val notDue = current != null && now - current.timeMs in 0 until Reading.INTERVAL_MS
            val tooSoon = now - lastAttemptMs in 0 until MIN_GAP_MS
            // Without a saved history (just updated the app), fetch now to fill the graph.
            val haveLatest = notDue && store.history.isNotEmpty()
            if (!store.signedIn || haveLatest || tooSoon) return@withLock
            lastAttemptMs = now

            try {
                val recent = fetch(store)
                store.history = recent.map { GraphPoint(it.timeMs, it.mgDl) }
                val latest = recent.lastOrNull()
                if (latest == null || now - latest.timeMs > NO_READINGS_MS) {
                    store.status = "No recent readings. Check that Share is on in the Dexcom app."
                } else {
                    store.reading = latest
                    store.status = null
                }
            } catch (e: SignInException) {
                // Forget the password so background updates can't lock the account.
                store.clear()
                store.status = "${e.message} Sign in again."
            } catch (e: SessionException) {
                store.sessionId = null
                store.status = "Dexcom session ended. Retrying soon."
            } catch (e: IOException) {
                store.status = "Couldn't reach Dexcom. Retrying soon."
            }
        }
    }

    private fun fetch(store: Store): List<Reading> {
        val client = ShareClient()
        store.sessionId?.let { session ->
            try {
                return client.recent(session)
            } catch (e: SessionException) {
                // Expired: start a new session below.
            }
        }
        val password = store.password ?: throw SignInException("Not signed in.")
        val username = store.username ?: throw SignInException("Not signed in.")
        val account = store.accountId
            ?: client.accountId(username, password).also { store.accountId = it }
        val session = client.sessionId(account, password)
        store.sessionId = session
        return client.recent(session)
    }
}
