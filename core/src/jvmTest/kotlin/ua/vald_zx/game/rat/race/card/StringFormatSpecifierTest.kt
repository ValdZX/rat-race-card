package ua.vald_zx.game.rat.race.card

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class StringFormatSpecifierTest {

    private val supported = Regex("""%(\d+)\$[ds]""")
    private val anyPercent = Regex("""%\S*""")
    private val entry = Regex("""<string name="([^"]+)">(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)

    private val bundles = listOf(
        File("src/commonMain/composeResources/values/strings.xml"),
        File("src/commonMain/composeResources/values-uk/strings.xml"),
    )

    @Test
    fun everyPlaceholderIsOneComposeCanSubstitute() {
        val broken = bundles.flatMap { file ->
            entry.findAll(file.readText()).mapNotNull { match ->
                val body = match.groupValues[2]
                val leftovers = anyPercent.findAll(supported.replace(body, "")).map { it.value }
                    .filter { it.length > 1 && (it[1].isDigit() || it[1] == '%') }
                    .toList()
                if (leftovers.isEmpty()) null else "${file.name}/${match.groupValues[1]}: $leftovers"
            }
        }

        assertTrue(
            broken.isEmpty(),
            "Compose підставляє лише %N\$s та %N\$d — решта показується гравцю як є: $broken",
        )
    }

    @Test
    fun theSameArgumentsAreExpectedInBothLocales() {
        val perBundle = bundles.map { file ->
            entry.findAll(file.readText()).associate { match ->
                match.groupValues[1] to supported.findAll(match.groupValues[2])
                    .map { it.groupValues[1].toInt() }
                    .toSortedSet()
            }
        }
        val (english, ukrainian) = perBundle
        val mismatched = english.keys.intersect(ukrainian.keys)
            .filter { english[it] != ukrainian[it] }
            .map { "$it: en=${english[it]} uk=${ukrainian[it]}" }

        assertTrue(mismatched.isEmpty(), "переклад втратив або вигадав аргумент: $mismatched")
    }
}
