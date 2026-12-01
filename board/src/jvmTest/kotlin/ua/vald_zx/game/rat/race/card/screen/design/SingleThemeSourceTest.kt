package ua.vald_zx.game.rat.race.card.screen.design

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class SingleThemeSourceTest {

    private val reference = Regex("""MaterialTheme\.(colorScheme|typography)\.\w+""")

    @Test
    fun boardScreensReadColoursAndTypeFromDesign() {
        val offenders = File("src/commonMain")
            .walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { file ->
                reference.findAll(file.readText()).map { "${file.name}: ${it.value}" }
            }
            .toList()

        assertTrue(
            offenders.isEmpty(),
            "MaterialTheme бере кольори з іншого джерела, ніж фон застосунку — " +
                "текст стає нечитабельним. Використай Design.scaffold / Design.semantic / Design.type: $offenders",
        )
    }
}
