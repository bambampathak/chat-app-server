package com.chat

import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.concurrent.ConcurrentHashMap

// In-memory storage: userId -> fcmToken
val userTokens = ConcurrentHashMap<String, String>()

fun Application.configureRouting() {
    routing {
        get("/") {
            call.respondText("Server is running! Registered users: ${userTokens.keys().toList()}")
        }

        post("/register-token") {
            try {
                val registration = call.receive<TokenRegistration>()
                if (registration.userId.isBlank() || registration.token.isBlank()) {
                    call.respondText("Invalid data", status = io.ktor.http.HttpStatusCode.BadRequest)
                    return@post
                }
                userTokens[registration.userId] = registration.token
                println("Registered token for user: ${registration.userId}")
                call.respond(mapOf("status" to "success", "userId" to registration.userId))
            } catch (e: Exception) {
                println("Error registering token: ${e.message}")
                call.respondText("Error: ${e.message}", status = io.ktor.http.HttpStatusCode.InternalServerError)
            }
        }

        // Test endpoint to manually trigger a notification
        get("/test-notification/{userId}") {
            val userId = call.parameters["userId"] ?: return@get call.respondText("Missing userId")
            val token = userTokens[userId]
            if (token == null) {
                call.respondText("No token found for user: $userId. Available: ${userTokens.keys().toList()}")
            } else {
                FCMService.sendNotification(token, "Test Title", "This is a test notification from Ktor!")
                call.respondText("Notification attempt sent to $userId")
            }
        }
    }
}
