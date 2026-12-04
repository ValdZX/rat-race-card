package ua.vald_zx.game.rat.race.card

import io.github.aakira.napier.Napier
import io.github.xxfast.kstore.KStore
import io.github.xxfast.kstore.storage.storeOf
import kotlinx.browser.window
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import nl.marc_apps.tts.TextToSpeechFactory
import nl.marc_apps.tts.TextToSpeechInstance
import nl.marc_apps.tts.experimental.ExperimentalVoiceApi
import ua.vald_zx.game.rat.race.card.resources.Res

actual val platformContext: Any
    get() = Unit

@Suppress("unused")
actual fun openUrl(url: String?) {
    url?.let { window.open(it) }
}

actual inline fun <reified T : @Serializable Any> getStore(name: String, default: T?): KStore<T> {
    return storeOf(name, format = Json { ignoreUnknownKeys = true }, default = default)
}

actual fun share(data: String?) {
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

actual val noIme: Boolean = true
actual fun vibrateClick() {
}

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """
    (url, playing) => {
        if (!window.__ratRaceAmbient || window.__ratRaceAmbientUrl !== url) {
            if (window.__ratRaceAmbient) {
                window.__ratRaceAmbient.pause();
            }
            const audio = new Audio(url);
            audio.loop = true;
            audio.volume = 0.24;
            window.__ratRaceAmbient = audio;
            window.__ratRaceAmbientUrl = url;
            if (!window.__ratRaceAmbientListeners) {
                window.__ratRaceAmbientListeners = true;
                const resumeOnGesture = () => {
                    if (window.__ratRaceAmbientDesired && window.__ratRaceAmbient && window.__ratRaceAmbient.paused) {
                        window.__ratRaceAmbient.play().catch(() => {});
                    }
                };
                window.addEventListener('pointerdown', resumeOnGesture, { passive: true });
                window.addEventListener('keydown', resumeOnGesture, { passive: true });
            }
        }
        window.__ratRaceAmbientDesired = playing;
        if (playing) {
            window.__ratRaceAmbient.play().catch(() => {});
        } else {
            window.__ratRaceAmbient.pause();
        }
    }
    """
)
private external fun setWebAmbientPlaying(url: String, playing: Boolean)

@OptIn(ExperimentalWasmJsInterop::class)
actual fun setBackgroundMusicPlaying(playing: Boolean, resource: String) {
    runCatching {
        setWebAmbientPlaying(Res.getUri(resource), playing)
    }.onFailure { error ->
        Napier.w("Background music unavailable on WasmJS: ${error.message}")
    }
}
