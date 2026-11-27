package com.agendapersonal.app.ai

import com.agendapersonal.app.data.model.AgendaItemEntity
import com.agendapersonal.app.data.model.BookGenre
import com.agendapersonal.app.data.model.CourseEntity
import com.agendapersonal.app.data.model.NoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.OffsetDateTime
import java.util.concurrent.TimeUnit

@Serializable
data class AssistantActionCommand(
    val action: String, // "NONE" | "CREATE_ACTIVITY" | "CREATE_EVENT" | "CREATE_NOTE"
    val title: String = "",
    val description: String = "",
    val scheduledAtIso: String = "",
    val category: String = "PERSONAL",
    val content: String = ""
)

@Serializable
data class AssistantReply(
    val reply: String,
    val command: AssistantActionCommand? = null
)

@Serializable
data class CourseExploreResult(
    val careers: List<String> = emptyList(),
    val subjects: List<String> = emptyList(),
    val topics: List<String> = emptyList()
)

@Serializable
data class LessonQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

@Serializable
data class GeneratedLessonPayload(
    val topicTitle: String,
    val theoryMarkdown: String,
    val practicalExamples: List<String>,
    val exercises: List<String>,
    val quiz: List<LessonQuizQuestion>
)

@Serializable
data class LibrarySearchEntry(
    val title: String,
    val author: String,
    val genre: String,
    val isPublicDomain: Boolean,
    val year: String = "",
    val synopsis: String = ""
)

@Serializable
data class BookContentPayload(
    val title: String,
    val author: String,
    val mode: String,
    val isPublicDomain: Boolean,
    val fullText: String? = null,
    val notice: String? = null,
    val presentation: String? = null,
    val historicalContext: String? = null,
    val chapterSummaries: List<String> = emptyList(),
    val mainPlot: String? = null,
    val characters: List<String> = emptyList(),
    val keyIdeas: List<String> = emptyList(),
    val themesAndSymbols: List<String> = emptyList(),
    val criticalAnalysis: String? = null,
    val lessonsAndConclusions: String? = null
)

@Serializable
data class DevotionalPassageDetail(
    val reference: String,
    val explanation: String
)

@Serializable
data class DevotionalStudyPayload(
    val centralTheme: String,
    val historicalContext: String,
    val literaryContext: String,
    val passageExplanations: List<DevotionalPassageDetail>,
    val interpretation: String,
    val crossReferencesRelation: String,
    val spiritualTeachings: List<String>,
    val practicalApplication: String,
    val reflectionQuestions: List<String>,
    val conclusion: String,
    val closingPrayer: String
)

@Serializable
private data class AssistantReq(
    val message: String,
    val context: Map<String, String>,
    val providerId: String
)

@Serializable
private data class ExploreReq(
    val query: String,
    val career: String?,
    val subject: String?,
    val providerId: String
)

@Serializable
private data class LessonReq(
    val career: String,
    val subject: String,
    val topic: String,
    val providerId: String
)

@Serializable
private data class LibraryCatalogReq(
    val query: String,
    val genre: String?,
    val providerId: String
)

@Serializable
private data class LibraryCatalogResp(
    val books: List<LibrarySearchEntry> = emptyList()
)

@Serializable
private data class LibraryBookReq(
    val title: String,
    val author: String,
    val genre: String,
    val mode: String,
    val providerId: String
)

@Serializable
private data class DevotionalReq(
    val passages: String,
    val providerId: String
)

interface AiProvider {
    suspend fun askAssistant(
        message: String,
        agenda: List<AgendaItemEntity>,
        notes: List<NoteEntity>,
        courses: List<CourseEntity>
    ): AssistantReply

    suspend fun exploreUniversity(query: String, career: String?, subject: String?): CourseExploreResult

    suspend fun generateLesson(career: String, subject: String, topic: String): GeneratedLessonPayload

    suspend fun searchLibrary(query: String, genre: BookGenre?): List<LibrarySearchEntry>

    suspend fun fetchBookContent(title: String, author: String, genre: BookGenre, mode: String): BookContentPayload

    suspend fun generateDevotional(passages: String): DevotionalStudyPayload
}

class BackendProxyAiProvider(
    private val baseUrlProvider: suspend () -> String,
    private val providerIdProvider: suspend () -> String = { "gemini-free" }
) : AiProvider {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private suspend inline fun <reified T> postJson(path: String, bodyJson: String): T {
        val baseUrl = baseUrlProvider().trimEnd('/')
        return withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$baseUrl$path")
                .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Error del servidor IA (${response.code}): $raw")
                }
                json.decodeFromString<T>(raw)
            }
        }
    }

    override suspend fun askAssistant(
        message: String,
        agenda: List<AgendaItemEntity>,
        notes: List<NoteEntity>,
        courses: List<CourseEntity>
    ): AssistantReply {
        val contextSummary = mapOf(
            "nowIso" to OffsetDateTime.now().toString(),
            "agenda" to json.encodeToString(agenda.take(25)),
            "notes" to json.encodeToString(notes.take(15)),
            "courses" to json.encodeToString(courses.take(10))
        )
        val req = AssistantReq(message, contextSummary, providerIdProvider())
        return postJson("/api/ai/assistant", json.encodeToString(req))
    }

    override suspend fun exploreUniversity(
        query: String,
        career: String?,
        subject: String?
    ): CourseExploreResult {
        val req = ExploreReq(query, career, subject, providerIdProvider())
        return postJson("/api/ai/courses/explore", json.encodeToString(req))
    }

    override suspend fun generateLesson(
        career: String,
        subject: String,
        topic: String
    ): GeneratedLessonPayload {
        val req = LessonReq(career, subject, topic, providerIdProvider())
        return postJson("/api/ai/courses/lesson", json.encodeToString(req))
    }

    override suspend fun searchLibrary(query: String, genre: BookGenre?): List<LibrarySearchEntry> {
        val req = LibraryCatalogReq(query, genre?.displayName, providerIdProvider())
        return postJson<LibraryCatalogResp>(
            "/api/ai/library/catalog",
            json.encodeToString(req)
        ).books
    }

    override suspend fun fetchBookContent(
        title: String,
        author: String,
        genre: BookGenre,
        mode: String
    ): BookContentPayload {
        val req = LibraryBookReq(title, author, genre.displayName, mode, providerIdProvider())
        return postJson("/api/ai/library/book", json.encodeToString(req))
    }

    override suspend fun generateDevotional(passages: String): DevotionalStudyPayload {
        val req = DevotionalReq(passages, providerIdProvider())
        return postJson("/api/ai/devotional/study", json.encodeToString(req))
    }
}
