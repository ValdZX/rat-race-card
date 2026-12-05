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
enum class SoundPack(val id: String, val ambientResource: String) {
    CLASSIC("classic", "files/ambient_lounge.wav"),
    SOFT("soft", "files/ambient_soft.wav"),
    TECH("tech", "files/ambient_tech.wav"),
    MODERN("modern", "files/ambient_modern.wav"),
    RETRO("retro", "files/ambient_retro.wav");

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

const val AMBIENT_MUSIC_RESOURCE = "files/ambient_lounge.wav"

fun updateMusicEnabled(enabled: Boolean) {
    musicEnabled.value = enabled
    setBackgroundMusicPlaying(enabled, currentSoundPack.value.ambientResource)
}

fun updateSoundPack(pack: SoundPack, preview: Boolean = true) {
    val changed = currentSoundPack.value != pack
    currentSoundPack.value = pack
    if (changed && musicEnabled.value) {
        setBackgroundMusicPlaying(true, pack.ambientResource)
    }
    if (preview) {
        play(GameSound.TurnStart)
    }
}

var storageKeyPrefix = ""

val storageFilePrefix: String
    get() = if (storageKeyPrefix.isEmpty()) "" else "${storageKeyPrefix}_"

val appKStore: KStore<AppDataStorageBean>
    get() = getStore("${storageKeyPrefix}_appData.json", AppDataStorageBean("", null))

enum class GameSound(internal val file: String, internal val packFile: String? = null) {
    Coin("coin.mp3", "coin.wav"),
    PlaceService("place_service.mp3"),
    PlaceCard("place_card.mp3"),
    PlaceLoss("place_loss.mp3"),
    PlaceAsset("place_asset.mp3"),
    PlaceLife("place_life.mp3"),
    TokenStep("token_step.mp3", "token_step.wav"),
    DiceRoll("dice_roll.wav"),
    UiTap("ui_tap.wav", "ui_tap.wav"),
    TurnStart("turn_start.wav", "turn_start.wav"),
    TradeOffer("trade_offer.wav", "trade_offer.wav"),
    Victory("victory.wav", "victory.wav"),
    MarketCrash("market_crash.wav", "market_crash.wav"),
    EconomyShift("economy_shift.wav", "economy_shift.wav"),
    AuctionGavel("auction_gavel.wav", "auction_gavel.wav"),
    BidTick("bid_tick.wav", "bid_tick.wav"),
    TaxAlert("tax_alert.wav", "tax_alert.wav"),
    DreamShimmer("dream_shimmer.wav", "dream_shimmer.wav"),
    ChatPop("chat_pop.wav", "chat_pop.wav"),
    RiskWin("risk_win.wav", "risk_win.wav");

    internal fun resourceFor(pack: SoundPack): String =
        if (pack != SoundPack.CLASSIC && packFile != null) {
            "files/packs/${pack.id}/$packFile"
        } else {
            "files/$file"
        }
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
    resource: String = currentSoundPack.value.ambientResource,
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
