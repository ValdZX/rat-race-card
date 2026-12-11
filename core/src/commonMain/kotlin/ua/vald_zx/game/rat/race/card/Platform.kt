package ua.vald_zx.game.rat.race.card

import app.lexilabs.basic.sound.ExperimentalBasicSound
import app.lexilabs.basic.sound.SoundBoard
import app.lexilabs.basic.sound.SoundByte
import app.lexilabs.basic.sound.play
import io.github.aakira.napier.Napier
import io.github.alexzhirkevich.compottie.LottieComposition
import androidx.compose.runtime.mutableStateOf
import io.github.xxfast.kstore.KStore
import kotlinx.serialization.Serializable
import nl.marc_apps.tts.TextToSpeechInstance
import nl.marc_apps.tts.experimental.ExperimentalVoiceApi
import ua.vald_zx.game.rat.race.card.design.DesignPalette
import ua.vald_zx.game.rat.race.card.resources.Res

var lottieDiceAnimations: Map<Int, LottieComposition> = emptyMap()

@Serializable
enum class SoundPack(val id: String) {
    CLASSIC("classic"),
    SOFT("soft"),
    TECH("tech"),
    MODERN("modern"),
    RETRO("retro");

    companion object {
        fun fromId(id: String?): SoundPack = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

@Serializable
data class AppDataStorageBean(
    val clientUuid: String,
    val theme: Boolean?,
    val designV2: Boolean = true,
    val sound: Boolean = true,
    val music: Boolean = true,
    val soundPack: String = SoundPack.CLASSIC.id,
    val designPalette: String = DesignPalette.EMERALD.id,
    val worldStyle: Boolean = true,
    val language: String? = null,
    val vividPalette: Boolean = false,
    val autoTakeCard: Boolean = false,
)

val vividPaletteEnabled = mutableStateOf(false)

val autoTakeCardEnabled = mutableStateOf(false)

val soundEnabled = mutableStateOf(false)

val musicEnabled = mutableStateOf(false)

val currentSoundPack = mutableStateOf(SoundPack.CLASSIC)

val currentDesignPalette = mutableStateOf(DesignPalette.EMERALD)

val worldStyleEnabled = mutableStateOf(true)

val DesignPalette.musicResource: String
    get() = "files/music/$id.wav"

fun updateMusicEnabled(enabled: Boolean) {
    musicEnabled.value = enabled
    setBackgroundMusicPlaying(enabled, currentDesignPalette.value.musicResource)
}

fun updateDesignPalette(palette: DesignPalette) {
    val changed = currentDesignPalette.value != palette
    currentDesignPalette.value = palette
    if (changed && musicEnabled.value) {
        setBackgroundMusicPlaying(true, palette.musicResource)
    }
}

fun updateSoundPack(pack: SoundPack, preview: Boolean = true) {
    currentSoundPack.value = pack
    if (preview) {
        play(GameSound.TurnStart)
    }
}

var storageKeyPrefix = ""

val storageFilePrefix: String
    get() = if (storageKeyPrefix.isEmpty()) "" else "${storageKeyPrefix}_"

val appKStore: KStore<AppDataStorageBean>
    get() = getStore("${storageKeyPrefix}_appData.json", AppDataStorageBean("", null))

enum class GameSound(internal val file: String, internal val packed: Boolean = true) {
    Coin("coin"),
    PlaceService("place_service"),
    PlaceCard("place_card"),
    PlaceLoss("place_loss"),
    PlaceAsset("place_asset"),
    PlaceLife("place_life"),
    TokenStep("token_step"),
    DiceThrow("dice_throw", packed = false),
    DiceHitHard("dice_hit_hard", packed = false),
    DiceHitMedium("dice_hit_medium", packed = false),
    DiceHitSoft("dice_hit_soft", packed = false),
    DiceSettle("dice_settle", packed = false),
    UiTap("ui_tap"),
    TurnStart("turn_start"),
    TradeOffer("trade_offer"),
    Victory("victory"),
    MarketCrash("market_crash"),
    EconomyShift("economy_shift"),
    AuctionGavel("auction_gavel"),
    BidTick("bid_tick"),
    TaxAlert("tax_alert"),
    DreamShimmer("dream_shimmer"),
    ChatPop("chat_pop"),
    RiskWin("risk_win");

    internal fun resourceFor(pack: SoundPack): String =
        if (packed) "files/sfx/${pack.id}/$file.wav" else "files/sfx/$file.wav"
}

@OptIn(ExperimentalBasicSound::class)
private val soundBoards = mutableMapOf<SoundPack, SoundBoard>()

@OptIn(ExperimentalBasicSound::class)
private fun soundBoardFor(pack: SoundPack): SoundBoard = soundBoards.getOrPut(pack) {
    SoundBoard(platformContext).apply {
        GameSound.entries.forEach { sound ->
            load(SoundByte(name = sound.name, localPath = Res.getUri(sound.resourceFor(pack))))
        }
        try {
            powerUp()
        } catch (e: Exception) {
            Napier.e("sound error", e)
        }
    }
}

@OptIn(ExperimentalBasicSound::class)
fun play(sound: GameSound) {
    if (!soundEnabled.value) return
    try {
        soundBoardFor(currentSoundPack.value).mixer.play(sound.name)
    } catch (e: Exception) {
        Napier.e("sound error", e)
    }
}

fun playCoin() = play(GameSound.Coin)

fun playUiTap() = play(GameSound.UiTap)

expect fun setBackgroundMusicPlaying(
    playing: Boolean,
    resource: String = currentDesignPalette.value.musicResource,
)

expect val noIme: Boolean
expect val platformContext: Any
expect fun openUrl(url: String?)
expect fun share(data: String?)
expect suspend fun getTts(): TextToSpeechInstance?

@OptIn(ExperimentalVoiceApi::class)
suspend fun ttsIsUkraineSupported(): Boolean {
    val voices = getTts()?.voices
    return voices?.find { it.languageTag == "uk-UA" } != null
}

suspend fun tts(string: String) {
    runCatching {
        getTts()?.say(string)
    }
}

expect fun vibrateClick()
