package ua.vald_zx.game.rat.race.card.shared

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.jvm.JvmInline

@JvmInline
@Serializable
value class CellTypeId(val value: String) {
    init {
        require(value.matches(TYPE_ID_PATTERN)) { "Invalid cell type: $value" }
    }

    override fun toString(): String = value

    private companion object {
        val TYPE_ID_PATTERN = Regex("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+")
    }
}

@JvmInline
@Serializable
value class TrackId(val value: String) {
    init {
        require(value.matches(TRACK_ID_PATTERN)) { "Invalid track id: $value" }
    }

    override fun toString(): String = value

    private companion object {
        val TRACK_ID_PATTERN = Regex("[a-z][a-z0-9_-]*")
    }
}

object CoreTrackIds {
    val Inner = TrackId("inner")
    val Outer = TrackId("outer")
}

@Serializable
data class CellInstance(
    val id: String,
    val type: CellTypeId,
    val parameters: JsonObject = JsonObject(emptyMap()),
)

@Serializable
enum class TrackTopology {
    LOOP,
    PATH,
}

@Serializable
data class TrackVisualHint(
    val horizontalCells: Int,
    val verticalCells: Int,
) {
    /**
     * How many slots the ring can seat. The renderer walks the loop as top → left → bottom → right;
     * the three shared corners are counted once, and the fourth seat of the right side is the Start
     * corner itself, so a ring that claims it would draw two cells in one place.
     */
    val slotCapacity: Int
        get() = 2 * horizontalCells + 2 * verticalCells - 7

    /** The slots the renderer turns into corners, in walking order; each seats one big cell. */
    val cornerSlots: List<Int>
        get() = listOf(
            0,
            horizontalCells - 2,
            horizontalCells + verticalCells - 4,
            2 * horizontalCells + verticalCells - 6,
        )

    /** Slots left on each side between one corner and the next, the last one up to the end of the ring. */
    val betweenCorners: List<Int>
        get() = cornerSlots.zipWithNext { earlier, later -> later - earlier - CORNER_SLOTS } +
                (slotCapacity - cornerSlots.last() - CORNER_SLOTS)
}

/** A corner is drawn twice as large, so it seats a big cell and nothing else. */
const val CORNER_SLOTS = 2

val PlaceType.slotCost: Int get() = if (isBig) CORNER_SLOTS else 1

/** A big cell straddles two slots, so the seating a track needs is more than its cell count. */
fun List<CellInstance>.slotDemand(): Int = sumOf { it.toPlaceType().slotCost }

/** The smallest ring close to [aspect] that seats [slots], so any generated composition can be drawn. */
fun ringFor(slots: Int, aspect: Double = DEFAULT_TRACK_ASPECT): TrackVisualHint {
    val required = slots.coerceAtLeast(MIN_RING_SLOTS)
    var vertical = MIN_RING_SIDE
    while (true) {
        // Seating [required] slots needs 2h + 2v - 7 >= required, so the width follows from the height.
        val horizontal = ((required + 7 - 2 * vertical) / 2.0).let { kotlin.math.ceil(it).toInt() }
            .coerceAtLeast(MIN_RING_SIDE)
        val hint = TrackVisualHint(horizontal, vertical)
        if (hint.slotCapacity >= required && horizontal <= vertical * aspect) return hint
        vertical++
    }
}

private const val DEFAULT_TRACK_ASPECT = 1.5
private const val MIN_RING_SIDE = 4
private const val MIN_RING_SLOTS = 8

@Serializable
data class TrackDefinition(
    val id: TrackId,
    val order: Int,
    val topology: TrackTopology = TrackTopology.LOOP,
    val cells: List<CellInstance>,
    val visual: TrackVisualHint,
)

@Serializable
data class TrackTransition(
    val id: String,
    val from: TrackId,
    val to: TrackId,
    val entryCellIndex: Int = 1,
    val conditions: List<ProgressCondition> = emptyList(),
)

@Serializable
sealed interface ProgressCondition {
    @Serializable
    @SerialName("minimumCashFlow")
    data class MinimumCashFlow(val amount: Long) : ProgressCondition

    @Serializable
    @SerialName("minimumBalance")
    data class MinimumBalance(val amount: Long) : ProgressCondition

    @Serializable
    @SerialName("requiresApartment")
    data object RequiresApartment : ProgressCondition

    @Serializable
    @SerialName("requiresCar")
    data object RequiresCar : ProgressCondition

    @Serializable
    @SerialName("requiresPlane")
    data object RequiresPlane : ProgressCondition

    @Serializable
    @SerialName("requiresEstate")
    data object RequiresEstate : ProgressCondition

    @Serializable
    @SerialName("requiresSelectedDream")
    data object RequiresSelectedDream : ProgressCondition
}

@Serializable
data class ObjectiveDefinition(
    val id: String,
    val trackId: TrackId,
    val conditions: List<ProgressCondition>,
)

@Serializable
data class BoardDefinition(
    val id: String,
    val rulesVersion: Int,
    val tracks: List<TrackDefinition>,
)

object CoreCellTypes {
    val Start = CellTypeId("core.start")
    val Salary = CellTypeId("core.salary")
    val Business = CellTypeId("core.business")
    val BigBusiness = CellTypeId("core.big_business")
    val Shopping = CellTypeId("core.shopping")
    val Chance = CellTypeId("core.chance")
    val Expenses = CellTypeId("core.expenses")
    val Store = CellTypeId("core.store")
    val Bankruptcy = CellTypeId("core.bankruptcy")
    val Child = CellTypeId("family.child")
    val Love = CellTypeId("family.love")
    val Rest = CellTypeId("core.rest")
    val Divorce = CellTypeId("family.divorce")
    val Desire = CellTypeId("dreams.desire")
    val Deputy = CellTypeId("corruption.deputy")
    val TaxInspection = CellTypeId("corruption.tax_inspection")
    val Resignation = CellTypeId("core.resignation")

    val all: Set<CellTypeId> = setOf(
        Start,
        Salary,
        Business,
        BigBusiness,
        Shopping,
        Chance,
        Expenses,
        Store,
        Bankruptcy,
        Child,
        Love,
        Rest,
        Divorce,
        Desire,
        Deputy,
        TaxInspection,
        Resignation,
    )
}

fun PlaceType.toCellInstance(id: String): CellInstance = when (this) {
    PlaceType.Start -> CellInstance(id, CoreCellTypes.Start)
    PlaceType.Salary -> CellInstance(id, CoreCellTypes.Salary)
    PlaceType.Business -> CellInstance(id, CoreCellTypes.Business)
    PlaceType.BigBusiness -> CellInstance(id, CoreCellTypes.BigBusiness)
    PlaceType.Shopping -> CellInstance(id, CoreCellTypes.Shopping)
    PlaceType.Chance -> CellInstance(id, CoreCellTypes.Chance)
    PlaceType.Expenses -> CellInstance(id, CoreCellTypes.Expenses)
    PlaceType.Store -> CellInstance(id, CoreCellTypes.Store)
    PlaceType.Bankruptcy -> CellInstance(id, CoreCellTypes.Bankruptcy)
    PlaceType.Child -> CellInstance(id, CoreCellTypes.Child)
    PlaceType.Love -> CellInstance(id, CoreCellTypes.Love)
    PlaceType.Rest -> CellInstance(id, CoreCellTypes.Rest)
    PlaceType.Divorce -> CellInstance(id, CoreCellTypes.Divorce)
    is PlaceType.Desire -> CellInstance(
        id = id,
        type = CoreCellTypes.Desire,
        parameters = JsonObject(mapOf(DREAM_ID_PARAMETER to JsonPrimitive(dreamId))),
    )

    PlaceType.Deputy -> CellInstance(id, CoreCellTypes.Deputy)
    PlaceType.TaxInspection -> CellInstance(id, CoreCellTypes.TaxInspection)
    PlaceType.Resignation -> CellInstance(id, CoreCellTypes.Resignation)
    is PlaceType.Custom -> CellInstance(id, type, parameters)
}

fun CellInstance.toPlaceType(): PlaceType = when (type) {
    CoreCellTypes.Start -> PlaceType.Start
    CoreCellTypes.Salary -> PlaceType.Salary
    CoreCellTypes.Business -> PlaceType.Business
    CoreCellTypes.BigBusiness -> PlaceType.BigBusiness
    CoreCellTypes.Shopping -> PlaceType.Shopping
    CoreCellTypes.Chance -> PlaceType.Chance
    CoreCellTypes.Expenses -> PlaceType.Expenses
    CoreCellTypes.Store -> PlaceType.Store
    CoreCellTypes.Bankruptcy -> PlaceType.Bankruptcy
    CoreCellTypes.Child -> PlaceType.Child
    CoreCellTypes.Love -> PlaceType.Love
    CoreCellTypes.Rest -> PlaceType.Rest
    CoreCellTypes.Divorce -> PlaceType.Divorce
    CoreCellTypes.Desire -> PlaceType.Desire((parameters[DREAM_ID_PARAMETER] as? JsonPrimitive)?.content.orEmpty())
    CoreCellTypes.Deputy -> PlaceType.Deputy
    CoreCellTypes.TaxInspection -> PlaceType.TaxInspection
    CoreCellTypes.Resignation -> PlaceType.Resignation
    else -> PlaceType.Custom(type, parameters)
}

fun BoardLayer.defaultTrackDefinition(): TrackDefinition {
    val visual = when (this) {
        BoardLayer.INNER -> TrackVisualHint(horizontalCells = 28, verticalCells = 18)
        BoardLayer.OUTER -> TrackVisualHint(horizontalCells = 26, verticalCells = 18)
    }
    return TrackDefinition(
        id = trackId,
        order = level,
        cells = places.mapIndexed { index, place -> place.toCellInstance("${name.lowercase()}-$index") },
        visual = visual,
    )
}

val BoardLayer.trackId: TrackId
    get() = when (this) {
        BoardLayer.INNER -> CoreTrackIds.Inner
        BoardLayer.OUTER -> CoreTrackIds.Outer
    }

fun TrackId.legacyLayerOrNull(): BoardLayer? = when (this) {
    CoreTrackIds.Inner -> BoardLayer.INNER
    CoreTrackIds.Outer -> BoardLayer.OUTER
    else -> null
}

const val DREAM_ID_PARAMETER = "dreamId"
