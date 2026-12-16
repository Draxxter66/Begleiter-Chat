package com.begleiter.chat.core.usecase

import com.begleiter.chat.core.database.entity.MessageEntity
import com.begleiter.chat.core.database.entity.TagEntity
import com.begleiter.chat.core.repository.AIRepository
import com.begleiter.chat.core.repository.MessageRepository
import com.begleiter.chat.core.repository.TagRepository
import com.begleiter.chat.core.model.TagSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Auto-Tagging UseCase: Analysiert eine Nachricht mit der KI und schlägt Tags vor.
 * Wird nach dem Speichern einer neuen Nachricht aufgerufen (z. B. im MessageRepository oder ViewModel).
 */
@Singleton
class AutoTagMessageUseCase @Inject constructor(
    private val aiRepository: AIRepository,
    private val tagRepository: TagRepository,
    private val messageRepository: MessageRepository
) {

    /**
     * Analysiert eine Nachricht und schlägt Tags vor.
     * Gibt die erstellten/gefundenen Tags zurück.
     */
    suspend fun tagMessage(message: MessageEntity): List<TagEntity> {
        val prompt = """
            Analysiere diese Nachricht und schlage 3-5 passende Tags vor.
            Nutze hierarchische Notation: kategorie/unterkategorie
            Beispiele: arbeit/projekt-alpha, privat/gesundheit, lernen/kotlin, hobby/lesen
            
            Antworte NUR mit einem JSON-Array von Strings, ohne weitere Erklärungen.
            
            Nachricht: "${message.content}"
            Rolle: ${message.role.name.lowercase()}
        """.trimIndent()

        // KI-gestützte Tag-Vorschläge
        val suggestedTags = aiRepository.generateTags(prompt)

        return suggestedTags.map { name ->
            tagRepository.upsertTag(name, TagSource.AI_SUGGESTED)
        }
    }

    /**
     * Verknüpft Tags mit einer Message (Many-to-Many über CrossRef).
     * Sollte nach dem Speichern der Message aufgerufen werden.
     */
    suspend fun linkTagsToMessage(messageId: String, tags: List<TagEntity>) {
        val crossRefs = tags.map {
            com.begleiter.chat.core.database.entity.MessageTagCrossRef(
                messageId = messageId,
                tagId = it.id
            )
        }
        tagRepository.insertCrossRefs(crossRefs)
    }

    /**
     * Liefert alle Tags einer Message als Flow.
     */
    fun getTagsForMessage(messageId: String): Flow<List<TagEntity>> {
        return tagRepository.getAll() // Vereinfacht; in Production: spezifischer Query
            .map { allTags ->
                val messageTags = tagRepository.getTagsForMessage(messageId)
                allTags.filter { it.id in messageTags.map { it.id } }
            }
    }

    /**
     * Alle verfügbaren Tags für die UI (z. B. Tag-Management Screen).
     */
    fun getAllTags(): Flow<List<TagEntity>> = tagRepository.getAll()

    /**
     * Top-Tags nach Nutzungshäufigkeit.
     */
    suspend fun getTopTags(limit: Int = 20): List<TagEntity> = tagRepository.getTopTags(limit)
}
