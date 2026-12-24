package com.swahilib.core.data.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.swahilib.core.common.helpers.NetworkUtils
import com.swahilib.core.data.repos.content.IdiomRepo
import com.swahilib.core.data.repos.content.LibraryRepo
import com.swahilib.core.data.repos.utils.PrefsRepo
import com.swahilib.core.data.repos.content.ProverbRepo
import com.swahilib.core.data.repos.content.SayingRepo
import com.swahilib.core.data.repos.content.WordRepo
import com.swahilib.core.network.api.KamusiApi
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted workerParams: WorkerParameters,
    private val idiomRepo: IdiomRepo,
    private val proverbRepo: ProverbRepo,
    private val sayingRepo: SayingRepo,
    private val wordRepo: WordRepo,
    private val libraryRepo: LibraryRepo,
    private val prefsRepo: PrefsRepo,
    private val api: KamusiApi,
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        if (!isSyncDue()) return Result.success()
        if (!NetworkUtils.isNetworkAvailable(context)) return retryOrFail()

        return try {
            val manifest = api.fetchManifest() ?: return retryOrFail()
            val results = coroutineScope {
                KamusiApi.Endpoint.entries.map { endpoint ->
                    async { syncEndpoint(endpoint, manifest[endpoint.path]) }
                }.awaitAll()
            }
            if (results.any { !it }) return retryOrFail()

            prefsRepo.isDataLoaded = true
            prefsRepo.lastSyncedAt = System.currentTimeMillis()
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "SyncWorker failed: ${e.message}", e)
            retryOrFail()
        }
    }

    // Limits update checks to once per interval after a complete sync.
    private fun isSyncDue(): Boolean {
        if (!prefsRepo.isDataLoaded) return true
        val elapsedMillis = System.currentTimeMillis() - prefsRepo.lastSyncedAt
        return elapsedMillis !in 0 until SYNC_INTERVAL_MILLIS
    }

    private fun retryOrFail(): Result =
        if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()

    // Downloads a file only when its hash differs from the stored one.
    private suspend fun syncEndpoint(endpoint: KamusiApi.Endpoint, latestHash: String?): Boolean {
        if (latestHash == null) {
            Log.w(TAG, "${endpoint.path} is missing from the manifest")
            return false
        }
        if (latestHash == prefsRepo.getContentHash(endpoint)) return true

        val isDownloaded = when (endpoint) {
            KamusiApi.Endpoint.WORDS -> wordRepo.fetchRemoteData().isSuccess
            KamusiApi.Endpoint.IDIOMS -> idiomRepo.fetchRemoteData().isSuccess
            KamusiApi.Endpoint.PROVERBS -> proverbRepo.fetchRemoteData().isSuccess
            KamusiApi.Endpoint.SAYINGS -> sayingRepo.fetchRemoteData().isSuccess
            else -> libraryRepo.fetchRemoteData(endpoint).isSuccess
        }
        if (isDownloaded) prefsRepo.setContentHash(endpoint, latestHash)
        return isDownloaded
    }

    companion object {
        const val TAG = "SyncWorker"
        const val SYNC_WORK_NAME = "swahilib_sync"
        private const val MAX_RETRIES = 3
        private val SYNC_INTERVAL_MILLIS = TimeUnit.DAYS.toMillis(1)
    }
}
