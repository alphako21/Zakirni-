package com.zakirni.app

/**
 * Boundary for a future multilingual assistant service, such as a server-backed
 * OpenAI integration. Keep provider credentials and requests off the Android client.
 * The local app works without credentials.
 */
interface AiAssistant {
    suspend fun understand(message: String, languageTag: String): AssistantIntent
}

sealed interface AssistantIntent {
    data class CreateReminder(val title: String, val dueAt: Long) : AssistantIntent
    data class Reply(val text: String) : AssistantIntent
}
