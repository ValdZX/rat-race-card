package ua.vald_zx.game.rat.race.card

import app.lexilabs.basic.haptic.DependsOnAndroidVibratePermission
import app.lexilabs.basic.haptic.Haptic
import io.github.aakira.napier.Napier
import io.github.xxfast.kstore.KStore
import io.github.xxfast.kstore.file.storeOf
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.io.files.Path
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import nl.marc_apps.tts.TextToSpeechFactory
import nl.marc_apps.tts.TextToSpeechInstance
import nl.marc_apps.tts.experimental.ExperimentalVoiceApi
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import ua.vald_zx.game.rat.race.card.resources.Res

actual val platformContext: Any
    get() = Unit

@Suppress("unused")
actual fun openUrl(url: String?) {
    val nsUrl = url?.let { NSURL.URLWithString(it) } ?: return
    UIApplication.sharedApplication.openURL(nsUrl)
}

val fileManager: NSFileManager = NSFileManager.defaultManager

@OptIn(ExperimentalForeignApi::class)
val documentsUrl: NSURL = fileManager.URLForDirectory(
    directory = NSDocumentDirectory,
    appropriateForURL = null,
    create = false,
    inDomain = NSUserDomainMask,
    error = null
)!!

actual inline fun <reified T : @Serializable Any> getStore(name: String, default: T?): KStore<T> {
    val files = Path(documentsUrl.path.orEmpty())
    return storeOf(file = Path(files, name), json = Json { ignoreUnknownKeys = true }, default = default)
}

actual fun share(data: String?) {
    val activityItems = listOf(data)
    val activityViewController = UIActivityViewController(activityItems, null)

    val application = UIApplication.sharedApplication
    application.keyWindow?.rootViewController?.presentViewController(
        activityViewController,
        animated = true,
        completion = null
    )
}

private var tts: TextToSpeechInstance? = null

@OptIn(ExperimentalVoiceApi::class)
actual suspend fun getTts(): TextToSpeechInstance? {
    if (tts != null) return tts
    TextToSpeechFactory().create()
        .onSuccess { newTts ->
            newTts.voices.find { it.languageTag == "uk-UA" }?.let { newTts.currentVoice = it }
            tts = newTts
        }.onFailure {
            Napier.e("tts failed", it)
        }
    return tts
}

actual val noIme: Boolean = false

@OptIn(DependsOnAndroidVibratePermission::class)
val haptic by lazy {
    Haptic(platformContext)
}

actual fun vibrateClick() {
    @OptIn(DependsOnAndroidVibratePermission::class)
    haptic.vibrate(Haptic.DEFAULTS.CLICK)
}

private var ambientAudioPlayer: AVAudioPlayer? = null
private var ambientResource: String? = null

@OptIn(ExperimentalForeignApi::class)
actual fun setBackgroundMusicPlaying(playing: Boolean, resource: String) {
    runCatching {
        if (!playing) {
            ambientAudioPlayer?.pause()
            return
        }
        val existing = ambientAudioPlayer
        if (existing != null && ambientResource == resource) {
            if (!existing.playing) existing.play()
            return
        }
        existing?.stop()
        ambientAudioPlayer = null
        val url = NSURL.URLWithString(Res.getUri(resource)) ?: return
        val player = AVAudioPlayer(contentsOfURL = url, error = null)
        player.numberOfLoops = -1
        player.volume = 0.24f
        player.prepareToPlay()
        player.play()
        ambientAudioPlayer = player
        ambientResource = resource
    }.onFailure { error ->
        Napier.w("Background music unavailable on iOS: ${error.message}")
    }
}
