package com.chat

import io.ktor.serialization.kotlinx.*
import io.ktor.server.application.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import kotlinx.serialization.json.Json
import java.util.*
import kotlin.collections.LinkedHashSet

fun Application.configureSockets() {
    install(WebSockets) {
        contentConverter = KotlinxWebsocketSerializationConverter(Json)
        pingPeriodMillis = 15_000
        timeoutMillis = 15_000
        maxFrameSize = Long.MAX_VALUE
        masking = false
    }

    val connections = Collections.synchronizedSet<DefaultWebSocketServerSession>(LinkedHashSet())

    routing {
        webSocket("/chat") {
            println("Adding user!")
            connections += this
            try {
                for (frame in incoming) {
                    if (frame is Frame.Text) {
                        val message = receiveDeserialized<ChatMessage>()
                        val broadcastList = connections.toList()
                        broadcastList.forEach { session ->
                            session.sendSerialized(message)
                        }
                    }
                }
            } catch (e: Exception) {
                println("Error in websocket: ${e.localizedMessage}")
            } finally {
                println("Removing user!")
                connections -= this
            }
        }
    }
}
