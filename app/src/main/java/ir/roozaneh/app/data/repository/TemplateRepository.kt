package ir.roozaneh.app.data.repository

import ir.roozaneh.app.data.local.AppDatabase
import ir.roozaneh.app.data.local.ChecklistItemEntity
import ir.roozaneh.app.data.local.HabitEntity
import ir.roozaneh.app.data.local.ProjectEntity
import ir.roozaneh.app.data.local.TaskEntity
import ir.roozaneh.app.data.local.TemplateEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class TemplateTask(
    val title: String,
    val description: String = "",
    /** days after the chosen start date */
    val dueOffset: Int? = null,
    val priority: Int = 1,
    val checklist: List<String> = emptyList(),
    val subtasks: List<String> = emptyList(),
    val time: String? = null
)

@Serializable
data class TemplateHabit(
    val name: String,
    val description: String = "",
    val daysMask: Int = 0b1111111,
    val targetPerDay: Int = 1
)

@Serializable
data class TemplatePayload(
    val projectName: String? = null,
    val tasks: List<TemplateTask> = emptyList(),
    val habits: List<TemplateHabit> = emptyList()
)

class TemplateRepository(
    private val db: AppDatabase,
    private val taskRepository: TaskRepository
) {
    private val dao = db.templateDao()
    private val json = Json { ignoreUnknownKeys = true }

    fun observe(): Flow<List<TemplateEntity>> = dao.observe()
    suspend fun all(): List<TemplateEntity> = dao.getAll()

    suspend fun save(template: TemplateEntity): Long =
        if (template.id == 0L) dao.upsert(template) else template.id.also { dao.upsert(template) }
    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun apply(template: TemplateEntity, startDay: Long, projectId: Long? = null): Int {
        val payload = runCatching { json.decodeFromString<TemplatePayload>(template.payload) }
            .getOrElse { return 0 }
        var created = 0

        val targetProject = projectId ?: payload.projectName?.let { name ->
            db.projectDao().insertAll(
                listOf(ProjectEntity(name = name, description = template.description, color = 0xFF6C5CE7))
            ).firstOrNull()
        }

        payload.tasks.forEachIndexed { index, t ->
            val taskId = taskRepository.save(
                TaskEntity(
                    title = t.title,
                    notes = t.description,
                    projectId = targetProject,
                    dueDate = t.dueOffset?.let { startDay + it },
                    dueMinutes = t.time?.let { parseTime(it) },
                    priority = t.priority,
                    sortOrder = index
                )
            )
            t.checklist.forEach { line ->
                db.checklistDao().upsert(ChecklistItemEntity(taskId = taskId, text = line))
            }
            t.subtasks.forEach { sub ->
                db.taskDao().upsert(
                    TaskEntity(title = sub, parentId = taskId, projectId = targetProject)
                )
            }
            created++
        }

        payload.habits.forEach { h ->
            db.habitDao().upsert(
                HabitEntity(
                    name = h.name,
                    description = h.description,
                    daysMask = h.daysMask,
                    targetPerDay = h.targetPerDay
                )
            )
            created++
        }
        return created
    }

    private fun parseTime(value: String): Int? = runCatching {
        val p = value.split(":")
        p[0].toInt() * 60 + (p.getOrNull(1)?.toInt() ?: 0)
    }.getOrNull()

    suspend fun seedBuiltInsIfNeeded() {
        if (dao.count() > 0) return
        dao.insertAll(BuiltInTemplates.all())
    }
}

object BuiltInTemplates {

    private val json = Json

    private fun encode(payload: TemplatePayload) = json.encodeToString(TemplatePayload.serializer(), payload)

    fun all(): List<TemplateEntity> = listOf(
        TemplateEntity(
            title = "بازبینی روزانه",
            description = "سه کار کوتاه برای آغاز و پایان روز",
            category = "daily",
            builtIn = true,
            payload = encode(
                TemplatePayload(
                    tasks = listOf(
                        TemplateTask("برنامه امروز را مرور کن", dueOffset = 0, priority = 2, time = "08:30"),
                        TemplateTask("سه کار مهم امروز را انتخاب کن", dueOffset = 0, priority = 3, time = "09:00"),
                        TemplateTask("بازبینی پایان روز", dueOffset = 0, priority = 1, time = "21:00", checklist = listOf("کارهای انجام‌شده", "کارهای باقی‌مانده", "انتقال به فردا"))
                    )
                )
            )
        ),
        TemplateEntity(
            title = "برنامه‌ریزی هفتگی",
            description = "مرور هفته و تعیین اهداف",
            category = "weekly",
            builtIn = true,
            payload = encode(
                TemplatePayload(
                    projectName = "برنامه هفتگی",
                    tasks = listOf(
                        TemplateTask("مرور هفته گذشته", dueOffset = 0, priority = 2, checklist = listOf("دستاوردها", "موانع")),
                        TemplateTask("تعیین سه هدف اصلی هفته", dueOffset = 0, priority = 3),
                        TemplateTask("زمان‌بندی جلسات", dueOffset = 1, priority = 2),
                        TemplateTask("بازبینی پایان هفته", dueOffset = 6, priority = 1)
                    )
                )
            )
        ),
        TemplateEntity(
            title = "چک‌لیست سفر",
            description = "آماده‌سازی کامل برای سفر",
            category = "travel",
            builtIn = true,
            payload = encode(
                TemplatePayload(
                    projectName = "سفر",
                    tasks = listOf(
                        TemplateTask("رزرو بلیت", dueOffset = 0, priority = 3),
                        TemplateTask("رزرو اقامتگاه", dueOffset = 0, priority = 3),
                        TemplateTask("بیمه سفر", dueOffset = 1, priority = 2),
                        TemplateTask("بسته‌بندی", dueOffset = 2, priority = 2, checklist = listOf("لباس", "دارو", "شارژر", "مدارک"))
                    )
                )
            )
        ),
        TemplateEntity(
            title = "شروع پروژه",
            description = "گام‌های اولیه راه‌اندازی یک پروژه",
            category = "work",
            builtIn = true,
            payload = encode(
                TemplatePayload(
                    projectName = "پروژه جدید",
                    tasks = listOf(
                        TemplateTask("تعریف محدوده پروژه", dueOffset = 0, priority = 3, checklist = listOf("اهداف", "خروجی‌ها", "ذی‌نفعان")),
                        TemplateTask("شکستن کارها به وظایف", dueOffset = 1, priority = 3, subtasks = listOf("طراحی", "پیاده‌سازی", "تست")),
                        TemplateTask("تعیین جدول زمانی", dueOffset = 2, priority = 2),
                        TemplateTask("جلسه آغاز", dueOffset = 3, priority = 2)
                    )
                )
            )
        ),
        TemplateEntity(
            title = "برنامه مطالعه",
            description = "مطالعه منظم با عادت روزانه",
            category = "study",
            builtIn = true,
            payload = encode(
                TemplatePayload(
                    projectName = "مطالعه",
                    tasks = listOf(
                        TemplateTask("انتخاب منبع مطالعه", dueOffset = 0, priority = 2),
                        TemplateTask("تعیین هدف مطالعه", dueOffset = 0, priority = 2)
                    ),
                    habits = listOf(TemplateHabit("مطالعه روزانه", "حداقل ۳۰ دقیقه", targetPerDay = 1))
                )
            )
        ),
        TemplateEntity(
            title = "شروع عادت‌ها",
            description = "سه عادت پایه برای سلامتی",
            category = "health",
            builtIn = true,
            payload = encode(
                TemplatePayload(
                    habits = listOf(
                        TemplateHabit("نوشیدن آب", "۸ لیوان در روز", targetPerDay = 8),
                        TemplateHabit("پیاده‌روی", "۲۰ دقیقه", targetPerDay = 1),
                        TemplateHabit("خواب منظم", "", targetPerDay = 1)
                    )
                )
            )
        )
    )
}
