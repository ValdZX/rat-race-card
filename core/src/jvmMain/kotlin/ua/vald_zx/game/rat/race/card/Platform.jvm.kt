package ua.vald_zx.game.rat.race.card

import io.github.aakira.napier.Napier
import io.github.xxfast.kstore.KStore
import io.github.xxfast.kstore.file.storeOf
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import net.harawata.appdirs.AppDirsFactory
import nl.marc_apps.tts.TextToSpeechFactory
import nl.marc_apps.tts.TextToSpeechInstance
import nl.marc_apps.tts.experimental.ExperimentalDesktopTarget
import nl.marc_apps.tts.experimental.ExperimentalVoiceApi
import java.awt.Desktop
import java.io.BufferedInputStream
import java.net.URI
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip
import javax.sound.sampled.FloatControl

actual val platformContext: Any
    get() = Unit

actual fun openUrl(url: String?) {
    val uri = url?.let { URI.create(it) } ?: return
    Desktop.getDesktop().browse(uri)
}

val storageDir: String by lazy {
    AppDirsFactory.getInstance()
        .getUserDataDir("ua.vald_zx.game.rat.race.card", "1.0", "VALD_ZX").apply {
            val path = Path(this)
            with(SystemFileSystem) { if (!exists(path)) createDirectories(path) }
        }
}

actual fun share(data: String?) {
}

private var tts: TextToSpeechInstance? = null

@OptIn(ExperimentalVoiceApi::class, ExperimentalDesktopTarget::class)
actual suspend fun getTts(): TextToSpeechInstance? {
    if (tts != null) return tts
    TextToSpeechFactory().create()
        .onSuccess { newTts ->
            newTts.voices.find { it.language == "Ukrainian" }?.let { newTts.currentVoice = it }
            tts = newTts
        }.onFailure {
            Napier.e("tts failed", it)
        }
    return tts
}

actual inline fun <reified T : @Serializable Any> getStore(name: String, default: T?): KStore<T> {
    return storeOf(file = Path("$storageDir/$name"), json = Json { ignoreUnknownKeys = true }, default = default)
}

actual val noIme: Boolean = false
actual fun vibrateClick() {
}

private var ambientClip: Clip? = null
private var ambientResource: String? = null

actual fun setBackgroundMusicPlaying(playing: Boolean, resource: String) {
    runCatching {
        if (!playing) {
            ambientClip?.stop()
            return
        }
        val existing = ambientClip
        if (existing != null && existing.isOpen && ambientResource == resource) {
            if (!existing.isRunning) existing.loop(Clip.LOOP_CONTINUOUSLY)
            return
        }
        existing?.stop()
        existing?.close()
        ambientClip = null
        val path = "composeResources/ua.vald_zx.game.rat.race.card.resources/$resource"
        val stream = Thread.currentThread().contextClassLoader.getResourceAsStream(path) ?: return
        val audioInput = AudioSystem.getAudioInputStream(BufferedInputStream(stream))
        val clip = AudioSystem.getClip()
        clip.open(audioInput)
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            val gain = clip.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
            gain.value = (-12f).coerceIn(gain.minimum, gain.maximum)
        }
        clip.loop(Clip.LOOP_CONTINUOUSLY)
        ambientClip = clip
        ambientResource = resource
    }.onFailure { error ->
        Napier.w("Background music unavailable on JVM: ${error.message}")
    }
}
