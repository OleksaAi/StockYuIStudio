package com.stockyui.studio.lab.domain

/**
 * Pure Kotlin local heuristic & template engine for Stock Creator Lab.
 * Explicitly non-AI, offline, deterministic, and does not fabricate brands, people, or unstated facts.
 */
object CreatorToolsEngine {

    val standardChecklist = listOf(
        "Кадр перевірено на 100% збільшенні (фокус, різкість, шум)",
        "Немає логотипів, торгових марок та захищеного дизайну",
        "Наявні релізи моделей (якщо є впізнавані люди)",
        "Наявні релізи власності (якщо є впізнавані об’єкти/інтер’єр)",
        "Опис відповідає лише тому, що реально видно на фото",
        "Ключові слова релевантні та без повторів/спаму",
        "Кадр експортовано у високій якості (≥ 4 Мп для більшості стоків)"
    )

    private val baseKeywordsByCategory: Map<LabCategory, List<String>> = mapOf(
        LabCategory.LIFESTYLE to listOf("lifestyle", "everyday", "authentic", "natural light", "modern living", "copy space"),
        LabCategory.BUSINESS to listOf("business", "workspace", "planning", "productivity", "minimalist desk", "corporate"),
        LabCategory.TECHNOLOGY to listOf("technology", "device", "digital", "minimal", "modern", "concept"),
        LabCategory.FOOD to listOf("food", "fresh", "ingredient", "tabletop", "overhead", "healthy"),
        LabCategory.NATURE to listOf("nature", "organic", "botanical", "texture", "natural", "outdoor"),
        LabCategory.TRAVEL to listOf("travel", "journey", "destination", "exploration", "scenic", "adventure"),
        LabCategory.HEALTHCARE to listOf("wellness", "health", "self care", "clean", "calm", "balance"),
        LabCategory.EDUCATION to listOf("education", "study", "learning", "notebook", "desk", "knowledge"),
        LabCategory.HOME_INTERIOR to listOf("interior", "home", "minimal", "decor", "cozy", "architecture"),
        LabCategory.ABSTRACT to listOf("abstract", "background", "pattern", "shape", "minimalist", "graphic"),
        LabCategory.SEASONAL to listOf("seasonal", "holiday", "celebration", "gift", "mood", "copy space"),
        LabCategory.BACKGROUNDS_TEXTURES to listOf("background", "texture", "surface", "backdrop", "material", "flat")
    )

    fun generateTitles(
        subject: String,
        category: LabCategory,
        style: String,
        mood: String
    ): List<String> {
        val cleanSubject = subject.trim().ifBlank { "commercial scene" }
        val cleanStyle = style.trim().ifBlank { "minimalist" }
        val cleanMood = mood.trim().ifBlank { "clean" }
        return listOf(
            "$cleanSubject in $cleanStyle style",
            "${category.titleEn} concept: $cleanSubject with copy space",
            "$cleanMood $cleanSubject — horizontal stock composition",
            "Close-up detail of $cleanSubject in natural light"
        )
    }

    fun generateDescription(
        subject: String,
        category: LabCategory,
        style: String,
        lighting: String,
        hasCopySpace: Boolean
    ): String {
        val s = subject.trim().ifBlank { "the main subject" }
        val st = style.trim().ifBlank { "clean commercial" }
        val lt = lighting.trim().ifBlank { "soft natural lighting" }
        val spaceClause = if (hasCopySpace) " Includes negative space suitable for text or layout placement." else ""
        return "Commercial ${category.titleEn.lowercase()} photograph featuring $s in a $st style under $lt.$spaceClause (Шаблонна чернетка — відредагуй під реальні деталі кадру.)"
    }

    fun suggestKeywords(
        subject: String,
        category: LabCategory,
        extraWords: String
    ): List<String> {
        val fromSubject = subject
            .lowercase()
            .split(Regex("[,;\\s]+"))
            .map { it.trim() }
            .filter { it.length >= 3 }

        val fromExtra = extraWords
            .lowercase()
            .split(Regex("[,;]+"))
            .map { it.trim() }
            .filter { it.length >= 2 }

        val base = baseKeywordsByCategory[category].orEmpty()
        return (fromSubject + fromExtra + base)
            .distinct()
            .take(30)
    }

    fun suggestCategory(subject: String, defaultCategory: LabCategory): String {
        val t = subject.lowercase()
        val matched = when {
            listOf("кава", "їжа", "випіч", "чай", "fruit", "food", "coffee", "tea").any { t.contains(it) } -> LabCategory.FOOD
            listOf("офіс", "ноутбук", "блокнот", "business", "desk", "laptop").any { t.contains(it) } -> LabCategory.BUSINESS
            listOf("рослин", "лист", "квіт", "ліс", "plant", "leaf", "nature").any { t.contains(it) } -> LabCategory.NATURE
            listOf("текстур", "камінь", "льон", "фон", "texture", "stone", "background").any { t.contains(it) } -> LabCategory.BACKGROUNDS_TEXTURES
            listOf("інтер’єр", "дім", "кімнат", "home", "interior", "decor").any { t.contains(it) } -> LabCategory.HOME_INTERIOR
            listOf("здоров", "spa", "свіч", "wellness", "health").any { t.contains(it) } -> LabCategory.HEALTHCARE
            else -> defaultCategory
        }
        return "${matched.titleUa} (${matched.titleEn})"
    }

    fun suggestSeriesNames(theme: String, category: LabCategory): List<String> {
        val t = theme.trim().ifBlank { category.titleUa }
        return listOf(
            "$t — Комерційна серія",
            "${category.titleUa}: $t (10 кадрів)",
            "$t — Різні ракурси та копі-спейс",
            "Minimal $t Collection"
        )
    }

    /**
     * Checks a Stock Series plan for repetitive compositions, orientations, or shot scales.
     */
    fun checkRepetitionWarnings(shots: List<SeriesShot>): List<RepetitionWarning> {
        if (shots.size < 2) return emptyList()
        val warnings = mutableListOf<RepetitionWarning>()

        val byComposition = shots.groupBy { it.composition.trim().lowercase() }
        byComposition.forEach { (comp, group) ->
            if (comp.isNotBlank() && group.size >= 3) {
                warnings += RepetitionWarning(
                    message = "Повторюється композиція «${group.first().composition}» (${group.size}×) — додай інше кадрування.",
                    shotOrders = group.map { it.order }
                )
            }
        }

        val byAngle = shots.groupBy { it.angle.trim().lowercase() }
        byAngle.forEach { (angle, group) ->
            if (angle.isNotBlank() && group.size >= 4) {
                warnings += RepetitionWarning(
                    message = "Забагато кадрів з ракурсу «${group.first().angle}» (${group.size}×) — розбав серію.",
                    shotOrders = group.map { it.order }
                )
            }
        }

        val horizontalCount = shots.count { it.orientation == ShotOrientation.HORIZONTAL }
        val verticalCount = shots.count { it.orientation == ShotOrientation.VERTICAL }
        if (shots.size >= 6 && verticalCount == 0) {
            warnings += RepetitionWarning(
                message = "Немає жодного вертикального кадру (для Stories/мобільної реклами).",
                shotOrders = emptyList()
            )
        }
        if (shots.size >= 6 && horizontalCount == 0) {
            warnings += RepetitionWarning(
                message = "Немає жодного горизонтального кадру (для банерів і сайтів).",
                shotOrders = emptyList()
            )
        }

        val distinctScales = shots.map { it.scale }.toSet().size
        if (shots.size >= 6 && distinctScales < 2) {
            warnings += RepetitionWarning(
                message = "Усі кадри одного плану — додай крупний, середній і загальний плани.",
                shotOrders = emptyList()
            )
        }

        return warnings
    }
}