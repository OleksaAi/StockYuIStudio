package com.stockyui.studio.lab

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.stockyui.studio.lab.data.LabContentLibrary
import com.stockyui.studio.lab.data.LabRepository
import com.stockyui.studio.lab.domain.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

class LabState(private val repository: LabRepository) {

    var activeModule by mutableStateOf(LabModule.HUB)
        private set

    var persisted by mutableStateOf(repository.load())
        private set

    var activeProjectId by mutableStateOf<String?>(persisted.projects.firstOrNull()?.id)
        private set

    var latestConcept by mutableStateOf<GeneratedConcept?>(null)
        private set

    var conceptRequest by mutableStateOf(ConceptRequest())

    var toastMessage by mutableStateOf<String?>(null)
        private set

    private val timeFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    val activeProject: StockSeriesProject?
        get() = persisted.projects.firstOrNull { it.id == activeProjectId }

    val totalCompletedShots: Int
        get() = persisted.projects.sumOf { it.completedShotsCount }

    val totalPlannedShots: Int
        get() = persisted.projects.sumOf { it.shots.size }

    val overallProgressFraction: Float
        get() {
            val lessonScore = persisted.completedLessonIds.size.toFloat() / LabContentLibrary.lessons.size.coerceAtLeast(1)
            val goalScore = totalCompletedShots.toFloat() / persisted.personalGoalShots.coerceAtLeast(1)
            return ((lessonScore * 0.4f) + (goalScore.coerceAtMost(1f) * 0.6f)).coerceIn(0f, 1f)
        }

    fun openModule(module: LabModule) { activeModule = module }
    fun goHome() { activeModule = LabModule.HUB }
    fun clearToast() { toastMessage = null }

    private fun commit(next: LabPersistedData, logLabel: String? = null) {
        val withHistory = if (logLabel != null) {
            val entry = HistoryEntry(LocalDateTime.now().format(timeFmt), logLabel)
            next.copy(history = (listOf(entry) + next.history).take(40))
        } else next
        persisted = withHistory
        repository.save(withHistory)
    }

    fun toggleFavoriteIdea(ideaId: String) {
        val nextFavs = persisted.favoriteIdeaIds.toMutableSet().apply {
            if (!add(ideaId)) remove(ideaId)
        }
        commit(persisted.copy(favoriteIdeaIds = nextFavs))
    }

    fun createProjectFromIdea(idea: InspirationIdea) {
        val project = LabContentLibrary.buildSeriesProject(
            title = idea.title,
            category = idea.category,
            conceptSummary = idea.description,
            baseProps = idea.props
        )
        activeProjectId = project.id
        commit(persisted.copy(projects = listOf(project) + persisted.projects), "Створено серію з ідеї: ${idea.title}")
        toastMessage = "Створено серію «${idea.title}» (${project.shots.size} кадрів)"
        activeModule = LabModule.SERIES
    }

    fun generateConceptNow() {
        latestConcept = LabContentLibrary.generateConcept(conceptRequest)
        toastMessage = "Концепцію сформовано локально (шаблонний рушій)"
    }

    fun createSeriesFromConcept(concept: GeneratedConcept) {
        val project = LabContentLibrary.buildSeriesProject(
            title = concept.title,
            category = concept.request.category,
            conceptSummary = concept.summary,
            baseProps = concept.props
        )
        activeProjectId = project.id
        commit(persisted.copy(projects = listOf(project) + persisted.projects), "Створено серію з концепції: ${concept.title}")
        toastMessage = "Серію створено та збережено"
        activeModule = LabModule.SERIES
    }

    fun selectProject(projectId: String, openSeries: Boolean = false) {
        activeProjectId = projectId
        if (openSeries) activeModule = LabModule.SERIES
    }

    fun createQuickSeries(title: String, category: LabCategory) {
        val clean = title.trim().ifBlank { "Нова серія (${category.titleUa})" }
        val project = LabContentLibrary.buildSeriesProject(
            title = clean,
            category = category,
            conceptSummary = "Комерційна серія в категорії ${category.titleUa}."
        )
        activeProjectId = project.id
        commit(persisted.copy(projects = listOf(project) + persisted.projects), "Нова серія: $clean")
        toastMessage = "Серію «$clean» створено"
    }

    fun toggleShotDone(projectId: String, shotId: String) {
        val nextProjects = persisted.projects.map { proj ->
            if (proj.id != projectId) proj
            else {
                val updatedShots = proj.shots.map { s ->
                    if (s.id == shotId) s.copy(isDone = !s.isDone) else s
                }
                val newStatus = when {
                    updatedShots.isNotEmpty() && updatedShots.all { it.isDone } -> ProjectStatus.READY
                    updatedShots.any { it.isDone } -> ProjectStatus.IN_PROGRESS
                    else -> proj.status
                }
                proj.copy(shots = updatedShots, status = newStatus)
            }
        }
        commit(persisted.copy(projects = nextProjects))
    }

    fun addCustomShot(projectId: String, title: String, orientation: ShotOrientation, scale: ShotScale) {
        val clean = title.trim()
        if (clean.isBlank()) return
        val nextProjects = persisted.projects.map { proj ->
            if (proj.id != projectId) proj
            else {
                val nextOrder = (proj.shots.maxOfOrNull { it.order } ?: 0) + 1
                val newShot = SeriesShot(
                    id = "shot_${UUID.randomUUID().toString().take(8)}",
                    order = nextOrder,
                    title = clean,
                    story = clean,
                    composition = "Довільна авторська композиція",
                    angle = "Авторський ракурс",
                    lighting = "Природне / студійне",
                    background = "Під обрану концепцію",
                    props = "Реквізит проєкту",
                    accent = "Додатковий кадр серії",
                    usage = when (orientation) {
                        ShotOrientation.HORIZONTAL -> "Банери, сайти"
                        ShotOrientation.VERTICAL -> "Stories, соцмережі"
                        ShotOrientation.SQUARE -> "Каталоги, пости"
                    },
                    orientation = orientation,
                    scale = scale
                )
                proj.copy(shots = proj.shots + newShot)
            }
        }
        commit(persisted.copy(projects = nextProjects), "Додано кадр у серію")
    }

    fun removeShot(projectId: String, shotId: String) {
        val nextProjects = persisted.projects.map { proj ->
            if (proj.id != projectId) proj
            else {
                val reindexed = proj.shots.filterNot { it.id == shotId }.mapIndexed { i, s -> s.copy(order = i + 1) }
                proj.copy(shots = reindexed)
            }
        }
        commit(persisted.copy(projects = nextProjects))
    }

    fun toggleLessonCompleted(lessonId: String) {
        val next = persisted.completedLessonIds.toMutableSet().apply { if (!add(lessonId)) remove(lessonId) }
        commit(persisted.copy(completedLessonIds = next), "Оновлено прогрес уроку")
    }

    fun toggleTaskCompleted(lessonId: String) {
        val next = persisted.completedTaskIds.toMutableSet().apply { if (!add(lessonId)) remove(lessonId) }
        commit(persisted.copy(completedTaskIds = next))
    }

    fun toggleLessonChecklistItem(lessonId: String, item: String) {
        val currentMap = persisted.lessonChecklistDone.toMutableMap()
        val set = currentMap[lessonId]?.toMutableSet() ?: mutableSetOf()
        if (!set.add(item)) set.remove(item)
        currentMap[lessonId] = set
        commit(persisted.copy(lessonChecklistDone = currentMap))
    }

    fun updateMetadataDraft(draft: CreatorMetadataDraft) {
        commit(persisted.copy(metadataDraft = draft))
    }

    fun attachMetadataToProject(projectId: String, draft: CreatorMetadataDraft) {
        val nextProjects = persisted.projects.map { p -> if (p.id == projectId) p.copy(metadata = draft) else p }
        commit(persisted.copy(projects = nextProjects, metadataDraft = draft), "Оновлено метадані проєкту")
        toastMessage = "Метадані збережено в проєкті"
    }

    fun toggleProjectFavorite(projectId: String) {
        val nextProjects = persisted.projects.map { p -> if (p.id == projectId) p.copy(isFavorite = !p.isFavorite) else p }
        commit(persisted.copy(projects = nextProjects))
    }

    fun updateProjectNotesAndStatus(projectId: String, notes: String, status: ProjectStatus) {
        val nextProjects = persisted.projects.map { p -> if (p.id == projectId) p.copy(notes = notes, status = status) else p }
        commit(persisted.copy(projects = nextProjects))
        toastMessage = "Збережено нотатки та статус"
    }

    fun deleteProject(projectId: String) {
        val nextProjects = persisted.projects.filterNot { it.id == projectId }
        if (activeProjectId == projectId) activeProjectId = nextProjects.firstOrNull()?.id
        commit(persisted.copy(projects = nextProjects), "Видалено проєкт")
    }

    fun updatePersonalGoal(goal: Int) {
        commit(persisted.copy(personalGoalShots = goal.coerceIn(5, 1000)))
    }

    fun exportBackupJson(): String = repository.exportBackupJson(persisted)

    fun importBackupJson(raw: String): Boolean {
        return repository.importBackupJson(raw)
            .onSuccess { restored ->
                persisted = restored
                activeProjectId = restored.projects.firstOrNull()?.id
                toastMessage = "Бекап успішно відновлено (${restored.projects.size} серій)"
            }
            .onFailure { toastMessage = "Помилка формату JSON-бекапу" }
            .isSuccess
    }
}
