package com.yusufpolat.target.di

import android.content.Context
import androidx.room.Room
import com.yusufpolat.target.data.db.CustomMilestoneDao
import com.yusufpolat.target.data.db.JournalDao
import com.yusufpolat.target.data.db.PomodoroDao
import com.yusufpolat.target.data.db.TargetDatabase
import com.yusufpolat.target.data.db.TaskDao
import com.yusufpolat.target.data.db.UserAchievementDao
import com.yusufpolat.target.data.repository.AchievementRepository
import com.yusufpolat.target.data.repository.AchievementRepositoryImpl
import com.yusufpolat.target.gamification.AchievementAnalystInteractor
import com.yusufpolat.target.gamification.RefreshAchievementsUseCase
import com.yusufpolat.target.gamification.TieredAchievementSpec
import com.yusufpolat.target.gamification.defaultTieredAchievementCatalog
import com.yusufpolat.target.data.repository.JournalRepository
import com.yusufpolat.target.data.repository.JournalRepositoryImpl
import com.yusufpolat.target.data.repository.PomodoroRepository
import com.yusufpolat.target.data.repository.PomodoroRepositoryImpl
import com.yusufpolat.target.data.repository.TaskRepository
import com.yusufpolat.target.data.repository.TaskRepositoryImpl
import com.yusufpolat.target.data.repository.UserProgressRepository
import com.yusufpolat.target.data.repository.UserProgressRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TargetDatabase =
        Room.databaseBuilder(context, TargetDatabase::class.java, TargetDatabase.DATABASE_NAME)
            .addMigrations(
                TargetDatabase.MIGRATION_1_2,
                TargetDatabase.MIGRATION_2_3,
                TargetDatabase.MIGRATION_3_4,
            )
            // Üretim öncesi geliştirme aşamasında şema değişiklikleri için
            // güvenlik ağı. Production'da kaldırılmalı.
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideTaskDao(db: TargetDatabase): TaskDao = db.taskDao()

    @Provides
    fun provideJournalDao(db: TargetDatabase): JournalDao = db.journalDao()

    @Provides
    fun providePomodoroDao(db: TargetDatabase): PomodoroDao = db.pomodoroDao()

    @Provides
    fun provideUserAchievementDao(db: TargetDatabase): UserAchievementDao = db.userAchievementDao()

    @Provides
    fun provideCustomMilestoneDao(db: TargetDatabase): CustomMilestoneDao = db.customMilestoneDao()

    @Provides
    @Singleton
    fun provideUserProgressRepository(@ApplicationContext context: Context): UserProgressRepository =
        UserProgressRepositoryImpl(context)

    @Provides
    @Singleton
    fun provideAchievementCatalog(): List<TieredAchievementSpec> = defaultTieredAchievementCatalog()

    @Provides
    @Singleton
    fun provideAchievementAnalystInteractor(
        catalog: List<TieredAchievementSpec>,
    ): AchievementAnalystInteractor = AchievementAnalystInteractor(catalog)

    @Provides
    @Singleton
    fun provideRefreshAchievementsUseCase(
        repository: AchievementRepository,
        interactor: AchievementAnalystInteractor,
    ): RefreshAchievementsUseCase = RefreshAchievementsUseCase(repository, interactor)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: TaskRepositoryImpl): TaskRepository

    @Binds
    @Singleton
    abstract fun bindJournalRepository(impl: JournalRepositoryImpl): JournalRepository

    @Binds
    @Singleton
    abstract fun bindPomodoroRepository(impl: PomodoroRepositoryImpl): PomodoroRepository

    @Binds
    @Singleton
    abstract fun bindAchievementRepository(impl: AchievementRepositoryImpl): AchievementRepository
}
