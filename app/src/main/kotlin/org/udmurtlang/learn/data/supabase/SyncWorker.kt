package org.udmurtlang.learn.data.supabase

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.udmurtlang.learn.data.local.db.GameResultDao
import org.udmurtlang.learn.data.repository.LocalAccountRepository
import java.time.Instant
import java.util.concurrent.TimeUnit

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SyncWorkerEntryPoint {
    fun gameResultDao(): GameResultDao
    fun localAccountRepository(): LocalAccountRepository
    fun supabaseProvider(): SupabaseProvider
    fun syncJson(): Json
}

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val entryPoint = EntryPointAccessors.fromApplication(context, SyncWorkerEntryPoint::class.java)

    override suspend fun doWork(): Result {
        val provider = entryPoint.supabaseProvider()
        if (!provider.isReady) return Result.success()
        val account = entryPoint.localAccountRepository()
        val owner = account.observeCloudUserId().first() ?: return Result.success()
        val dao = entryPoint.gameResultDao()
        val json = entryPoint.syncJson()
        return try {
            val client = provider.client
            client.auth.awaitInitialization()
            repeat(MAX_BATCHES) {
                if (client.auth.currentUserOrNull()?.id != owner ||
                    account.observeCloudUserId().first() != owner
                ) return Result.success()

                val pending = dao.pendingCloudResults(owner, BATCH)
                if (pending.isEmpty()) return Result.success()
                val batch = GameResultBatch(owner, pending.map { row ->
                    RemoteGameResult(
                        id = row.id,
                        game_type = row.gameType,
                        score = row.score,
                        correct = row.correct,
                        total = row.total,
                        duration_sec = (row.durationMs / 1000).coerceIn(0, Int.MAX_VALUE.toLong()).toInt(),
                        played_at = Instant.ofEpochMilli(row.playedAt).toString(),
                    )
                })
                val accepted = client.postgrest.rpc(
                    "sync_game_results",
                    json.encodeToJsonElement(GameResultBatch.serializer(), batch).jsonObject,
                ).decodeAs<List<String>>().toSet()
                val confirmed = pending.map { it.id }.filter { it in accepted }
                if (confirmed.isNotEmpty()) dao.markCloudSynced(owner, confirmed)
                if (confirmed.size != pending.size) return Result.retry()
            }
            Result.retry()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "supabase_sync"
        private const val IMMEDIATE_WORK_NAME = "supabase_game_results"
        private const val BATCH = 100
        private const val MAX_BATCHES = 5

        private val connected = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(connected)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun request(context: Context) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(connected).build()
            WorkManager.getInstance(context).enqueueUniqueWork(IMMEDIATE_WORK_NAME, ExistingWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context) {
            val work = WorkManager.getInstance(context)
            work.cancelUniqueWork(WORK_NAME)
            work.cancelUniqueWork(IMMEDIATE_WORK_NAME)
        }
    }
}
