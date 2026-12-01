package ua.vald_zx.game.rat.race.card.design

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertTrue

class BoardPaletteLadderTest {

    private data class Variant(
        val name: String,
        val cells: BoardCellColors,
        val ink: Color,
    )

    private val variants = listOf(
        Variant("dark", DarkBoardCells, Color(0xFFF4F7F5)),
        Variant("light", LightBoardCells, Color(0xFF141A18)),
        Variant("vividDark", VividDarkBoardCells, Color(0xFFF4F7F5)),
        Variant("vividLight", VividLightBoardCells, Color(0xFF141A18)),
    )

    private fun Variant.ramps() = listOf(
        "service" to cells.service,
        "asset" to cells.asset,
        "card" to cells.card,
        "loss" to cells.loss,
        "life" to cells.life,
    )

    @Test
    fun everyFillCarriesTheIcon() {
        variants.forEach { variant ->
            variant.ramps().forEach { (family, ramp) ->
                BoardCellRank.entries.forEach { rank ->
                    val value = contrast(ramp[rank].fill, variant.ink)
                    assertTrue(
                        value >= 4.5,
                        "${variant.name}/$family/$rank: іконка на заливці дає лише $value",
                    )
                }
            }
        }
    }

    @Test
    fun everyBorderSeparatesTheCellFromItsNeighbour() {
        variants.forEach { variant ->
            variant.ramps().forEach { (family, ramp) ->
                BoardCellRank.entries.forEach { rank ->
                    val tone = ramp[rank]
                    val value = contrast(tone.fill, tone.edge)
                    assertTrue(
                        value >= 1.8,
                        "${variant.name}/$family/$rank: рамка зливається із заливкою ($value)",
                    )
                }
            }
        }
    }

    @Test
    fun rankIsReadableWithoutColour() {
        variants.forEach { variant ->
            val direction = variant.ramps().map { (_, ramp) ->
                luminance(ramp.anchor.fill) - luminance(ramp.minor.fill)
            }
            assertTrue(
                direction.all { it > 0 } || direction.all { it < 0 },
                "${variant.name}: сімейства ведуть сходинку яскравості в різні боки — $direction",
            )
            variant.ramps().forEach { (family, ramp) ->
                val minor = luminance(ramp.minor.fill)
                val primary = luminance(ramp.primary.fill)
                val anchor = luminance(ramp.anchor.fill)
                assertTrue(
                    (primary - minor) * (anchor - primary) > 0,
                    "${variant.name}/$family: ранги не утворюють монотонну сходинку",
                )
                val spread = max(minor, anchor) / min(minor, anchor)
                assertTrue(
                    spread >= 1.9,
                    "${variant.name}/$family: розкид яскравості лише ${spread}x, група не читається",
                )
            }
        }
    }

    @Test
    fun familiesStayApartAtTheSameRank() {
        variants.forEach { variant ->
            BoardCellRank.entries.forEach { rank ->
                val ramps = variant.ramps()
                ramps.forEachIndexed { i, (nameA, rampA) ->
                    ramps.drop(i + 1).forEach { (nameB, rampB) ->
                        val distance = channelDistance(rampA[rank].fill, rampB[rank].fill)
                        assertTrue(
                            distance >= 0.15,
                            "${variant.name}/$rank: $nameA і $nameB надто схожі ($distance)",
                        )
                    }
                }
            }
        }
    }

    private fun channelDistance(a: Color, b: Color): Float =
        max(max(abs(a.red - b.red), abs(a.green - b.green)), abs(a.blue - b.blue))

    private fun luminance(color: Color): Double {
        fun channel(value: Float): Double {
            val c = value.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }
}
