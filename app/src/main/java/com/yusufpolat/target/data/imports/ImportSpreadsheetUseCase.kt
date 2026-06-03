package com.yusufpolat.target.data.imports

import com.yusufpolat.target.data.repository.TaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class ImportSummary(
  val insertedCount: Int,
  val skippedRowCount: Int,
  val earliestTaskDate: LocalDate? = null,
)

/**
 * E-tablo dosyasını ayrıştırır ve görevleri tek Room transaction ile yazar.
 */
@Singleton
class ImportSpreadsheetUseCase @Inject constructor(
  private val matrixParser: SpreadsheetMatrixParser,
  private val repository: TaskRepository,
) {
  suspend operator fun invoke(fileBytes: ByteArray): Result<ImportSummary> = withContext(Dispatchers.IO) {
    runCatching {
      require(fileBytes.isNotEmpty()) { "Dosya boş" }
      val parsed = matrixParser.parseBytes(fileBytes).getOrThrow()
      val inserted = repository.insertTasks(parsed.tasks).getOrThrow()
      require(inserted > 0) { "Veritabanına hiç görev yazılamadı" }
      ImportSummary(
        insertedCount = inserted,
        skippedRowCount = parsed.skippedRowCount,
        earliestTaskDate = parsed.tasks.minOfOrNull { it.dayDate },
      )
    }
  }
}
