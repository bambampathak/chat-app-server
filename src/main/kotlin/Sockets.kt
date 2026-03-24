package com.chat

import io.ktor.server.application.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import java.util.*

fun Application.configureSockets() {

    install(WebSockets)

    val connections = Collections.synchronizedSet<DefaultWebSocketServerSession?>(LinkedHashSet())

    routing {

        webSocket("/chat") {

            connections += this

            try {

                for (frame in incoming) {

                    if (frame is Frame.Text) {

                        val message = frame.readText()

                        connections.forEach {
                            it?.send(Frame.Text(message))
                        }
                    }
                }

            } finally {

                connections -= this

            }
        }
    }
}