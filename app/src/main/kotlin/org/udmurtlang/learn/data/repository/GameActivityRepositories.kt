package org.udmurtlang.learn.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.udmurtlang.learn.core.common.TimeProvider
import org.udmurtlang.learn.data.local.db.ActivityDao
import org.udmurtlang.learn.data.local.db.DailyActivityEntity
import org.udmurtlang.learn.data.local.db.GameResultDao
import org.udmurtlang.learn.data.local.db.GameResultEntity
import org.udmurtlang.learn.data.local.db.StreakEntity
import org.udmurtlang.learn.data.local.db.ProgressEntity
import org.udmurtlang.learn.data.supabase.SupabaseProvider
import org.udmurtlang.learn.data.supabase.SyncWorker
import org.udmurtlang.learn.data.mapper.toDomain
import org.udmurtlang.learn.domain.model.DailyActivity
import org.udmurtlang.learn.domain.model.GameResult
import org.udmurtlang.learn.domain.model.Streak
import org.udmurtlang.learn.domain.repository.ActivityRepository
import org.udmurtlang.learn.domain.repository.GameRepository
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameRepositoryImpl @Inject constructor(
    private val dao: GameResultDao,
    private val account: LocalAccountRepository,
    provider: SupabaseProvider,
    @ApplicationContext private val context: Context,
) : GameRepository {

    private val gameOwner = if (provider.isReady) {
        account.observeCloudUserId().map { it ?: ProgressEntity.LOCAL_USER }.distinctUntilChanged()
    } else {
        flowOf(ProgressEntity.LOCAL_USER)
    }

    override suspend fun saveResult(result: GameResult) {
        val owner = gameOwner.first()
        dao.insert(
            GameResultEntity(
                id = result.id,
                userId = owner,
                gameType = result.gameType.slug,
                score = result.score,
                correct = result.correct,
                total = result.total,
                durationMs = result.durationMs,
                playedAt = result.playedAt,
                clientUuid = result.id,
            ),
        )
        if (owner != ProgressEntity.LOCAL_USER) SyncWorker.request(context)
    }

    override fun observeResults(): Flow<List<GameResult>> =
        gameOwner.flatMapLatest(dao::observeAll).map { list -> list.map { it.toDomain() } }

    override suspend fun results(): List<GameResult> = dao.all(gameOwner.first()).map { it.toDomain() }

    override suspend fun count(): Int = dao.count(gameOwner.first())
}

@Singleton
class ActivityRepositoryImpl @Inject constructor(
    private val dao: ActivityDao,
    private val time: TimeProvider,
) : ActivityRepository {

    override fun observeDaily(days: Int): Flow<List<DailyActivity>> =
        dao.observeSince(sinceDay(days)).map { stored ->
            fillDays(stored.map { it.toDomain() }, days)
        }

    override fun observeMonth(month: YearMonth): Flow<List<DailyActivity>> =
        dao.observeRange(month.atDay(1).toString(), month.atEndOfMonth().toString())
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun daily(days: Int): List<DailyActivity> =
        fillDays(dao.since(sinceDay(days)).map { it.toDomain() }, days)

    override suspend fun streak(): Streak = activeStreak(dao.streak())

    override fun observeStreak(): Flow<Streak> = dao.observeStreak().map(::activeStreak)

    private fun activeStreak(saved: StreakEntity?): Streak {
        if (saved == null) return Streak()
        val today = time.today()
        val active = saved.lastActiveDay == today.toString() ||
            saved.lastActiveDay == today.minusDays(1).toString()
        return Streak(if (active) saved.current.coerceAtLeast(0) else 0, saved.best, saved.lastActiveDay)
    }

    override suspend fun registerGameplayed(correct: Int, wrong: Int, durationMs: Long) {
        val today = time.today().toString()
        val current = dao.byDay(today) ?: DailyActivityEntity(day = today)
        dao.upsert(
            current.copy(
                gamesPlayed = current.gamesPlayed + 1,
                correct = current.correct + correct,
                wrong = current.wrong + wrong,
            ),
        )
    }

    override suspend fun registerWordsLearned(count: Int) {
        val today = time.today().toString()
        val current = dao.byDay(today) ?: DailyActivityEntity(day = today)
        dao.upsert(current.copy(wordsLearned = current.wordsLearned + count))
    }

    override suspend fun touchToday() {
        val today = time.today()
        val todayKey = today.toString()
        val current = dao.streak() ?: StreakEntity()
        if (current.lastActiveDay == todayKey) return
        val currentStreak = if (current.lastActiveDay == today.minusDays(1).toString()) {
            current.current + 1
        } else {
            1
        }
        dao.upsertStreak(
            current.copy(
                current = currentStreak,
                best = maxOf(current.best, currentStreak),
                lastActiveDay = todayKey,
            ),
        )
    }

    private fun sinceDay(days: Int): String = time.today().minusDays((days - 1).toLong()).toString()

    private fun fillDays(stored: List<DailyActivity>, days: Int): List<DailyActivity> {
        val byDay = stored.associateBy { it.day }
        val today = time.today()
        return (days - 1 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong()).toString()
            byDay[day] ?: DailyActivity(day = day)
        }
    }
}
