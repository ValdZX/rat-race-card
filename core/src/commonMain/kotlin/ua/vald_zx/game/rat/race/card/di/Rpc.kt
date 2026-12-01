package ua.vald_zx.game.rat.race.card.di

import io.ktor.client.*
import io.ktor.client.request.*
import kotlinx.rpc.krpc.ktor.client.installKrpc
import kotlinx.rpc.krpc.ktor.client.rpc
import kotlinx.rpc.krpc.ktor.client.rpcConfig
import kotlinx.rpc.krpc.serialization.json.json
import kotlinx.rpc.withService
import kotlinx.coroutines.flow.MutableStateFlow
import org.koin.dsl.module
import ua.vald_zx.game.rat.race.card.shared.RaceRatCardService
import ua.vald_zx.game.rat.race.card.shared.RaceRatService

const val PRODUCTION_API = "wss://p01--rat-race-back--w59yqbqphvz7.code.run/api"
const val LOCALHOST_API = "ws://localhost:8080/api"
const val ANDROID_EMULATOR_API = "ws://10.0.2.2:8080/api"
const val LAN_API = "ws://192.168.0.159:8080/api"

var apiUrl: String = PRODUCTION_API

val coreModule = module {
    single {
        HttpClient {
            installKrpc()
        }
    }
    single { RaceRatConnection(get()) }
    single<RaceRatService> { get<RaceRatConnection>().service() }
    single {
        get<HttpClient>().getRaceRatCardService()
    }
}

class RaceRatConnection(private val client: HttpClient) {
    private val currentService = MutableStateFlow(client.getRaceRatService())

    fun service(): RaceRatService = currentService.value

    fun reconnect(): RaceRatService {
        return client.getRaceRatService().also { currentService.value = it }
    }
}

fun HttpClient.getRaceRatService() = this.rpc {
    url(apiUrl)
    rpcConfig { serialization { json() } }
}.withService<RaceRatService>()

fun HttpClient.getRaceRatCardService() = this.rpc {
    url(apiUrl)
    rpcConfig { serialization { json() } }
}.withService<RaceRatCardService>()
