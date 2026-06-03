package com.yusufpolat.target.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserAchievementDao {

    @Query("SELECT * FROM user_achievements ORDER BY currentTier DESC, lastUpdatedTimestamp DESC")
    fun observeAll(): Flow<List<UserAchievementEntity>>

    @Query("SELECT * FROM user_achievements WHERE achievementKey = :key LIMIT 1")
    suspend fun getByKey(key: String): UserAchievementEntity?

    @Query("SELECT * FROM user_achievements WHERE achievementKey IN (:keys)")
    suspend fun getByKeys(keys: List<String>): List<UserAchievementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UserAchievementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<UserAchievementEntity>)

    @Update
    suspend fun update(entity: UserAchievementEntity)

    @Query("UPDATE user_achievements SET pendingCelebration = 0 WHERE achievementKey = :key")
    suspend fun consumeCelebration(key: String)

    @Query("UPDATE user_achievements SET pendingCelebration = 0")
    suspend fun consumeAllCelebrations()

    @Query("SELECT COUNT(*) FROM user_achievements WHERE currentTier != 'NONE'")
    suspend fun unlockedCount(): Int

    @Transaction
    suspend fun applyBatch(updates: List<UserAchievementEntity>) {
        if (updates.isEmpty()) return
        upsertAll(updates)
    }
}

@Dao
interface CustomMilestoneDao {

    @Query("SELECT * FROM custom_milestones ORDER BY currentStreak DESC, lastSeenAt DESC")
    fun observeAll(): Flow<List<CustomMilestoneEntity>>

    @Query("SELECT * FROM custom_milestones WHERE taskSignature = :signature LIMIT 1")
    suspend fun getBySignature(signature: String): CustomMilestoneEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomMilestoneEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CustomMilestoneEntity>)

    @Query("DELETE FROM custom_milestones WHERE taskSignature = :signature")
    suspend fun deleteBySignature(signature: String)
}
