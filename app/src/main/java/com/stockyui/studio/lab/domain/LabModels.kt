package com.stockyui.studio.lab.domain

import androidx.compose.runtime.Immutable

enum class LabModule(val title: String, val subtitle: String, val badge: String) {
    HUB("STOCK CREATOR LAB", "Творча лабораторія автора", "LAB"),
    GALLERY("Галерея ідей", "12 категорій, пошук, обране", "01"),
    GENERATOR("Генератор ідей", "Концепція та 8–12 кадрів", "02"),
    SERIES("Конструктор серій", "План зйомки та контроль повторів", "03"),
    ACADEMY("Stock Academy", "Уроки, завдання та чеклісти", "04"),
    TOOLS("Інструменти автора", "Назви, описи, ключові слова", "05"),
    ANALYZER("Аналізатор якості", "Офлайн-перевірка технічних параметрів", "06"),
    PORTFOLIO("Портфоліо і прогрес", "Проєкти, цілі та бекап", "07")
}

enum class LabCategory(val titleUa: String, val titleEn: String) {
    LIFESTYLE("Lifestyle", "Lifestyle"),
    BUSINESS("Бізнес", "Business"),
    TECHNOLOGY("Технології", "Technology"),
    FOOD("Їжа", "Food"),
    NATURE("Природа", "Nature"),
    TRAVEL("Подорожі", "Travel"),
    HEALTHCARE("Здоров’я", "Healthcare"),
    EDUCATION("Освіта", "Education"),
    HOME_INTERIOR("Дім та інтер’єр", "Home & Interior"),
    ABSTRACT("Абстракція", "Abstract"),
    SEASONAL("Сезонне", "Seasonal"),
    BACKGROUNDS_TEXTURES("Фони і текстури", "Backgrounds & Textures")
}

enum class ProjectStatus(val titleUa: String) {
    IDEA("Ідея"),
    PLANNED("Заплановано"),
    IN_PROGRESS("У роботі"),
    READY("Готово"),
    PUBLISHED("Опубліковано")
}

enum class ShotOrientation(val label: String) {
    HORIZONTAL("Горизонтальний"),
    VERTICAL("Вертикальний"),
    SQUARE("Квадрат 1:1")
}

enum class ShotScale(val label: String) {
    CLOSE_UP("Крупний план"),
    MEDIUM("Середній план"),
    WIDE("Загальний план")
}

@Immutable
data class InspirationIdea(
    val id: String,
    val category: LabCategory,
    val title: String,
    val description: String,
    val commercialUse: String,
    val composition: String,
    val lighting: String,
    val palette: String,
    val props: List<String>,
    val angles: List<String>,
    val seriesPotential: String
)

@Immutable
data class ConceptRequest(
    val category: LabCategory = LabCategory.LIFESTYLE,
    val theme: String = "Мінімалізм",
    val subject: String = "",
    val style: String = "Світлий студійний",
    val audience: String = "Бренди та малий бізнес"
)

@Immutable
data class GeneratedConcept(
    val id: String,
    val request: ConceptRequest,
    val title: String,
    val summary: String,
    val story: String,
    val composition: String,
    val lighting: String,
    val palette: String,
    val props: List<String>,
    val shotIdeas: List<String>,
    val alternativeCompositions: List<String>
)

@Immutable
data class SeriesShot(
    val id: String,
    val order: Int,
    val title: String,
    val story: String,
    val composition: String,
    val angle: String,
    val lighting: String,
    val background: String,
    val props: String,
    val accent: String,
    val usage: String,
    val orientation: ShotOrientation,
    val scale: ShotScale,
    val isDone: Boolean = false
)

@Immutable
data class CreatorMetadataDraft(
    val title: String = "",
    val description: String = "",
    val keywords: String = "",
    val category: String = "Lifestyle",
    val seriesName: String = "",
    val checkedItems: List<String> = emptyList()
)

@Immutable
data class StockSeriesProject(
    val id: String,
    val title: String,
    val category: LabCategory,
    val createdAtIso: String,
    val status: ProjectStatus = ProjectStatus.PLANNED,
    val conceptSummary: String = "",
    val notes: String = "",
    val isFavorite: Boolean = false,
    val shots: List<SeriesShot> = emptyList(),
    val metadata: CreatorMetadataDraft = CreatorMetadataDraft()
) {
    val completedShotsCount: Int get() = shots.count { it.isDone }
}

@Immutable
data class AcademyLesson(
    val id: String,
    val topic: String,
    val title: String,
    val summary: String,
    val keyPoints: List<String>,
    val practicalTask: String,
    val checklist: List<String>
)

@Immutable
data class HistoryEntry(
    val timestampIso: String,
    val label: String
)

@Immutable
data class LabPersistedData(
    val projects: List<StockSeriesProject> = emptyList(),
    val favoriteIdeaIds: Set<String> = emptySet(),
    val completedLessonIds: Set<String> = emptySet(),
    val completedTaskIds: Set<String> = emptySet(),
    val lessonChecklistDone: Map<String, Set<String>> = emptyMap(),
    val personalGoalShots: Int = 50,
    val history: List<HistoryEntry> = emptyList(),
    val metadataDraft: CreatorMetadataDraft = CreatorMetadataDraft()
)

@Immutable
data class RepetitionWarning(
    val message: String,
    val shotOrders: List<Int>
)