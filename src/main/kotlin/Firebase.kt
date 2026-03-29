package com.chat

import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.*
import com.google.auth.oauth2.GoogleCredentials
import io.ktor.server.application.*
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream

fun Application.configureFirebase() {
    val serviceAccountJson = System.getenv("FIREBASE_SERVICE_ACCOUNT_JSON")
    val localFile = File("firebase-service-account.json")

    try {
        val credentials = when {
            serviceAccountJson != null -> {
                log.info("Initializing Firebase using environment variable")
                GoogleCredentials.fromStream(ByteArrayInputStream(serviceAccountJson.toByteArray()))
            }
            localFile.exists() -> {
                log.info("Initializing Firebase using local file: ${localFile.absolutePath}")
                GoogleCredentials.fromStream(FileInputStream(localFile))
            }
            else -> {
                log.warn("Firebase credentials NOT FOUND (no env var or local file). Notifications will not work.")
                return
            }
        }

        val options = FirebaseOptions.builder()
            .setCredentials(credentials)
            .build()

        if (FirebaseApp.getApps().isEmpty()) {
            FirebaseApp.initializeApp(options)
            log.info("Firebase Admin SDK initialized successfully.")
        }
    } catch (e: Exception) {
        log.error("Failed to initialize Firebase: ${e.message}")
        e.printStackTrace()
    }
}

object FCMService {
    fun sendNotification(token: String, title: String, body: String) {
        if (FirebaseApp.getApps().isEmpty()) {
            println("FCM Error: Firebase not initialized. Cannot send notification.")
            return
        }

        try {
            val message = Message.builder()
                .setToken(token)
                .setNotification(
                    Notification.builder()
                        .setTitle(title)
                        .setBody(body)
                        .build()
                )
                .setAndroidConfig(
                    AndroidConfig.builder()
                        .setPriority(AndroidConfig.Priority.HIGH)
                        .setNotification(
                            AndroidNotification.builder()
                                .setSound("default")
                                .setClickAction("OPEN_CHAT_ACTIVITY")
                                .build()
                        )
                        .build()
                )
                // Add data payload for background handling
                .putData("sender", title)
                .putData("message", body)
                .build()
            
            val response = FirebaseMessaging.getInstance().send(message)
            println("Successfully sent FCM message: $response")
        } catch (e: Exception) {
            println("FCM ERROR for token $token: ${e.message}")
        }
    }
}
