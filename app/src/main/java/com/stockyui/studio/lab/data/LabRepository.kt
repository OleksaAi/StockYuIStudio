package com.stockyui.studio.lab.data

import android.content.Context
import com.stockyui.studio.lab.domain.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class LabRepository(context: Context) {

    private val storageFile = File(context.filesDir, "stock_creator_lab_v1.json")

    fun load(): LabPersistedData {
        if (!storageFile.exists()) return LabPersistedData()
        return runCatching {
            val raw = storageFile.readText(Charsets.UTF_8)
            decodeFromJson(raw)
        }.getOrDefault(LabPersistedData())
    }

    fun save(data: LabPersistedData) {
        runCatching {
            storageFile.writeText(encodeToJson(data), Charsets.UTF_8)
        }
    }

    fun exportBackupJson(data: LabPersistedData): String = encodeToJson(data)

    fun importBackupJson(rawJson: String): Result<LabPersistedData> = runCatching {
        val parsed = decodeFromJson(rawJson)
        save(parsed)
        parsed
    }

    companion object {
        fun encodeToJson(data: LabPersistedData): String {
            val root = JSONObject()
            root.put("version", 1)
            root.put("personalGoalShots", data.personalGoalShots)
            root.put("favoriteIdeaIds", JSONArray(data.favoriteIdeaIds.toList()))
            root.put("completedLessonIds", JSONArray(data.completedLessonIds.toList()))
            root.put("completedTaskIds", JSONArray(data.completedTaskIds.toList()))

            val checklistsObj = JSONObject()
            data.lessonChecklistDone.forEach { (lessonId, items) ->
                checklistsObj.put(lessonId, JSONArray(items.toList()))
            }
            root.put("lessonChecklistDone", checklistsObj)

            val historyArr = JSONArray()
            data.history.takeLast(40).forEach { h ->
                historyArr.put(
                    JSONObject()
                        .put("timestampIso", h.timestampIso)
                        .put("label", h.label)
                )
            }
            root.put("history", historyArr)

            root.put("metadataDraft", encodeMetadata(data.metadataDraft))

            val projectsArr = JSONArray()
            data.projects.forEach { p ->
                val pObj = JSONObject()
                    .put("id", p.id)
                    .put("title", p.title)
                    .put("category", p.category.name)
                    .put("createdAtIso", p.createdAtIso)
                    .put("status", p.status.name)
                    .put("conceptSummary", p.conceptSummary)
                    .put("notes", p.notes)
                    .put("isFavorite", p.isFavorite)
                    .put("metadata", encodeMetadata(p.metadata))

                val shotsArr = JSONArray()
                p.shots.forEach { s ->
                    shotsArr.put(
                        JSONObject()
                            .put("id", s.id)
                            .put("order", s.order)
                            .put("title", s.title)
                            .put("story", s.story)
                            .put("composition", s.composition)
                            .put("angle", s.angle)
                            .put("lighting", s.lighting)
                            .put("background", s.background)
                            .put("props", s.props)
                            .put("accent", s.accent)
                            .put("usage", s.usage)
                            .put("orientation", s.orientation.name)
                            .put("scale", s.scale.name)
                            .put("isDone", s.isDone)
                    )
                }
                pObj.put("shots", shotsArr)
                projectsArr.put(pObj)
            }
            root.put("projects", projectsArr)
            return root.toString(2)
        }

        fun decodeFromJson(raw: String): LabPersistedData {
            val root = JSONObject(raw)
            val favs = jsonArrayToSet(root.optJSONArray("favoriteIdeaIds"))
            val lessons = jsonArrayToSet(root.optJSONArray("completedLessonIds"))
            val tasks = jsonArrayToSet(root.optJSONArray("completedTaskIds"))

            val checklistMap = mutableMapOf<String, Set<String>>()
            val checklistsObj = root.optJSONObject("lessonChecklistDone")
            if (checklistsObj != null) {
                val keys = checklistsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    checklistMap[k] = jsonArrayToSet(checklistsObj.optJSONArray(k))
                }
            }

            val historyList = mutableListOf<HistoryEntry>()
            val historyArr = root.optJSONArray("history")
            if (historyArr != null) {
                for (i in 0 until historyArr.length()) {
                    val o = historyArr.optJSONObject(i) ?: continue
                    historyList += HistoryEntry(
                        timestampIso = o.optString("timestampIso", ""),
                        label = o.optString("label", "")
                    )
                }
            }

            val projectsList = mutableListOf<StockSeriesProject>()
            val projectsArr = root.optJSONArray("projects")
            if (projectsArr != null) {
                for (i in 0 until projectsArr.length()) {
                    val o = projectsArr.optJSONObject(i) ?: continue
                    val cat = runCatching { LabCategory.valueOf(o.optString("category")) }
                        .getOrDefault(LabCategory.LIFESTYLE)
                    val status = runCatching { ProjectStatus.valueOf(o.optString("status")) }
                        .getOrDefault(ProjectStatus.PLANNED)

                    val shotsList = mutableListOf<SeriesShot>()
                    val sArr = o.optJSONArray("shots")
                    if (sArr != null) {
                        for (j in 0 until sArr.length()) {
                            val so = sArr.optJSONObject(j) ?: continue
                            val orient = runCatching { ShotOrientation.valueOf(so.optString("orientation")) }
                                .getOrDefault(ShotOrientation.HORIZONTAL)
                            val scale = runCatching { ShotScale.valueOf(so.optString("scale")) }
                                .getOrDefault(ShotScale.MEDIUM)
                            shotsList += SeriesShot(
                                id = so.optString("id", "shot_$j"),
                                order = so.optInt("order", j + 1),
                                title = so.optString("title", ""),
                                story = so.optString("story", ""),
                                composition = so.optString("composition", ""),
                                angle = so.optString("angle", ""),
                                lighting = so.optString("lighting", ""),
                                background = so.optString("background", ""),
                                props = so.optString("props", ""),
                                accent = so.optString("accent", ""),
                                usage = so.optString("usage", ""),
                                orientation = orient,
                                scale = scale,
                                isDone = so.optBoolean("isDone", false)
                            )
                        }
                    }

                    projectsList += StockSeriesProject(
                        id = o.optString("id", "proj_$i"),
                        title = o.optString("title", "Без назви"),
                        category = cat,
                        createdAtIso = o.optString("createdAtIso", ""),
                        status = status,
                        conceptSummary = o.optString("conceptSummary", ""),
                        notes = o.optString("notes", ""),
                        isFavorite = o.optBoolean("isFavorite", false),
                        shots = shotsList,
                        metadata = decodeMetadata(o.optJSONObject("metadata"))
                    )
                }
            }

            return LabPersistedData(
                projects = projectsList,
                favoriteIdeaIds = favs,
                completedLessonIds = lessons,
                completedTaskIds = tasks,
                lessonChecklistDone = checklistMap,
                personalGoalShots = root.optInt("personalGoalShots", 50).coerceAtLeast(1),
                history = historyList,
                metadataDraft = decodeMetadata(root.optJSONObject("metadataDraft"))
            )
        }

        private fun encodeMetadata(m: CreatorMetadataDraft): JSONObject = JSONObject()
            .put("title", m.title)
            .put("description", m.description)
            .put("keywords", m.keywords)
            .put("category", m.category)
            .put("seriesName", m.seriesName)
            .put("checkedItems", JSONArray(m.checkedItems))

        private fun decodeMetadata(o: JSONObject?): CreatorMetadataDraft {
            if (o == null) return CreatorMetadataDraft()
            return CreatorMetadataDraft(
                title = o.optString("title", ""),
                description = o.optString("description", ""),
                keywords = o.optString("keywords", ""),
                category = o.optString("category", "Lifestyle"),
                seriesName = o.optString("seriesName", ""),
                checkedItems = jsonArrayToSet(o.optJSONArray("checkedItems")).toList()
            )
        }

        private fun jsonArrayToSet(arr: JSONArray?): Set<String> {
            if (arr == null) return emptySet()
            val out = mutableSetOf<String>()
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "")
                if (s.isNotBlank()) out.add(s)
            }
            return out
        }
    }
}
