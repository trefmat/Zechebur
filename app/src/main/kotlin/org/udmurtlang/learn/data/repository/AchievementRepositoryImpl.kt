package org.udmurtlang.learn.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.udmurtlang.learn.data.local.db.AchievementDao
import org.udmurtlang.learn.data.local.db.AchievementEntity
import org.udmurtlang.learn.domain.model.Achievement
import org.udmurtlang.learn.domain.repository.AchievementRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AchievementRepositoryImpl @Inject constructor(
    private val dao: AchievementDao,
) : AchievementRepository {

    override fun observeUnlocked(): Flow<List<Achievement>> =
        dao.observeAll().map { list -> list.map { Achievement(it.slug, it.unlockedAt) } }

    override suspend fun unlockedSlugs(): Set<String> = dao.unlockedSlugs().toSet()

    override suspend fun unlock(slug: String, atMillis: Long) {
        dao.insert(AchievementEntity(slug = slug, unlockedAt = atMillis))
    }
}
