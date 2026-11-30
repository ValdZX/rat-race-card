package ua.vald_zx.game.rat.race.card.screen.design

import ua.vald_zx.game.rat.race.card.screen.board.LocalBoardPlayers
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.bottomSheet.BottomSheetNavigator
import kotlinx.datetime.LocalDateTime
import ua.vald_zx.game.rat.race.card.components.preview.InitPreviewWithVm
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import ua.vald_zx.game.rat.race.card.screen.board.calculateBoardLayout
import ua.vald_zx.game.rat.race.card.shared.Board
import ua.vald_zx.game.rat.race.card.shared.Player
import ua.vald_zx.game.rat.race.card.shared.PlayerAttributes
import ua.vald_zx.game.rat.race.card.shared.PlayerLocation
import ua.vald_zx.game.rat.race.card.shared.moveTo
import ua.vald_zx.game.rat.race.card.theme.AppTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class, androidx.compose.material.ExperimentalMaterialApi::class)
class DesignTokenFloatTest {

    private val players = MutableStateFlow(emptyList<Player>())

    private val board = DpSize(960.dp, 700.dp)

    private companion object {
        const val NEIGHBOUR_COLOR = 0xFFAA3355
    }

    @AfterTest
    fun reset() {
        players.value = emptyList()
    }

    @Test
    fun tokenFloatsAsideAndStaysClickable() = runComposeUiTest {
        val layout = showBoard()
        val place = hoveredPlace(layout)
        waitForIdle()
        val before = tokenBounds()

        val hoverPoint = Offset(
            x = (board.width - layout.innerRoute.size.width).value / 2 +
                    place.place.offset.x.value + 4f,
            y = (board.height - layout.innerRoute.size.height).value / 2 +
                    place.place.offset.y.value + place.place.size.height.value / 2,
        )
        onNodeWithTag("board").performMouseInput { moveTo(hoverPoint) }
        waitForIdle()
        val after = tokenBounds()

        capture()
        assertTrue(after != before, "фішка не відпливла з розкритої клітинки")
        assertTrue(after.top >= 0.dp && after.bottom <= board.height, "фішка виїхала за дошку")

        val token = Offset(
            x = (after.left + after.right).value / 2,
            y = (after.top + after.bottom).value / 2,
        )
        onNodeWithTag("board").performMouseInput { moveTo(token) }
        waitForIdle()
        onNodeWithText("Bankruptcy", useUnmergedTree = true).assertExists()
        assertEquals(after, tokenBounds(), "фішка поїхала з-під вказівника")
    }

    private fun ComposeUiTest.showBoard() =
        calculateBoardLayout(board, isVertical = false)!!.also { layout ->
            val standsOn = layout.innerRoute.places.first { it.place.type.name == "Bankruptcy" }
            players.value = listOf(
                Player(
                    id = "2",
                    boardId = "b",
                    attrs = PlayerAttributes(0xFF3355AA, 0),
                    location = PlayerLocation(position = standsOn.index, trackId = layout.innerRoute.trackId),
                )
            )
            setContent {
                InitPreviewWithVm(players) { vm ->
                    BottomSheetNavigator {
                        val focus = rememberCellFocus()
                        Box(
                            Modifier.size(board)
                                .background(Design.scaffold.background)
                                .cellFocusTracking(listOf(layout.innerRoute), focus)
                                .testTag("board")
                        ) {
                            DesignTrackForTest(layout.innerRoute, CellSurface.Tile, focus) {
                                DesignPlayerTokens(vm = vm, layout = layout.innerRoute, focus = focus, bubble = rememberTokenBubbleState())
                            }
                        }
                    }
                }
            }
            waitForIdle()
        }

    private fun hoveredPlace(layout: ua.vald_zx.game.rat.race.card.screen.board.BoardLayout) =
        layout.innerRoute.places.first {
            it.index == moveTo(
                layout.innerRoute.places.first { p -> p.place.type.name == "Bankruptcy" }.index,
                layout.innerRoute.cellCount,
                layout.innerRoute.route.offset,
            )
        }

    @Test
    fun neighbourTokenDoesNotCoverTheLabel() = runComposeUiTest {
        val layout = calculateBoardLayout(board, isVertical = false)!!
        val target = layout.innerRoute.places.first { it.place.type.name == "Bankruptcy" }
        val neighbour = layout.innerRoute.places.first { it.index == target.index + 1 }
        players.value = listOf(neighbour.index).map { position ->
            Player(
                id = "3",
                boardId = "b",
                attrs = PlayerAttributes(NEIGHBOUR_COLOR, 0),
                location = PlayerLocation(position = position, trackId = layout.innerRoute.trackId),
            )
        }
        setContent {
            InitPreviewWithVm(players) { vm ->
                BottomSheetNavigator {
                    val focus = rememberCellFocus()
                    Box(
                        Modifier.size(board)
                            .background(Design.scaffold.background)
                            .cellFocusTracking(listOf(layout.innerRoute), focus)
                            .testTag("board")
                    ) {
                        DesignTrackForTest(layout.innerRoute, CellSurface.Tile, focus) {
                            DesignPlayerTokens(vm = vm, layout = layout.innerRoute, focus = focus, bubble = rememberTokenBubbleState())
                        }
                    }
                }
            }
        }
        waitForIdle()
        val tokenHome = tokenBounds("3")

        val shown = layout.innerRoute.places.first {
            it.index == moveTo(target.index, layout.innerRoute.cellCount, layout.innerRoute.route.offset)
        }
        onNodeWithTag("board").performMouseInput {
            moveTo(
                Offset(
                    x = (board.width - layout.innerRoute.size.width).value / 2 + shown.place.offset.x.value + 4f,
                    y = (board.height - layout.innerRoute.size.height).value / 2 +
                            shown.place.offset.y.value + shown.place.size.height.value / 2,
                )
            )
        }
        waitForIdle()

        assertTrue(
            tokenBounds("3") != tokenHome,
            "сусідня фішка лишилась на місці й накриває підпис",
        )
    }

    @Test
    fun tokenOnAVerticalStripClearsTheOpenedCell() = runComposeUiTest {
        val layout = calculateBoardLayout(board, isVertical = false)!!
        val route = layout.innerRoute
        val standsOn = route.places.first {
            !it.place.location.side.isHorizontal && it.place.type.name == "Shopping"
        }
        players.value = listOf(
            Player(
                id = "5",
                boardId = "b",
                attrs = PlayerAttributes(NEIGHBOUR_COLOR, 0),
                location = PlayerLocation(position = standsOn.index, trackId = route.trackId),
            )
        )
        setContent {
            InitPreviewWithVm(players) { vm ->
                BottomSheetNavigator {
                    val focus = rememberCellFocus()
                    Box(
                        Modifier.size(board)
                            .background(Design.scaffold.background)
                            .cellFocusTracking(listOf(route), focus)
                            .testTag("board")
                    ) {
                        DesignTrackForTest(route, CellSurface.Tile, focus) {
                            DesignPlayerTokens(
                                vm = vm,
                                layout = route,
                                focus = focus,
                                bubble = rememberTokenBubbleState(),
                            )
                        }
                    }
                }
            }
        }
        waitForIdle()

        val shown = route.places.first {
            it.index == moveTo(standsOn.index, route.cellCount, route.route.offset)
        }
        onNodeWithTag("board").performMouseInput {
            moveTo(
                Offset(
                    x = (board.width - route.size.width).value / 2 +
                            shown.place.offset.x.value + shown.place.size.width.value / 2,
                    y = (board.height - route.size.height).value / 2 +
                            shown.place.offset.y.value + shown.place.size.height.value / 2,
                )
            )
        }
        mainClock.advanceTimeBy(600)
        waitForIdle()

        val label = onNodeWithText("Shopping", useUnmergedTree = true).getBoundsInRoot()
        val token = tokenBounds("5")
        assertTrue(
            token.left >= label.right || token.right <= label.left ||
                    token.top >= label.bottom || token.bottom <= label.top,
            "фішка $token накрила підпис розкритої клітинки $label",
        )
    }

    @Test
    fun tokenOnTheOuterTrackMovesInsidePastTheOpenedCell() = runComposeUiTest {
        val layout = calculateBoardLayout(board, isVertical = false)!!
        val route = layout.outerRoute
        val standsOn = route.places.first { it.place.type.name == "Bankruptcy" }
        val player = Player(
            id = "6",
            boardId = "b",
            attrs = PlayerAttributes(NEIGHBOUR_COLOR, 0),
            location = PlayerLocation(position = standsOn.index, trackId = route.trackId),
        )
        players.value = listOf(player)
        val vm = BoardViewModel(
            board = Board(
                id = "b",
                name = "b",
                loanLimit = 10_000,
                businessLimit = 10,
                createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
                cards = emptyMap(),
                playerIds = setOf(player.id),
                activePlayerId = player.id,
            ),
            player = player,
            serviceProvider = { error("офлайн-тест") },
        )
        setContent {
            // Tokens are drawn from the roster local, so without it the board comes up empty.
            CompositionLocalProvider(LocalBoardPlayers provides players) {
            AppTheme(forceDark = true) {
                BottomSheetNavigator {
                    val focus = rememberCellFocus()
                    Box(
                        Modifier.size(board)
                            .background(Design.scaffold.background)
                            .cellFocusTracking(layout.routes, focus)
                            .testTag("board")
                    ) {
                        DesignTrackForTest(route, CellSurface.Tile, focus) {
                            DesignPlayerTokens(
                                vm = vm,
                                layout = route,
                                focus = focus,
                                bubble = rememberTokenBubbleState(),
                            )
                        }
                        DesignTrackForTest(layout.innerRoute, CellSurface.Engraved, focus)
                    }
                }
            }
            }
        }
        waitForIdle()

        val shown = route.places.first {
            it.index == moveTo(standsOn.index, route.cellCount, route.route.offset)
        }
        onNodeWithTag("board").performMouseInput {
            moveTo(
                Offset(
                    x = (board.width - route.size.width).value / 2 +
                            shown.place.offset.x.value + shown.place.size.width.value / 2,
                    y = (board.height - route.size.height).value / 2 +
                            shown.place.offset.y.value + shown.place.size.height.value / 2,
                )
            )
        }
        mainClock.advanceTimeBy(600)
        waitForIdle()
        capture("build/design-token-outer-float.png")

        val localCell = cellBounds(route, shown.place, expandedCellBox(route))
        val routeLeft = (board.width - route.size.width) / 2
        val routeTop = (board.height - route.size.height) / 2
        val openedCell = DpRect(
            left = routeLeft + localCell.left,
            top = routeTop + localCell.top,
            right = routeLeft + localCell.right,
            bottom = routeTop + localCell.bottom,
        )
        val token = tokenBounds("6")
        assertTrue(
            token.right <= openedCell.left || token.left >= openedCell.right ||
                    token.bottom <= openedCell.top || token.top >= openedCell.bottom,
            "фішка $token лишилася під розгорнутою клітинкою $openedCell",
        )
    }

    @Test
    fun everyTokenClearsTheExpandedCell() {
        val layout = calculateBoardLayout(board, isVertical = false)!!
        listOf(layout.outerRoute, layout.innerRoute).forEach { route ->
            val centreX = route.size.width / 2
            val centreY = route.size.height / 2
            route.places.forEach { (index, place) ->
                val expanded = cellBounds(route, place, expandedCellBox(route))
                val target = expandedTokenOffset(route, place, 0, 1, expandedCellBox(route))
                val tokenLeft = target.first
                val tokenTop = target.second
                val tokenRight = tokenLeft + route.cellSize.width
                val tokenBottom = tokenTop + route.cellSize.height
                assertTrue(
                    tokenRight <= expanded.left || tokenLeft >= expanded.right ||
                            tokenBottom <= expanded.top || tokenTop >= expanded.bottom,
                    "клітинка $index на ${route.trackId.value}: фішка лишилася під розгорнутою клітинкою",
                )
                val tokenCenterX = tokenLeft + route.cellSize.width / 2
                val tokenCenterY = tokenTop + route.cellSize.height / 2
                if (route.isOutermost) {
                    assertTrue(
                        kotlin.math.abs((tokenCenterX - centreX).value) <
                                kotlin.math.abs((place.offset.x + place.size.width / 2 - centreX).value) ||
                                kotlin.math.abs((tokenCenterY - centreY).value) <
                                kotlin.math.abs((place.offset.y + place.size.height / 2 - centreY).value),
                        "клітинка $index на ${route.trackId.value}: зовнішня фішка не відійшла всередину дошки",
                    )
                }
            }
        }
    }

    @Test
    fun tokensOnOneCellFormOneRow() {
        val layout = calculateBoardLayout(board, isVertical = false)!!
        listOf(layout.outerRoute, layout.innerRoute).forEach { route ->
            route.places.forEach { (placeIndex, place) ->
                val offsets = List(5) { index ->
                    expandedTokenOffset(route, place, index, 5, expandedCellBox(route))
                }
                if (place.location.side.isHorizontal) {
                    assertEquals(1, offsets.map { it.second }.distinct().size)
                    assertTrue(offsets.zipWithNext().all { (first, second) -> first.first < second.first })
                } else {
                    assertEquals(1, offsets.map { it.first }.distinct().size)
                    assertTrue(offsets.zipWithNext().all { (first, second) -> first.second < second.second })
                }
                assertEquals(5, offsets.distinct().size, "клітинка $placeIndex на ${route.trackId.value}")
            }
        }
    }

    @Test
    fun tokensStayPutOnTheInactiveRing() = runComposeUiTest {
        val layout = calculateBoardLayout(board, isVertical = false)!!
        val standsOn = layout.outerRoute.places.first { it.place.type.name == "Bankruptcy" }
        players.value = listOf(
            Player(
                id = "4",
                boardId = "b",
                attrs = PlayerAttributes(NEIGHBOUR_COLOR, 0),
                location = PlayerLocation(position = standsOn.index, trackId = layout.outerRoute.trackId),
            )
        )
        setContent {
            InitPreviewWithVm(players) { vm ->
                BottomSheetNavigator {
                    val focus = rememberCellFocus()
                    Box(
                        Modifier.size(board)
                            .background(Design.scaffold.background)
                            .cellFocusTracking(listOf(layout.outerRoute), focus)
                            .testTag("board")
                    ) {
                        DesignTrackForTest(layout.outerRoute, CellSurface.Engraved, focus) {
                            DesignPlayerTokens(vm = vm, layout = layout.outerRoute, focus = focus, bubble = rememberTokenBubbleState())
                        }
                    }
                }
            }
        }
        waitForIdle()
        val home = tokenBounds("4")

        val shown = layout.outerRoute.places.first {
            it.index == moveTo(standsOn.index, layout.outerRoute.cellCount, layout.outerRoute.route.offset)
        }
        onNodeWithTag("board").performMouseInput {
            moveTo(
                Offset(
                    x = (board.width - layout.outerRoute.size.width).value / 2 +
                            shown.place.offset.x.value + shown.place.size.width.value / 2,
                    y = (board.height - layout.outerRoute.size.height).value / 2 +
                            shown.place.offset.y.value + shown.place.size.height.value / 2,
                )
            )
        }
        mainClock.advanceTimeBy(600)
        waitForIdle()

        assertEquals(home, tokenBounds("4"), "фішка рушила через наведення на неактивне коло")
    }

    @Test
    fun hoveringTheTokenItselfSettlesInsteadOfBlinking() = runComposeUiTest {
        val layout = showBoard()
        waitForIdle()
        val home = tokenBounds()

        val center = Offset(
            x = (home.left + home.right).value / 2,
            y = (home.top + home.bottom).value / 2,
        )
        onNodeWithTag("board").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(600)
        waitForIdle()
        val settled = tokenBounds()

        mainClock.advanceTimeBy(600)
        waitForIdle()

        onNodeWithText("Bankruptcy", useUnmergedTree = true).assertExists()
        assertEquals(settled, tokenBounds(), "фішка й далі стрибає — саме з цього починалось блимання")
    }

    private fun ComposeUiTest.tokenBounds(playerId: String = "2") =
        onNodeWithTag("player-token-$playerId").getBoundsInRoot()

    private fun ComposeUiTest.capture(target: String = "build/design-token-float.png") {
        val image = onNodeWithTag("board").captureToImage().toAwtImage()
        File("build").mkdirs()
        ImageIO.write(image, "png", File(target))
    }
}
