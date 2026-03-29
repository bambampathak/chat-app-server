package com.chat

import io.ktor.serialization.kotlinx.*
import io.ktor.server.application.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

// Map of userId to their active WebSocket session
val activeSessions = ConcurrentHashMap<String, DefaultWebSocketServerSession>()

fun Application.configureSockets() {
    install(WebSockets) {
        contentConverter = KotlinxWebsocketSerializationConverter(Json)
        pingPeriodMillis = 15_000
        timeoutMillis = 15_000
        maxFrameSize = Long.MAX_VALUE
        masking = false
    }

    routing {
        webSocket("/chat") {
            val userId = call.parameters["userId"] ?: "anonymous"
            println("WebSocket connected: $userId")
            activeSessions[userId] = this
            
            try {
                for (frame in incoming) {
                    if (frame is Frame.Text) {
                        val message = receiveDeserialized<ChatMessage>()
                        println("Received message from ${message.sender}: ${message.text}")
                        
                        // Broadcast to all active users
                        activeSessions.forEach { (id, session) ->
                            try {
                                session.sendSerialized(message)
                            } catch (e: Exception) {
                                println("Error sending WebSocket message to $id: ${e.message}")
                                activeSessions.remove(id)
                            }
                        }

                        // Send push notifications to offline users
                        val offlineUsers = userTokens.filter { (id, _) -> !activeSessions.containsKey(id) }
                        println("Sending notifications to ${offlineUsers.size} offline users")
                        
                        offlineUsers.forEach { (id, token) ->
                            // Don't notify the sender if they somehow appear offline or use a different ID
                            if (id != message.sender) { 
                                FCMService.sendNotification(
                                    token = token,
                                    title = "New message from ${message.sender}",
                                    body = message.text
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                println("WebSocket error for $userId: ${e.localizedMessage}")
            } finally {
                println("WebSocket disconnected: $userId")
                activeSessions.remove(userId)
            }
        }
    }
}
