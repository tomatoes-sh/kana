package app.kana.learn.ui.path

import app.kana.learn.model.CompanionId
import app.kana.learn.model.CompanionProfile
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.model.JlptTrackMeta
import app.kana.learn.model.JlptUnit
import app.kana.learn.model.KanaCatalogBundle

fun buildKanaPathChapters(
    catalog: KanaCatalogBundle,
    completedUnitIds: Set<String>,
    gateStatus: GateProgressStatus,
    companions: List<CompanionProfile>,
): List<PathChapterUi> {
    val unitById = catalog.pathUnits.associateBy { it.id }
    val metaById = catalog.unitMeta.associateBy { it.unitId }
    val orderedCompanions = listOf(
        CompanionId.HACHI.id,
        CompanionId.REI.id,
        CompanionId.MINA.id,
        CompanionId.KENJI.id,
        CompanionId.POKO.id,
    ).mapNotNull { id -> companions.firstOrNull { it.id == id } }
    val fallbackComp = companions.firstOrNull()

    val kanaTrailTips = listOf(
        "Watch the loop vs open tail on ぬ and め. Never recite the chart.",
        "Spot the curl direction on わ, れ, and ね before tapping.",
        "Read Dakuten pairs by ear first, then lock the voicing mark.",
        "Small ゃ, ゅ, ょ glide into one quick beat, never two syllables.",
        "シ smiles up from the bottom; ツ drops down from the top.",
        "ン rises from below; ソ strokes down from the top left.",
        "Hear the audio once without squinting at lookalike twins.",
        "Mix Hiragana and Katakana fast so both scripts share one reflex.",
    )

    var runningUnitNumber = 0
    var activeAssigned = false
    val result = mutableListOf<PathChapterUi>()

    catalog.pathSections.forEach { section ->
        val gateForSection = when (section.script) {
            "katakana" -> PathGateKind.KATAKANA
            "cross" -> PathGateKind.CROSS_SCRIPT
            else -> null
        }
        val sectionLocked = when (gateForSection) {
            PathGateKind.KATAKANA -> !gateStatus.katakanaUnlocked
            PathGateKind.CROSS_SCRIPT -> !gateStatus.crossScriptUnlocked
            null -> false
        }

        section.chapters.forEachIndexed { idxInSection, chapter ->
            val comp = orderedCompanions.getOrNull((chapter.order - 1) % orderedCompanions.size.coerceAtLeast(1))
                ?: fallbackComp
            val tip = kanaTrailTips[(chapter.order - 1).coerceAtLeast(0) % kanaTrailTips.size]

            val nodes = chapter.unitIds.mapNotNull { uid ->
                val unit = unitById[uid] ?: return@mapNotNull null
                val meta = metaById[uid]
                runningUnitNumber++
                val done = uid in completedUnitIds
                val isActive = !done && !sectionLocked && !activeAssigned
                if (isActive) activeAssigned = true
                PathUnitNodeUi(
                    id = uid,
                    number = runningUnitNumber,
                    title = meta?.shortTitle?.ifBlank { unit.title } ?: unit.title,
                    focusLabel = meta?.focusLabel ?: unit.kind,
                    estimatedMinutes = meta?.estimatedMinutes ?: 3,
                    completed = done,
                    isActive = isActive,
                    isLocked = sectionLocked,
                    lockedGate = if (sectionLocked) gateForSection else null,
                )
            }

            result.add(
                PathChapterUi(
                    id = chapter.id,
                    chapterIndex = chapter.order,
                    title = chapter.title,
                    subtitle = chapter.subtitle,
                    companionId = comp?.id ?: CompanionId.HACHI.id,
                    companionName = comp?.name ?: "Hachi",
                    trailheadTip = tip,
                    gateBeforeChapter = if (idxInSection == 0) gateForSection else null,
                    units = nodes,
                ),
            )
        }
    }
    return result
}

fun buildJlptPathChapters(
    trackMeta: JlptTrackMeta,
    units: List<JlptUnit>,
    completedUnitIds: Set<String>,
    companions: List<CompanionProfile>,
): List<PathChapterUi> {
    val unitById = units.associateBy { it.id }
    val resolvedId = CompanionId.fromId(trackMeta.animal).id
    val comp = companions.firstOrNull { it.id == resolvedId } ?: companions.firstOrNull()
    val quips = comp?.voice?.pathQuips.orEmpty()
    var activeAssigned = false
    var runningUnitNumber = 0

    return trackMeta.chapters.map { chapter ->
        val tip = if (quips.isNotEmpty()) {
            quips[(chapter.index - 1).coerceAtLeast(0) % quips.size]
        } else {
            chapter.subtitle
        }
        val nodes = chapter.unitIds.mapNotNull { uid ->
            val unit = unitById[uid] ?: return@mapNotNull null
            runningUnitNumber++
            val done = uid in completedUnitIds
            val isActive = !done && !activeAssigned
            if (isActive) activeAssigned = true
            PathUnitNodeUi(
                id = uid,
                number = runningUnitNumber,
                title = unit.title,
                focusLabel = unit.kind.replaceFirstChar { it.uppercase() },
                estimatedMinutes = unit.estimatedMinutes,
                completed = done,
                isActive = isActive,
                isLocked = false,
            )
        }
        PathChapterUi(
            id = chapter.id,
            chapterIndex = chapter.index,
            title = chapter.title,
            subtitle = chapter.subtitle,
            companionId = comp?.id ?: resolvedId,
            companionName = comp?.name ?: "Hachi",
            trailheadTip = tip,
            gateBeforeChapter = null,
            units = nodes,
        )
    }
}
