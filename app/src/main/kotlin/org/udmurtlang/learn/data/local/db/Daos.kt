package org.udmurtlang.learn.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ContentDao {
    @Query("SELECT * FROM topics ORDER BY sortOrder")
    suspend fun topics(): List<TopicEntity>

    @Query("SELECT * FROM words WHERE topicId = :topicId ORDER BY sortOrder")
    suspend fun words(topicId: String): List<WordEntity>

    @Query("SELECT * FROM words")
    suspend fun allWords(): List<WordEntity>

    @Query("SELECT * FROM words WHERE id = :id")
    suspend fun word(id: String): WordEntity?

    @Query("SELECT COUNT(*) FROM words WHERE topicId = :topicId")
    suspend fun wordCount(topicId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopics(topics: List<TopicEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWords(words: List<WordEntity>)

    @Query("SELECT EXISTS(SELECT 1 FROM words)")
    suspend fun hasWords(): Boolean

    @Transaction
    suspend fun seedContent(topics: List<TopicEntity>, words: List<WordEntity>) {
        insertTopics(topics)
        insertWords(words)
    }
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM user_progress")
    fun observeAll(): Flow<List<ProgressEntity>>

    @Query("SELECT * FROM user_progress WHERE wordId = :wordId")
    suspend fun get(wordId: String): ProgressEntity?

    @Query("SELECT wordId FROM user_progress WHERE status COLLATE NOCASE = 'known'")
    suspend fun knownWordIds(): List<String>

    @Query("SELECT * FROM user_progress")
    suspend fun all(): List<ProgressEntity>

    @Query("SELECT * FROM user_progress WHERE wordId IN (:wordIds)")
    suspend fun byWords(wordIds: List<String>): List<ProgressEntity>

    @Upsert
    suspend fun upsert(entity: ProgressEntity)
}

@Dao
interface GameResultDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: GameResultEntity)

    @Query("SELECT * FROM game_results WHERE userId = :owner ORDER BY playedAt DESC")
    fun observeAll(owner: String): Flow<List<GameResultEntity>>

    @Query("SELECT * FROM game_results WHERE userId = :owner ORDER BY playedAt DESC")
    suspend fun all(owner: String): List<GameResultEntity>

    @Query("SELECT COUNT(*) FROM game_results WHERE userId = :owner")
    suspend fun count(owner: String): Int

    @Query("SELECT * FROM game_results WHERE userId = :owner AND cloudSynced = 0 ORDER BY playedAt, id LIMIT :limit")
    suspend fun pendingCloudResults(owner: String, limit: Int): List<GameResultEntity>

    @Query("UPDATE game_results SET cloudSynced = 1 WHERE userId = :owner AND id IN (:ids)")
    suspend fun markCloudSynced(owner: String, ids: List<String>)

}

@Dao
interface ActivityDao {
    @Query("SELECT * FROM daily_activity WHERE day >= :sinceDay ORDER BY day")
    fun observeSince(sinceDay: String): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity WHERE day >= :sinceDay ORDER BY day")
    suspend fun since(sinceDay: String): List<DailyActivityEntity>

    @Query("SELECT * FROM daily_activity WHERE day BETWEEN :firstDay AND :lastDay ORDER BY day")
    fun observeRange(firstDay: String, lastDay: String): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity WHERE day = :day")
    suspend fun byDay(day: String): DailyActivityEntity?

    @Upsert
    suspend fun upsert(entity: DailyActivityEntity)

    @Query("SELECT * FROM streaks WHERE id = 1")
    suspend fun streak(): StreakEntity?

    @Query("SELECT * FROM streaks WHERE id = 1")
    fun observeStreak(): Flow<StreakEntity?>

    @Upsert
    suspend fun upsertStreak(entity: StreakEntity)
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts WHERE isGuest = 0 ORDER BY createdAt LIMIT 1")
    fun observeActive(): Flow<AccountEntity?>

    @Query("SELECT * FROM accounts WHERE id = :id")
    fun observeById(id: String): Flow<AccountEntity?>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun byId(id: String): AccountEntity?

    @Query("SELECT * FROM accounts WHERE isGuest = 0 ORDER BY createdAt LIMIT 1")
    suspend fun active(): AccountEntity?

    @Query("SELECT * FROM accounts WHERE email = :email LIMIT 1")
    suspend fun byEmail(email: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AccountEntity)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements")
    fun observeAll(): Flow<List<AchievementEntity>>

    @Query("SELECT slug FROM achievements")
    suspend fun unlockedSlugs(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: AchievementEntity)
}
