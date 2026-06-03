package com.yusufpolat.target.data.repository

import com.yusufpolat.target.data.Task
import com.yusufpolat.target.data.db.TaskDao
import com.yusufpolat.target.data.db.TaskEntity
import com.yusufpolat.target.data.imports.SpreadsheetMatrixParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Görev CRUD ve bulk import için tek giriş noktası.
 *
 * Tasarım notu:
 *  - Tüm yazma işlemleri `Result<T>` döner ve hataları yakalar — UI Snackbar üzerinden
 *    başarılı/başarısız geri bildirimi tutarlı şekilde gösterebilsin (Clean Arch error handling).
 *  - Tüm akışlar `Dispatchers.IO` üzerine `flowOn`/`withContext` ile köprülenir; Room
 *    suspend DAO'ları kendi başına IO'ya geçse de, repository sınırında dispatcher'ı
 *    açıkça belgelemek hata ayıklamayı ve test edilebilirliği iyileştirir.
 */
interface TaskRepository {
    /** Tüm görevler (gün / sıra). Plan, analiz ve badge mantığı için tek akış. */
    val tasks: Flow<List<Task>>

    fun observeByDate(date: LocalDate): Flow<List<Task>>

    suspend fun add(task: Task, sourceTag: String = "manual"): Result<Long>

    suspend fun update(task: Task): Result<Unit>

    suspend fun deleteById(entityId: Long): Result<Unit>

    suspend fun toggleCompleted(entityId: Long, done: Boolean): Result<Unit>

    /** Toplu ekleme; başarılıysa eklenen kayıt sayısı, başarısızsa hata içeren Result. */
    suspend fun bulkInsert(items: List<TaskEntity>): Result<Int>

    /**
     * AI programı gibi büyük listeleri tek Room transaction içinde yazar.
     * [tasks] Flow'u Room invalidation ile otomatik güncellenir.
     */
    suspend fun insertTasks(tasks: List<TaskEntity>): Result<Int>

    suspend fun count(): Int

    /** CSV / Excel içe aktarma ile eklenen görevleri siler (eski pdf etiketli kayıtlar dahil). */
    suspend fun deleteImportedTasks(): Result<Int>
}

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val dao: TaskDao,
) : TaskRepository {

    override val tasks: Flow<List<Task>> =
        dao.observeAll()
            .map { list -> list.map { it.toUiTask() } }
            .flowOn(Dispatchers.IO)

    override fun observeByDate(date: LocalDate): Flow<List<Task>> =
        dao.observeByDate(date)
            .map { list -> list.map { it.toUiTask() } }
            .flowOn(Dispatchers.IO)

    override suspend fun add(task: Task, sourceTag: String): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val entity = task.toEntityForInsert(sortOrder = 0, sourceTag = sourceTag)
                val rowId = dao.insert(entity)
                require(rowId > 0L) { "Room insert 0/-1 döndü — kayıt yazılmadı" }
                rowId
            }
        }

    override suspend fun update(task: Task): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val existing = dao.getById(task.entityId)
                    ?: error("Güncellenecek kayıt bulunamadı (id=${task.entityId})")
                dao.update(
                    existing.copy(
                        category = task.category,
                        text = task.text,
                        time = task.time,
                        weight = task.weight.coerceIn(0.01f, 1f),
                        completed = task.completed,
                        dayDate = task.dayDate,
                    ),
                )
            }
        }

    override suspend fun deleteById(entityId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching { dao.deleteById(entityId) }
        }

    override suspend fun toggleCompleted(entityId: Long, done: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching { dao.setCompleted(entityId, done) }
        }

    override suspend fun bulkInsert(items: List<TaskEntity>): Result<Int> = insertTasks(items)

    override suspend fun insertTasks(tasks: List<TaskEntity>): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (tasks.isEmpty()) {
                    0
                } else {
                    val inserted = dao.bulkInsert(tasks)
                    require(inserted > 0) { "Room bulkInsert 0 satır döndü" }
                    inserted
                }
            }
        }

    override suspend fun count(): Int =
        withContext(Dispatchers.IO) { dao.count() }

    override suspend fun deleteImportedTasks(): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val tags = listOf(SpreadsheetMatrixParser.SOURCE, "pdf")
                dao.deleteBySourceTags(tags)
            }
        }
}
