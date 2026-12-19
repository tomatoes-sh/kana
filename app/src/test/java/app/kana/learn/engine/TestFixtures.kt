package app.kana.learn.engine

import app.kana.learn.data.CurriculumRepository
import java.io.File

internal object TestFixtures {
    val repo: CurriculumRepository by lazy {
        val candidates = listOf(
            File("src/main/assets/curriculum"),
            File("app/src/main/assets/curriculum"),
        )
        val dir = candidates.firstOrNull { it.exists() && File(it, "kana_catalog.json").exists() }
            ?: error("Could not locate curriculum assets from cwd=${File(".").absolutePath}")
        CurriculumRepository.fromDirectory(dir)
    }
}
