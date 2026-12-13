package ua.vald_zx.game.rat.race.server.generation

import ua.vald_zx.game.rat.race.card.shared.EconomyDials
import ua.vald_zx.game.rat.race.card.shared.GameDifficulty
import ua.vald_zx.game.rat.race.card.shared.GeneratedAnchor
import ua.vald_zx.game.rat.race.card.shared.GeneratedBalance
import ua.vald_zx.game.rat.race.card.shared.GeneratedChanceWeights
import ua.vald_zx.game.rat.race.card.shared.GeneratedEventWeights
import ua.vald_zx.game.rat.race.card.shared.ShopType
import ua.vald_zx.game.rat.race.card.shared.shopTiers
import kotlin.math.roundToInt
import kotlin.math.roundToLong

internal fun GeneratedAnchor.toBalance(
    difficulty: GameDifficulty = GameDifficulty.STANDARD,
): GeneratedBalance = EconomyFormula(this, difficulty.profile()).build()

private class EconomyFormula(
    private val anchor: GeneratedAnchor,
    private val difficulty: DifficultyProfile,
) {

    private val unit: Long = anchor.salaries.median().coerceAtLeast(1)
    private val dials = anchor.dials

    fun build(): GeneratedBalance {
        val small = tier(SMALL_FLOOR, SMALL_CEILING, TIER_STEPS)
        val medium = tier(MEDIUM_FLOOR, MEDIUM_CEILING, TIER_STEPS)
        val big = tier(victoryBalanceUnits * BIG_FLOOR_PER_GOAL, victoryBalanceUnits * BIG_CEILING_PER_GOAL, TIER_STEPS)
        val bigReturns = returnBand(BIG_PAYBACK)
        val corruptLandUnits = flatLadder(CORRUPT_LAND_UNIT_FLOOR, CORRUPT_LAND_UNIT_CEILING, 4)
        val shareFloor = units(SHARE_PRICE_FLOOR).coerceAtLeast(MIN_SHARE_PRICE)
        val shareCeiling = units(SHARE_PRICE_CEILING).coerceAtLeast(shareFloor * 4)
        val severity = crashSeverity()
        val sectorDrop = distinctLinearLadder(
            lowest = severity.between(CRASH_FLOOR_MILD, CRASH_FLOOR_SEVERE),
            highest = severity.between(CRASH_CEILING_MILD, CRASH_CEILING_SEVERE),
            steps = CRASH_DROP_STEPS,
        )

        return GeneratedBalance(
            anchor = anchor,
            salaries = anchor.salaries,
            currency = anchor.currency,
            shares = anchor.shares,

            rentPercentages = livingPercentages(RENT_SHARE),
            foodPercentages = livingPercentages(FOOD_SHARE),
            transportPercentages = livingPercentages(TRANSPORT_SHARE),
            clothPercentages = livingPercentages(CLOTH_SHARE),
            phonePercentages = livingPercentages(PHONE_SHARE),

            smallBusinessPrices = small,
            smallBusinessReturnPercentages = returnBand(SMALL_PAYBACK),
            mediumBusinessPrices = medium,
            mediumBusinessReturnPercentages = returnBand(MEDIUM_PAYBACK),
            bigBusinessPrices = big,
            bigBusinessReturnPercentages = bigReturns,

            shoppingPrices = shoppingPrices(),
            shopWeights = SHOP_WEIGHTS,

            expensePrices = ladder(EXPENSE_FLOOR, EXPENSE_CEILING * difficulty.expenses, 6),
            randomJobProfits = ladder(RANDOM_JOB_FLOOR, RANDOM_JOB_CEILING, 5),

            estatePrices = flatLadder(ESTATE_FLOOR, ESTATE_CEILING, 4),
            estateSalePercentages = distinctLinearLadder(ESTATE_SALE_FLOOR, ESTATE_SALE_CEILING, 4),

            sharePrices = distinctGeometricLadder(shareFloor, shareCeiling, 6),
            forcedShareSalePrices = distinctGeometricLadder(
                lowest = (shareFloor / 4).coerceAtLeast(1),
                highest = shareFloor - 1,
                steps = 3,
            ),
            shareCounts = distinctGeometricLadder(SHARE_COUNT_FLOOR, SHARE_COUNT_CEILING, 5),
            forcedShareSalePercentage = ((15 + 4 * (dials.volatility - EconomyDials.NEUTRAL)) * difficulty.events)
                .roundToInt()
                .coerceIn(5, 40),

            businessExtensionProfits = ladder(EXTENSION_FLOOR, EXTENSION_CEILING, 6),

            landAreas = distinctGeometricLadder(LAND_AREA_FLOOR, LAND_AREA_CEILING, 6),
            landPricePerUnit = flatLadder(LAND_UNIT_FLOOR, LAND_UNIT_CEILING, 4),
            eventLandPricePercentages = distinctLinearLadder(LAND_SALE_FLOOR, LAND_SALE_CEILING, 4),

            corruptBusinessPrices = ladder(
                CORRUPT_BUSINESS_FLOOR * corruptionFactor,
                CORRUPT_BUSINESS_CEILING * corruptionFactor,
                4,
            ),
            corruptBusinessReturnPercentages = corruptReturnBand(bigReturns.max()),
            corruptOneTimeReturnPercentages = distinctLinearLadder(CORRUPT_ONE_TIME_FLOOR, CORRUPT_ONE_TIME_CEILING, 4),
            corruptBusinessSalePercentages = distinctLinearLadder(CORRUPT_SALE_FLOOR, CORRUPT_SALE_CEILING, 4),
            corruptBusinessDeputies = listOf(1, 2, 3),
            corruptLandPricePerUnit = corruptLandUnits,
            corruptLandAreas = distinctGeometricLadder(CORRUPT_LAND_AREA_FLOOR, CORRUPT_LAND_AREA_CEILING, 5),
            corruptLandSalePercentages = corruptLandSaleBand(corruptLandUnits),
            corruptLandDeputies = listOf(2, 3, 4),
            corruptDeputyPercentage = (35 + 8 * (dials.corruption - EconomyDials.NEUTRAL)).coerceIn(1, 99),
            corruptOneTimePercentage = CORRUPT_ONE_TIME_SHARE,

            scamPrices = flatLadder(SCAM_FLOOR, SCAM_CEILING, 3),
            scamPromisedReturnPercentages = distinctLinearLadder(SCAM_RETURN_FLOOR, SCAM_RETURN_CEILING, 3),
            scamSuccessPercentage = (4 + dials.volatility).coerceIn(1, MAX_SCAM_SUCCESS),

            crashSectorDropPercentages = sectorDrop,
            crashMarketDropPercentages = distinctLinearLadder(1, (sectorDrop.min() - 1).coerceAtMost(29), 3),

            depositRate = DEPOSIT_RATE,
            loanRate = (LOAN_RATE_PERCENT + difficulty.loanRateShift - (dials.creditAvailability - EconomyDials.NEUTRAL))
                .coerceIn(1, 50)
                .toLong(),

            babyRecurringCost = living(BABY_COST),
            carRecurringCost = living(CAR_COST),
            apartmentRecurringCost = living(APARTMENT_COST),
            houseRecurringCost = living(HOUSE_COST),
            yachtRecurringCost = living(YACHT_COST),
            planeRecurringCost = living(PLANE_COST),
            animalRecurringCost = living(ANIMAL_COST),
            marriageCost = units(MARRIAGE_COST),
            childBenefit = units(CHILD_BENEFIT),
            deputyCardPrice = units(DEPUTY_PRICE / corruptionFactor),

            taxInspectionBribePercentage = TAX_INSPECTION_BRIBE,
            mediumRiskMultiplier = MEDIUM_RISK_MULTIPLIER,
            highRiskMultiplier = (5 + dials.volatility).toLong(),
            salaryFundRates = SALARY_FUND_RATES,
            fundBaseRate = FUND_BASE_RATE,
            fundStartRate = FUND_START_RATE,
            restTurnCount = REST_TURNS,
            divorceAssetRetentionPercentage = DIVORCE_RETENTION,
            carMovementBonus = CAR_MOVEMENT_BONUS,
            planeMovementBonus = PLANE_MOVEMENT_BONUS,
            transportMovementBonusEnabled = true,

            dreamMinPrice = units(DREAM_FLOOR * difficulty.goals),
            dreamMaxPrice = units(DREAM_CEILING * difficulty.goals),

            chanceWeights = chanceWeights(),
            eventWeights = eventWeights(),

            loanLimit = maxOf(units(LOAN_LIMIT_UNITS * creditFactor * difficulty.credit), small.max()),
            businessLimit = BUSINESS_LIMIT,

            outerCircleMinimumCashFlow = units(OUTER_CASH_FLOW_UNITS * difficulty.goals),
            outerCircleMinimumAccountBalance = units(outerBalanceUnits),
            outerCircleApartmentRequired = true,
            outerCircleCarRequired = true,
            victoryMinimumAccountBalance = units(VICTORY_BALANCE_UNITS * difficulty.goals),
            victoryDreamRequired = true,
            victoryPlaneRequired = true,
            victoryEstateRequired = true,
        )
    }

    /**
     * Everything the outer circle is about scales together: if the exit bar moves, the big businesses that
     * are supposed to carry a player from it and the trophies he buys with them have to move with it.
     */
    private val outerBalanceUnits: Double
        get() = OUTER_BALANCE_UNITS * difficulty.goals

    /** The outer ring's engine is sized by what it has to reach, not by the door it came through. */
    private val victoryBalanceUnits: Double
        get() = VICTORY_BALANCE_UNITS * difficulty.goals

    private val inequalityFactor: Double
        get() = 1 + INEQUALITY_STRETCH * (dials.inequality - EconomyDials.NEUTRAL)

    private val creditFactor: Double
        get() = 1 + CREDIT_STRETCH * (dials.creditAvailability - EconomyDials.MIN)

    private val corruptionFactor: Double
        get() = 1 + CORRUPTION_STRETCH * (dials.corruption - EconomyDials.NEUTRAL)

    private val livingFactor: Double
        get() = 1 + LIVING_STRETCH * (dials.costOfLiving - EconomyDials.NEUTRAL)

    private fun units(multiple: Double): Long =
        (unit * multiple).roundToLong().nice().coerceIn(1, MAX_GENERATED_AMOUNT)

    private fun unitsAtLeast(multiple: Double): Long =
        (unit * multiple).roundToLong().niceUp().coerceIn(1, MAX_GENERATED_AMOUNT)

    private fun living(multiple: Double): Long = units(multiple * livingFactor)

    private fun ladder(floor: Double, ceiling: Double, steps: Int): List<Long> =
        distinctGeometricLadder(units(floor), units(ceiling * inequalityFactor), steps)

    /** Bands whose sale spread is capped cannot be stretched by inequality without breaking arbitrage. */
    private fun flatLadder(floor: Double, ceiling: Double, steps: Int): List<Long> =
        distinctGeometricLadder(units(floor), units(ceiling), steps)

    /** A tier is defined as "so many salaries and up", so its floor is the one bound that rounds upwards. */
    private fun tier(floor: Double, ceiling: Double, steps: Int): List<Long> =
        distinctGeometricLadder(unitsAtLeast(floor), units(ceiling * inequalityFactor), steps)

    /** Profit is the price divided by its payback, so a dearer tier always earns a smaller share of itself. */
    private fun returnBand(payback: Long): List<Long> {
        val centre = 100.0 / (payback * difficulty.payback)
        return distinctLinearLadder(
            lowest = (centre * (1 - RETURN_TILT)).roundToLong().coerceAtLeast(1),
            highest = (centre * (1 + RETURN_TILT)).roundToLong().coerceAtLeast(2),
            steps = 4,
        )
    }

    /**
     * A crash percentage cannot grow past its own cap, so difficulty shifts the band along the volatility
     * scale instead of multiplying it: the harshest mode lands on the severe band, never squeezed into the cap.
     */
    private fun crashSeverity(): Double {
        val volatility = (dials.volatility - EconomyDials.MIN).toDouble() / (EconomyDials.MAX - EconomyDials.MIN)
        return (volatility + (difficulty.events - 1) * CRASH_SEVERITY_SHIFT).coerceIn(0.0, 1.0)
    }

    /** A bribe only tempts while it beats the best honest engine, whatever payback the difficulty asks of it. */
    private fun corruptReturnBand(bestRegularReturn: Long): List<Long> {
        val lowest = maxOf(CORRUPT_RETURN_FLOOR, bestRegularReturn * CORRUPT_RETURN_ADVANTAGE)
        return distinctLinearLadder(lowest, lowest * CORRUPT_RETURN_SPAN, 4)
    }

    /** Even the cheapest sale must double the dearest plot, so the band starts above the rounded price spread. */
    private fun corruptLandSaleBand(pricePerUnit: List<Long>): List<Long> {
        val profitable = ceilingDivision(
            pricePerUnit.max() * 100 * CORRUPT_LAND_SALE_PROFIT,
            pricePerUnit.min(),
        )
        val lowest = maxOf(CORRUPT_LAND_SALE_FLOOR, profitable)
        return distinctLinearLadder(
            lowest = lowest,
            highest = maxOf(CORRUPT_LAND_SALE_CEILING, lowest + CORRUPT_LAND_SALE_WIDTH)
                .coerceAtMost(MAX_CORRUPT_LAND_SALE_PERCENTAGE),
            steps = 4,
        )
    }

    private fun livingPercentages(share: Double): List<Long> {
        val total = (LIVING_TOTAL_PERCENT * livingFactor).coerceIn(MIN_LIVING_PERCENT, MAX_LIVING_PERCENT)
        val centre = total * share
        return distinctLinearLadder(
            lowest = (centre * (1 - LIVING_SPREAD)).roundToLong().coerceAtLeast(1),
            highest = (centre * (1 + LIVING_SPREAD)).roundToLong().coerceAtLeast(2),
            steps = 4,
        )
    }

    private fun shoppingPrices(): Map<ShopType, List<Long>> = shopTiers.associateWith { type ->
        val centre = SHOP_CENTRES.getValue(type) * difficulty.goals
        distinctGeometricLadder(
            lowest = units(centre * (1 - SHOP_SPREAD)),
            highest = units(centre * (1 + SHOP_SPREAD)),
            steps = 4,
        )
    }

    private fun chanceWeights() = GeneratedChanceWeights(
        randomJob = 30,
        estate = 25,
        land = 30,
        shares = 35,
        corruptBusiness = corruptWeight(13),
        corruptLand = corruptWeight(5),
        scam = 8,
        wheelOfFortune = 10,
    )

    private fun eventWeights() = GeneratedEventWeights(
        land = 26,
        estate = 15,
        shares = 45,
        businessExtending = 20,
        reelection = 2,
        announcement = 4,
        corruptBusiness = corruptWeight(13),
        corruptLand = corruptWeight(5),
        marketCrash = (6.0 * (1 + CORRUPTION_STRETCH * (dials.volatility - EconomyDials.NEUTRAL)))
            .roundToLong()
            .toInt()
            .coerceIn(1, 10_000),
    )

    private fun corruptWeight(base: Int): Int =
        (base * corruptionFactor).roundToLong().toInt().coerceIn(1, 10_000)
}

private const val TIER_STEPS = 6

private const val SMALL_FLOOR = 2.0
private const val SMALL_CEILING = 6.0
private const val MEDIUM_FLOOR = 10.0
private const val MEDIUM_CEILING = 16.0
private const val BIG_FLOOR_PER_GOAL = 0.5
private const val BIG_CEILING_PER_GOAL = 2.5

private const val SMALL_PAYBACK = 3L
private const val MEDIUM_PAYBACK = 4L
private const val BIG_PAYBACK = 6L
private const val RETURN_TILT = 0.2

private const val LIVING_TOTAL_PERCENT = 40.0
private const val MIN_LIVING_PERCENT = 22.0
private const val MAX_LIVING_PERCENT = 58.0
private const val LIVING_SPREAD = 0.25
private const val RENT_SHARE = 0.45
private const val FOOD_SHARE = 0.25
private const val TRANSPORT_SHARE = 0.13
private const val CLOTH_SHARE = 0.10
private const val PHONE_SHARE = 0.07

/**
 * What a purchase is worth in salaries. One curve from a pet to a plane would price them all off the pet:
 * a car has to rival a first small business, and the two the outer circle asks for must be felt on the way
 * to its balance of $OUTER_BALANCE_UNITS salaries.
 */
private val SHOP_CENTRES = mapOf(
    ShopType.ANIMAL to 0.3,
    ShopType.AUTO to 3.0,
    ShopType.APARTMENT to 12.0,
    ShopType.HOUSE to 25.0,
    ShopType.YACHT to 45.0,
    ShopType.FLY to 70.0,
)
private const val SHOP_SPREAD = 0.3

private const val EXPENSE_FLOOR = 0.05
private const val EXPENSE_CEILING = 0.8
private const val RANDOM_JOB_FLOOR = 0.5
private const val RANDOM_JOB_CEILING = 5.0
private const val EXTENSION_FLOOR = 0.1
private const val EXTENSION_CEILING = 0.8

private const val ESTATE_FLOOR = 8.0
private const val ESTATE_CEILING = 15.0
private const val ESTATE_SALE_FLOOR = 60L
private const val ESTATE_SALE_CEILING = 145L

private const val LAND_AREA_FLOOR = 5L
private const val LAND_AREA_CEILING = 100L
private const val LAND_UNIT_FLOOR = 0.15
private const val LAND_UNIT_CEILING = 0.21
private const val LAND_SALE_FLOOR = 60L
private const val LAND_SALE_CEILING = 190L

private const val SHARE_PRICE_FLOOR = 0.01
private const val SHARE_PRICE_CEILING = 0.2
private const val MIN_SHARE_PRICE = 8L
private const val SHARE_COUNT_FLOOR = 50L
private const val SHARE_COUNT_CEILING = 600L

private const val CORRUPT_BUSINESS_FLOOR = 30.0
private const val CORRUPT_BUSINESS_CEILING = 120.0
private const val CORRUPT_RETURN_FLOOR = 30L
private const val CORRUPT_RETURN_SPAN = 2L
private const val CRASH_DROP_STEPS = 3
private const val CRASH_SEVERITY_SHIFT = 0.5
private const val CRASH_FLOOR_MILD = MIN_CRASH_DROP
private const val CRASH_FLOOR_SEVERE = 54L
private const val CRASH_CEILING_MILD = 44L
private const val CRASH_CEILING_SEVERE = 76L

private fun Double.between(mild: Long, severe: Long): Long = (mild + (severe - mild) * this).roundToLong()

private fun ceilingDivision(dividend: Long, divisor: Long): Long = (dividend + divisor - 1) / divisor
private const val CORRUPT_ONE_TIME_FLOOR = 300L
private const val CORRUPT_ONE_TIME_CEILING = 900L
private const val CORRUPT_ONE_TIME_SHARE = 30
private const val CORRUPT_SALE_FLOOR = 250L
private const val CORRUPT_SALE_CEILING = 600L
private const val CORRUPT_LAND_UNIT_FLOOR = 0.25
private const val CORRUPT_LAND_UNIT_CEILING = 0.36
private const val CORRUPT_LAND_AREA_FLOOR = 150L
private const val CORRUPT_LAND_AREA_CEILING = 600L
private const val CORRUPT_LAND_SALE_FLOOR = 300L
private const val CORRUPT_LAND_SALE_CEILING = 700L
private const val CORRUPT_LAND_SALE_WIDTH = 300L

private const val SCAM_FLOOR = 0.15
private const val SCAM_CEILING = 2.0
private const val SCAM_RETURN_FLOOR = 150L
private const val SCAM_RETURN_CEILING = 900L

private const val ANIMAL_COST = 0.05
private const val CAR_COST = 0.18
private const val APARTMENT_COST = 0.12
private const val HOUSE_COST = 0.35
private const val YACHT_COST = 0.60
private const val PLANE_COST = 1.20
private const val BABY_COST = 0.15
private const val MARRIAGE_COST = 3.0
private const val CHILD_BENEFIT = 1.0
private const val DEPUTY_PRICE = 8.0

private const val DEPOSIT_RATE = 2L
private const val LOAN_RATE_PERCENT = 4
private const val TAX_INSPECTION_BRIBE = 20L
private const val MEDIUM_RISK_MULTIPLIER = 2L
private val SALARY_FUND_RATES = listOf(24L, 18L, 12L, 6L)
private const val FUND_BASE_RATE = 18L
private const val FUND_START_RATE = 32L
private const val REST_TURNS = 2L
private const val DIVORCE_RETENTION = 50L
private const val CAR_MOVEMENT_BONUS = 1
private const val PLANE_MOVEMENT_BONUS = 2
private const val BUSINESS_LIMIT = 10L

private const val DREAM_FLOOR = 15.0
private const val DREAM_CEILING = 70.0

private const val LOAN_LIMIT_UNITS = 18.0
private const val OUTER_CASH_FLOW_UNITS = 4.0
private const val OUTER_BALANCE_UNITS = 12.0
private const val VICTORY_BALANCE_UNITS = 50.0

private const val INEQUALITY_STRETCH = 0.25
private const val CREDIT_STRETCH = 0.25
private const val CORRUPTION_STRETCH = 0.35
private const val LIVING_STRETCH = 0.15

private val SHOP_WEIGHTS = mapOf(
    ShopType.ANIMAL to 10,
    ShopType.AUTO to 30,
    ShopType.APARTMENT to 25,
    ShopType.HOUSE to 20,
    ShopType.YACHT to 10,
    ShopType.FLY to 5,
)

/** Difficulty rides on top of the era dials: the world decides the flavour, the mode decides the pressure. */
private class DifficultyProfile(
    val payback: Double,
    val expenses: Double,
    val credit: Double,
    val loanRateShift: Int,
    val goals: Double,
    val events: Double,
)

private fun GameDifficulty.profile(): DifficultyProfile = when (this) {
    // Speed comes from a shorter ring and frequent paydays, not from lowering the bar: a cheap exit
    // would drop the player onto the outer circle with an engine too thin to survive there.
    GameDifficulty.FAST -> DifficultyProfile(
        payback = 0.7,
        expenses = 0.7,
        credit = 1.3,
        loanRateShift = -1,
        goals = 1.0,
        events = 0.8,
    )

    GameDifficulty.STANDARD -> DifficultyProfile(
        payback = 1.0,
        expenses = 1.0,
        credit = 1.0,
        loanRateShift = 0,
        goals = 1.0,
        events = 1.0,
    )

    GameDifficulty.HARDCORE -> DifficultyProfile(
        payback = 1.15,
        expenses = 1.4,
        credit = 0.9,
        loanRateShift = 2,
        goals = 1.0,
        events = 1.4,
    )
}
