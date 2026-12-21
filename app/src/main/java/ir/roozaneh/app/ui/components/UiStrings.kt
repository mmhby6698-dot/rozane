package ir.roozaneh.app.ui.components

/**
 * Centralized bilingual UI strings used across screens.
 *
 * Roozaneh switches Persian/English instantaneously in-app via [persian] without
 * recreating the Activity Configuration locale; keeping shared UI labels here avoids
 * scattered duplicates while preserving instant language toggling. System-level strings
 * (app name, widget, notification channels) remain in res/values(-fa)/strings.xml.
 */
object UiStrings {
    fun undo(persian: Boolean) = t(persian, "برگردان", "Undo")
    fun close(persian: Boolean) = t(persian, "بستن", "Close")
    fun retry(persian: Boolean) = t(persian, "تلاش مجدد", "Try again")
    fun planMyDay(persian: Boolean) = t(persian, "برنامه‌ی امروزم رو بچین", "Plan my day")
    fun breakIntoSubtasks(persian: Boolean) = t(persian, "شکستن به زیرکار", "Break into subtasks")
    fun openAiHub(persian: Boolean) = t(persian, "رفتن به مرکز هوش مصنوعی", "Open AI Hub")
    fun aiNotConfiguredTitle(persian: Boolean) = t(
        persian,
        "هوش مصنوعی هنوز تنظیم نشده",
        "AI provider not configured yet"
    )
    fun aiNotConfiguredBody(persian: Boolean) = t(
        persian,
        "برای استفاده از برنامه‌ریزی هوشمند و شکستن کارها به زیرکار، یک ارائه‌دهنده (مثل Gemini) را در مرکز هوش مصنوعی وصل کن.",
        "Connect an AI provider (such as Gemini) in AI Hub to use daily planning and smart subtask breakdown."
    )
}
