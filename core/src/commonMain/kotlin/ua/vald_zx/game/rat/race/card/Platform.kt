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
import ua.vald_zx.game.rat.race.card.resources.Res

var lottieDiceAnimations: Map<Int, LottieComposition> = emptyMap()

@Serializable
data class AppDataStorageBean(
    val clientUuid: String,
    val theme: Boolean?,
    val designV2: Boolean = true,
    val sound: Boolean = true,
    val music: Boolean = true,
    val language: String? = null,
    val vividPalette: Boolean = false,
    val autoTakeCard: Boolean = false,
)

val vividPaletteEnabled = mutableStateOf(false)

val autoTakeCardEnabled = mutableStateOf(false)

val soundEnabled = mutableStateOf(false)

val musicEnabled = mutableStateOf(false)

const val AMBIENT_MUSIC_RESOURCE = "files/ambient_lounge.wav"

fun updateMusicEnabled(enabled: Boolean) {
    musicEnabled.value = enabled
    setBackgroundMusicPlaying(enabled)
}

var storageKeyPrefix = ""

val storageFilePrefix: String
    get() = if (storageKeyPrefix.isEmpty()) "" else "${storageKeyPrefix}_"

val appKStore: KStore<AppDataStorageBean>
    get() = getStore("${storageKeyPrefix}_appData.json", AppDataStorageBean("", null))

enum class GameSound(internal val file: String) {
    Coin("coin.mp3"),
    PlaceService("place_service.mp3"),
    PlaceCard("place_card.mp3"),
    PlaceLoss("place_loss.mp3"),
    PlaceAsset("place_asset.mp3"),
    PlaceLife("place_life.mp3"),
    TokenStep("token_step.mp3"),
    DiceRoll("dice_roll.wav"),
    UiTap("ui_tap.wav"),
    TurnStart("turn_start.wav"),
    TradeOffer("trade_offer.wav"),
    Victory("victory.wav"),
    MarketCrash("market_crash.wav"),
    EconomyShift("economy_shift.wav"),
}

@OptIn(ExperimentalBasicSound::class)
private val soundBoard = SoundBoard(platformContext).apply {
    GameSound.entries.forEach { sound ->
        load(SoundByte(name = sound.name, localPath = Res.getUri("files/${sound.file}")))
    }
    try {
        powerUp()
    } catch (e: Exception) {
        Napier.e("sound error", e)
    }
}

@OptIn(ExperimentalBasicSound::class)
fun play(sound: GameSound) {
    if (!soundEnabled.value) return
    try {
        soundBoard.mixer.play(sound.name)
    } catch (e: Exception) {
        Napier.e("sound error", e)
    }
}

fun playCoin() = play(GameSound.Coin)

fun playUiTap() = play(GameSound.UiTap)

expect fun setBackgroundMusicPlaying(playing: Boolean)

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
