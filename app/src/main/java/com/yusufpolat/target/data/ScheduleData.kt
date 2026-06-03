package com.yusufpolat.target.data

import android.util.Log
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

const val ScheduleDayCount: Int = 45

/** Rozet ilerlemesi ve analitik eşlemesi için [buildTasksForDay] ile aynı görev metinleri. */
object ScheduleTaskAnchors {
    const val EARLY_WAKE = "05:30 Kalkış & Oda Havalandırma"
    const val SUGAR_FREE_BREAKFAST = "Şekersiz Kahvaltı & Takviyeler"
    const val SLEEP_CUT_OFF = "23:00 Kesin Uyku"
    const val WATER_GOAL = "Bol Su Tüketimi"
    const val WALK_10MIN = "10 Dk Yürüyüş"
}

/** Program başlangıç tarihi — diğer modüllerden okunabilir (mapper, seed migration). */
val scheduleStart: LocalDate = LocalDate.of(2026, 4, 12)

private val staticSabahRutini = listOf(
    "05:30 Kalkış & Oda Havalandırma",
    "Yüz Yıkama & Yatak Toplama",
    "25 Şınav + 5 Barfiks",
    "Motivasyon Cümlesi Yazımı",
    "Şekersiz Kahvaltı & Takviyeler",
    "Diş Fırçalama & Masa Temizliği",
)

private val staticFizikselDisiplin = listOf(
    "Kalan 75 Şınav + 25 Barfiks",
    "10 Dk Yürüyüş",
    "Gün Boyu Şekersiz Beslenme",
    "Bol Su Tüketimi",
)

private val staticMentalTemizlik = listOf(
    "15 Dk Dopamin Detoksu",
    "En Az 1 Vakit İbadet",
    "Finansal Haber Takibi",
    "5 Duolingo Dersi",
)

private val staticKulturelKapanis = listOf(
    "15 Sayfa Kitap",
    "1 Kısa Belgesel",
    "1 Sudoku + 3 Kelime Bulmaca",
    "Gece Diş Fırçalama",
    "23:00 Kesin Uyku",
)

/**
 * 12.04.2026 – 26.05.2026 arası 45 gün: Sabah Odak | Öğle Uygulama | Akşam Üstü başlıkları.
 */
private val focusRows: List<Triple<String, String, String>> = listOf(
    Triple("Lin. Regresyon Ödevi", "Sınıflandırmaya Giriş", "Basit Python Projesi"),
    Triple("Lojistik Regresyon", "Support Vector Machine", "Basit Python Projesi"),
    Triple("SVM Regressor & Pırlanta", "Naive Bayes", "Mobil Uygulama"),
    Triple("Iris Ödevi", "KNN Algoritması", "Basit Python Projesi"),
    Triple("Karar Ağaçlarına Giriş", "Araba Sınıflandırma", "Mobil Uygulama"),
    Triple("Karar Ağaçları Ödev", "Ensemble & Random Forest", "Basit Python Projesi"),
    Triple("Spor Salonu & Random Forest", "Boosting & AdaBoost", "Prompt Mühendisliği"),
    Triple("Diabet Ödevi", "AdaBoost Regressor", "Basit Python Projesi"),
    Triple("Gradient Boosting", "XGBoost & Astronomi", "Basit Python Projesi"),
    Triple("XGBoost & Ev Fiyatları", "LightGBM & Titanic", "Mobil Uygulama"),
    Triple("BoxCox & Yeo Jhonson", "Transformation Ödev", "Basit Python Projesi"),
    Triple("PCA (Principal Component)", "KMeans", "Mobil Uygulama"),
    Triple("Hiyerarşik Kümeleme", "DBScan & HDBScan", "Basit Python Projesi"),
    Triple("Ülkeler Projesi", "Anomali Tespiti", "Prompt Mühendisliği"),
    Triple("Gözetimsiz Öğrenme Ödev", "Modeli Dışarı Çıkartmak", "Basit Python Projesi"),
    Triple("Modeli Ürüne Dönüştürmek", "Veri Bilimi Kapanış Projesi", "Basit Python Projesi"),
    Triple("PyTorch Temelleri", "PyTorch Operasyonlar", "Mobil Uygulama"),
    Triple("ML Hızlandırılmış", "ML Matematik Detaylar", "Basit Python Projesi"),
    Triple("Derin Öğrenmeye Giriş", "Aktivasyon Fonksiyonları", "Mobil Uygulama"),
    Triple("Loss & Cost Fonksiyonları", "Optimizer'lar", "Basit Python Projesi"),
    Triple("Derin Öğrenme Regilizasyon", "Derin Öğrenme Tahminleme", "Prompt Mühendisliği"),
    Triple("Non-Linearity", "Non-Lineer Ödev", "Basit Python Projesi"),
    Triple("Multi Class Classification", "Model Kaydetme & Hazır Model", "Basit Python Projesi"),
    Triple("Görüntü İşlemeye Giriş", "CIFAR 10", "Mobil Uygulama"),
    Triple("CNN Detayları", "VGG ve CNN", "Basit Python Projesi"),
    Triple("Desert 101", "Transformasyon Ödevi", "Mobil Uygulama"),
    Triple("PyCharm & Overfitting", "Tensorboard ve Deneyler", "Basit Python Projesi"),
    Triple("Hazır Modellerle Çalışmak", "Transfer Learning (Köpek)", "Prompt Mühendisliği"),
    Triple("Transfer Learning Ödevi", "NLP Teori", "Basit Python Projesi"),
    Triple("Transformer Teori", "Vision Transformer Giriş", "Basit Python Projesi"),
    Triple("Patching'e Hazırlanma", "Patching Uygulama", "Mobil Uygulama"),
    Triple("Learnable Class & Position", "Transform MLP Block", "Basit Python Projesi"),
    Triple("Vision Transform Final", "En Önemli Ödev", "Mobil Uygulama"),
    Triple("GPT (Generative Pre-train)", "CPT Data Hazırlığı", "Basit Python Projesi"),
    Triple("LLM Eğitim Mantığı", "LM Embedding & Attention", "Prompt Mühendisliği"),
    Triple("LLM Logit & Multinomial", "GPT Eğitimi", "Basit Python Projesi"),
    Triple("Kapanış Projesi (Derin Öğr)", "Ağaç Uygulamaları", "Basit Python Projesi"),
    Triple("Graph Teorisi", "Arama Algo. & HashTable", "Mobil Uygulama"),
    Triple("Sıralama Algoritmaları", "Heap & Zor Alıştırma", "Basit Python Projesi"),
    Triple("Langchain Giriş", "Langchain Core Bileşenleri", "Mobil Uygulama"),
    Triple("RAG Mimarisine Giriş", "Vector Database Kurulumu", "Basit Python Projesi"),
    Triple("LLM Orkestrasyonu 1", "LLM Orkestrasyonu 2", "Prompt Mühendisliği"),
    Triple("RAG Proje Geliştirme", "RAG Optimizasyonu", "Basit Python Projesi"),
    Triple("Langchain Final Proje 1", "Langchain Final Proje 2", "Basit Python Projesi"),
    Triple("Genel Tekrar & Eksikler", "Genel Tekrar & Portfolyo", "Mobil Uygulama"),
)

fun buildTimelineDays(today: LocalDate = LocalDate.now()): List<TimelineDay> {
    val tr = Locale.forLanguageTag("tr-TR")
    return (0 until ScheduleDayCount).map { idx ->
        val d = scheduleStart.plusDays(idx.toLong())
        val short = d.dayOfWeek.getDisplayName(TextStyle.SHORT, tr).replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(tr) else ch.toString()
        }
        TimelineDay(
            date = d,
            scheduleDayIndex = idx,
            dateLabel = "${d.dayOfMonth} ${trMonthShort(d.monthValue)}",
            shortLabel = short,
            isToday = d == today,
        )
    }
}

/**
 * Plan ekranı takvim şeridi: [anchorMonth] etrafında tam takvim ayları.
 *
 * Sabit tarih aralığı yok — her çağrıda `YearMonth.from(LocalDate.now())` kullanılır.
 * Eski `buildTimelineDays()` (12 Nis – 26 May) yalnızca rozet/analitik seed için kalır.
 */
fun buildMonthTimelineDays(
    anchorMonth: YearMonth = YearMonth.from(LocalDate.now()),
    monthsBefore: Int = 12,
    monthsAfter: Int = 12,
    today: LocalDate = LocalDate.now(),
): List<TimelineDay> {
    val tr = Locale.forLanguageTag("tr-TR")
    val startDate = anchorMonth.minusMonths(monthsBefore.toLong()).atDay(1)
    val endDate = anchorMonth.plusMonths(monthsAfter.toLong()).atEndOfMonth()
    val dayCount = ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1
    return (0 until dayCount).map { offset ->
        val d = startDate.plusDays(offset.toLong())
        val short = d.dayOfWeek.getDisplayName(TextStyle.SHORT, tr).replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(tr) else ch.toString()
        }
        TimelineDay(
            date = d,
            scheduleDayIndex = scheduleDayIndexForDateOrNegative(d),
            dateLabel = "${d.dayOfMonth} ${trMonthShort(d.monthValue)}",
            shortLabel = short,
            isToday = d == today,
        )
    }
}

/** Geriye uyumluluk: ay tabanlı takvime delegasyon. */
fun buildDynamicTimelineDays(
    today: LocalDate = LocalDate.now(),
    @Suppress("UNUSED_PARAMETER") daysBack: Int = 30,
    @Suppress("UNUSED_PARAMETER") daysForward: Int = 30,
): List<TimelineDay> = buildMonthTimelineDays(
    anchorMonth = YearMonth.from(today),
    today = today,
)

private fun trMonthShort(month: Int): String = when (month) {
    1 -> "Oca"; 2 -> "Şub"; 3 -> "Mar"; 4 -> "Nis"; 5 -> "May"; 6 -> "Haz"
    7 -> "Tem"; 8 -> "Ağu"; 9 -> "Eyl"; 10 -> "Eki"; 11 -> "Kas"; 12 -> "Ara"
    else -> ""
}

fun defaultSelectedDayIndex(timeline: List<TimelineDay>): Int {
    val idx = timeline.indexOfFirst { it.isToday }
    return if (idx >= 0) idx else 0
}

/** Haftalık bar grafiğindeki kısa gün etiketi (Pzt, Sal, …). */
fun weeklyColumnLabel(scheduleDayIndex: Int): String {
    val dow = scheduleStart.plusDays(scheduleDayIndex.toLong()).dayOfWeek
    return when (dow) {
        DayOfWeek.MONDAY -> "Pzt"
        DayOfWeek.TUESDAY -> "Sal"
        DayOfWeek.WEDNESDAY -> "Çar"
        DayOfWeek.THURSDAY -> "Per"
        DayOfWeek.FRIDAY -> "Cum"
        DayOfWeek.SATURDAY -> "Cmt"
        DayOfWeek.SUNDAY -> "Paz"
    }
}

fun buildTasksForDay(dayIndex: Int, nextId: () -> Int): List<Task> {
    require(dayIndex in 0 until ScheduleDayCount)
    val focus = focusRows[dayIndex]
    val tasks = mutableListOf<Task>()

    staticSabahRutini.forEach { text ->
        tasks.add(Task(id = nextId(), scheduleDayIndex = dayIndex, category = "Sabah Rutini", text = text, completed = false))
    }
    tasks.add(
        Task(
            id = nextId(),
            scheduleDayIndex = dayIndex,
            category = "Sabah Odak",
            text = focus.first,
            time = "06:00–08:00",
            completed = false,
        ),
    )
    tasks.add(
        Task(
            id = nextId(),
            scheduleDayIndex = dayIndex,
            category = "Öğle Uygulama",
            text = focus.second,
            time = "09:15–12:15",
            completed = false,
        ),
    )
    staticFizikselDisiplin.forEach { text ->
        tasks.add(Task(id = nextId(), scheduleDayIndex = dayIndex, category = "Fiziksel Disiplin", text = text, completed = false))
    }
    tasks.add(
        Task(
            id = nextId(),
            scheduleDayIndex = dayIndex,
            category = "Akşam Üstü",
            text = focus.third,
            time = "15:30–17:00",
            completed = false,
        ),
    )
    staticMentalTemizlik.forEach { text ->
        tasks.add(Task(id = nextId(), scheduleDayIndex = dayIndex, category = "Mental Temizlik", text = text, completed = false))
    }
    staticKulturelKapanis.forEach { text ->
        tasks.add(Task(id = nextId(), scheduleDayIndex = dayIndex, category = "Kültürel Kapanış", text = text, completed = false))
    }
    return tasks
}

fun buildInitialTasks(): List<Task> {
    var id = 1
    return (0 until ScheduleDayCount).flatMap { dayIdx ->
        buildTasksForDay(dayIdx) { id++ }
    }
}

/** Kalıcı tamamlanma kümesi ile şema görevlerini birleştirir (id sabit kaldığı sürece tutarlı). */
fun mergeTasksWithCompletion(baseTasks: List<Task>, completedIds: Set<Int>): List<Task> =
    baseTasks.map { t -> t.copy(completed = t.id in completedIds) }

val focusCategoryOrder = listOf("Sabah Odak", "Öğle Uygulama", "Akşam Üstü")

fun findActiveFocusTask(dayTasks: List<Task>): Task? {
    for (cat in focusCategoryOrder) {
        val t = dayTasks.firstOrNull { it.category == cat && !it.completed }
        if (t != null) return t
    }
    return null
}

/**
 * Pomodoro / derin odak oturumu için görev: önce klasik odak sırası, yoksa günde kalan herhangi bir eksik görev,
 * o da yoksa (gün tamamen bitmişse) odak bloklarından biri veya günün ilk görevi — süre sayılır, çift XP verilmez.
 */
fun findTaskForFocusSession(dayTasks: List<Task>): Task? {
    findActiveFocusTask(dayTasks)?.let { return it }
    dayTasks.firstOrNull { !it.completed }?.let { return it }
    for (cat in focusCategoryOrder) {
        dayTasks.firstOrNull { it.category == cat }?.let { return it }
    }
    return dayTasks.firstOrNull()
}

private const val DATE_PARSE_LOG_TAG = "DateParseError"

/** JVM unit test ortamında [Log] stub'ı patlamasın diye sarmalanır. */
private fun logDateParseError(message: String, exception: Throwable) {
    runCatching { Log.e(DATE_PARSE_LOG_TAG, message, exception) }
}

/**
 * Program gün indeksinin (0..[ScheduleDayCount]-1) takvim tarihi.
 * Grafik ve hafta hesapları için kullanılır.
 *
 * Dinamik takvimde [TimelineDay] listesi indeksi yanlışlıkla geçirilirse (prefetch / scroll)
 * uygulama çökmez; hata loglanır ve [scheduleDayToLocalDateFallback] döner.
 */
fun scheduleDayToLocalDate(dayIndex: Int): LocalDate =
    runCatching {
        check(dayIndex in 0 until ScheduleDayCount) {
            "dayIndex=$dayIndex, beklenen aralık=0..${ScheduleDayCount - 1}"
        }
        scheduleStart.plusDays(dayIndex.toLong())
    }.getOrElse { exception ->
        logDateParseError(
            "Hatalı tarih verisi: dayIndex=$dayIndex (program günü değil, timeline indeksi olabilir)",
            exception,
        )
        scheduleDayToLocalDateFallback(dayIndex)
    }

/**
 * [scheduleDayToLocalDate] aralık dışı girdi için güvenli varsayılan.
 * - Negatif indeks → program başlangıcı
 * - Program süresini aşan indeks → bugün (dinamik takvim seçimi)
 */
private fun scheduleDayToLocalDateFallback(dayIndex: Int): LocalDate =
    if (dayIndex < 0) scheduleStart else LocalDate.now()

/**
 * Aralık dışı indeksler için esnek dönüşüm (mapper, Task varsayılanı).
 * Program penceresi içindeyse doğrudan eşleme; dışında gün sayısı offset olarak uygulanır.
 */
fun scheduleDayToLocalDateLenient(dayIndex: Int): LocalDate =
    runCatching {
        if (dayIndex in 0 until ScheduleDayCount) {
            scheduleStart.plusDays(dayIndex.toLong())
        } else {
            scheduleStart.plusDays(dayIndex.coerceAtLeast(0).toLong())
        }
    }.getOrElse { exception ->
        logDateParseError("Hatalı tarih verisi (lenient): dayIndex=$dayIndex", exception)
        LocalDate.now()
    }

/**
 * Tarihten program gün indeksine ters çevrim. Aralık dışında -1 döner — PlanScreen filtresi
 * bu kayıtları görmez (timeline yalnızca 0..44'ü gösterir).
 */
fun scheduleDayIndexForDateOrNegative(date: LocalDate): Int {
    val days = java.time.temporal.ChronoUnit.DAYS.between(scheduleStart, date).toInt()
    return if (days in 0 until ScheduleDayCount) days else -1
}

private fun shortDayLabel(dow: DayOfWeek): String = when (dow) {
    DayOfWeek.MONDAY -> "Pzt"
    DayOfWeek.TUESDAY -> "Sal"
    DayOfWeek.WEDNESDAY -> "Çar"
    DayOfWeek.THURSDAY -> "Per"
    DayOfWeek.FRIDAY -> "Cum"
    DayOfWeek.SATURDAY -> "Cmt"
    DayOfWeek.SUNDAY -> "Paz"
}

private fun formatWeekRangeTurkish(monday: LocalDate, sunday: LocalDate): String {
    fun monthAbbr(d: LocalDate) = if (d.monthValue == 4) "Nis" else "May"
    return if (monday.month == sunday.month) {
        "${monday.dayOfMonth}–${sunday.dayOfMonth} ${monthAbbr(monday)}"
    } else {
        "${monday.dayOfMonth} ${monthAbbr(monday)} – ${sunday.dayOfMonth} ${monthAbbr(sunday)}"
    }
}

private val analyticsCategories = listOf(
    "Sabah Rutini",
    "Sabah Odak",
    "Öğle Uygulama",
    "Fiziksel Disiplin",
    "Akşam Üstü",
    "Mental Temizlik",
    "Kültürel Kapanış",
)

/**
 * Tüm görevler üzerinden kategori bazlı tamamlanma oranı (0–1).
 * Plan ekranındaki kategori sırası ile uyumludur.
 */
fun computeCategoryCompletionRates(tasks: List<Task>): List<Pair<String, Float>> =
    analyticsCategories.map { cat ->
        val list = tasks.filter { it.category == cat }
        val r = if (list.isEmpty()) 0f else list.count { it.completed }.toFloat() / list.size
        cat to r
    }

/**
 * Haftalık çubuk verisinde en yüksek günlük tamamlanma.
 * Tüm günler %0 ise null; aynı en yüksek puanda birden fazla gün varsa listedeki ilk gün seçilir.
 */
fun bestPerformingDayInWeek(weeklyBars: List<WeeklyData>): WeeklyData? {
    if (weeklyBars.isEmpty()) return null
    val best = weeklyBars.maxBy { it.valPercent }
    return if (best.valPercent <= 0) null else best
}

private data class WeekCoreStats(
    val weeklyBars: List<WeeklyData>,
    val weekAveragePercent: Int,
    val completedInWeek: Int,
    val totalInWeek: Int,
    val weekDateRangeLabel: String,
)

private fun firstProgramMonday(): LocalDate =
    scheduleStart.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

private fun lastProgramMonday(): LocalDate {
    val lastDay = scheduleStart.plusDays((ScheduleDayCount - 1).toLong())
    return lastDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
}

/** Görev verisine göre hafta gezintisi sınırları; boşsa sabit programa düşer. */
private fun weekNavigationMondays(tasks: List<Task>): Pair<LocalDate, LocalDate> {
    if (tasks.isEmpty()) return firstProgramMonday() to lastProgramMonday()
    val minMonday = tasks.minOf { it.dayDate }
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val maxMonday = tasks.maxOf { it.dayDate }
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return minMonday to maxMonday
}

private fun buildWeekCoreStats(
    tasks: List<Task>,
    monday: LocalDate,
    highlightSelectedDate: LocalDate,
): WeekCoreStats {
    val sunday = monday.plusDays(6)
    val rangeLabel = formatWeekRangeTurkish(monday, sunday)

    val bars = mutableListOf<WeeklyData>()
    val dailyPercents = mutableListOf<Int>()
    var completedInWeek = 0
    var totalInWeek = 0

    for (offset in 0..6) {
        val date = monday.plusDays(offset.toLong())
        val dayTasks = tasks.filter { it.dayDate == date }
        val pct = if (dayTasks.isEmpty()) {
            0
        } else {
            (100f * dayTasks.count { it.completed } / dayTasks.size).roundToInt()
        }
        if (dayTasks.isNotEmpty()) {
            dailyPercents.add(pct)
            totalInWeek += dayTasks.size
            completedInWeek += dayTasks.count { it.completed }
        }
        bars.add(
            WeeklyData(
                day = shortDayLabel(date.dayOfWeek),
                valPercent = pct,
                active = date == highlightSelectedDate,
            ),
        )
    }

    val weekAvg = if (dailyPercents.isEmpty()) {
        0
    } else {
        dailyPercents.average().roundToInt()
    }

    return WeekCoreStats(
        weeklyBars = bars,
        weekAveragePercent = weekAvg,
        completedInWeek = completedInWeek,
        totalInWeek = totalInWeek,
        weekDateRangeLabel = rangeLabel,
    )
}

/**
 * @param selectedDate Plan takviminde seçili gerçek tarih ([ZenUiState.selectedDate]).
 * @param weekOffset Seçili tarihin haftasına göre kaç hafta geri/ileri (0 = o hafta).
 */
fun computeWeekAnalytics(
    tasks: List<Task>,
    selectedDate: LocalDate,
    weekOffset: Int = 0,
): WeekAnalytics {
    if (tasks.isEmpty()) {
        return emptyWeekAnalytics(selectedDate = selectedDate, weekOffset = weekOffset)
    }

    val anchor = selectedDate
    val anchorMonday = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val monday = anchorMonday.plusDays(weekOffset * 7L)

    val (minMonday, maxMonday) = weekNavigationMondays(tasks)
    val canGoPrev = monday > minMonday
    val canGoNext = monday < maxMonday

    val core = buildWeekCoreStats(tasks, monday, anchor)

    val priorMonday = monday.minusDays(7)
    val priorCore = buildWeekCoreStats(tasks, priorMonday, anchor)

    val hasPriorWeekData = priorMonday >= minMonday
    val priorWeekAveragePercent = if (hasPriorWeekData) priorCore.weekAveragePercent else null
    val weekOverWeekDelta = if (hasPriorWeekData) {
        core.weekAveragePercent - priorCore.weekAveragePercent
    } else {
        null
    }

    val selectedDayTasks = tasks.filter { it.dayDate == selectedDate }
    val selectedPct = if (selectedDayTasks.isEmpty()) {
        0
    } else {
        (100f * selectedDayTasks.count { it.completed } / selectedDayTasks.size).roundToInt()
    }

    return WeekAnalytics(
        weeklyBars = core.weeklyBars,
        weekAveragePercent = core.weekAveragePercent,
        selectedDayPercent = selectedPct,
        weekDateRangeLabel = core.weekDateRangeLabel,
        completedInWeek = core.completedInWeek,
        totalInWeek = core.totalInWeek,
        weekOffset = weekOffset,
        canGoToPreviousWeek = canGoPrev,
        canGoToNextWeek = canGoNext,
        priorWeekAveragePercent = priorWeekAveragePercent,
        weekOverWeekDelta = weekOverWeekDelta,
    )
}

/** Görev yokken güvenli varsayılan — bölme/hafta kıyası ve gezinme yapılmaz. */
private fun emptyWeekAnalytics(
    selectedDate: LocalDate,
    weekOffset: Int,
): WeekAnalytics {
    val anchorMonday = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val monday = anchorMonday.plusDays(weekOffset * 7L)
    val core = buildWeekCoreStats(emptyList(), monday, selectedDate)
    return WeekAnalytics(
        weeklyBars = core.weeklyBars,
        weekAveragePercent = 0,
        selectedDayPercent = 0,
        weekDateRangeLabel = core.weekDateRangeLabel,
        completedInWeek = 0,
        totalInWeek = 0,
        weekOffset = weekOffset,
        canGoToPreviousWeek = false,
        canGoToNextWeek = false,
        priorWeekAveragePercent = null,
        weekOverWeekDelta = null,
    )
}

