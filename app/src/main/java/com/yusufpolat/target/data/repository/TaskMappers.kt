package com.yusufpolat.target.data.repository

import com.yusufpolat.target.data.Task
import com.yusufpolat.target.data.db.TaskEntity
import com.yusufpolat.target.data.scheduleDayIndexForDateOrNegative
import com.yusufpolat.target.data.scheduleDayToLocalDateLenient

/**
 * Room entity'sini UI'ın bildiği [Task]'a çevirir.
 *
 * UI hâlâ [Task.scheduleDayIndex] (Int, 0..ScheduleDayCount-1) üzerinden
 * günleri eşliyor; bu yüzden dayDate -> scheduleDayIndex çevrimi burada yapılır.
 * Program aralığı dışındaki tarihler için indeks -1 döner ve PlanScreen'de
 * şu an gösterilmez (gelecekte sınırsız takvime geçildiğinde mapper güncellenir).
 *
 * Eski int id'leri korumak için [TaskEntity.id]'nin (Long) kısa kısmı [Task.id]
 * olarak kullanılır; bu Badge / Analiz katmanının kalıcı kimlik beklentisini bozmaz.
 */
fun TaskEntity.toUiTask(): Task = Task(
    id = id.toInt(),
    entityId = id,
    scheduleDayIndex = scheduleDayIndexForDateOrNegative(dayDate),
    dayDate = dayDate,
    category = category,
    text = text,
    time = time,
    completed = completed,
    weight = weight,
)

/**
 * UI tarafındaki bir [Task] taslağını yeni Room entity'ye çevirir.
 * Yeni satır için id = 0L bırakılır; Room autoGenerate ile atar.
 */
fun Task.toEntityForInsert(
    sortOrder: Int = 0,
    sourceTag: String = "manual",
): TaskEntity = TaskEntity(
    id = 0L,
    dayDate = dayDate,
    category = category,
    text = text,
    time = time,
    weight = weight,
    completed = completed,
    sortOrder = sortOrder,
    sourceTag = sourceTag,
)
