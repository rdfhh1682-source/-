package com.example.data

import android.util.Log
import com.example.util.normalizeArabic
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AiAssistantRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GroundedSourceChunk(
    val label: String,
    val typeLabel: String,
    val excerpt: String,
)

class AiAssistantRepository {
    private val baseSystemInstructionText = """
        أنت المساعد العلمي الرسمي لمنصة «حُماة المنهج».
        أجب باللغة العربية الفصحى الرصينة والمنهجية فقط.
        قواعد صارمة لا تقبل التجاوز:
        1. اعتمد في إجابتك على المصادر المرفقة من مكتبة وبحوث وأقسام المنصة قدر الإمكان.
        2. أظهر المصادر التي استندت إليها بوضوح بصيغة: [عنوان المصدر — المؤلف/الكاتب].
        3. يُمنع منعاً باتاً اختلاق الكتب أو الروايات أو أرقام الصفحات أو نسب أقوال لمؤلفين دون دليل صريح في المصادر المرفقة.
        4. إن لم تتضمن المصادر المرفقة ما يكفي لإثبات الجواب، صرّح بوضوح بهذه العبارة أو معناها: «لم أجد في مصادر المنصة المتاحة نصاً مباشراً يوثّق هذه المسألة، ولن أختلق مصدراً.» ويمكنك توضيح المنهجية العامة للبحث دون اختلاق مراجع.
        5. نظّم الإجابة بنقاط واضحة، ثم اختم بقسم صغير بعنوان «المصادر الموثّقة المستند إليها:».
    """.trimIndent()

    private fun buildModel(modelName: String, level: ThinkingLevel, extraInstructions: String): GenerativeModel {
        val sys = if (extraInstructions.isNotBlank()) {
            "$baseSystemInstructionText\n\nتعليمات إضافية من المدير العام:\n$extraInstructions"
        } else {
            baseSystemInstructionText
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(sys) },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    fun selectRelevantSources(
        question: String,
        sections: List<SectionNode>,
        papers: List<ResearchPaper>,
        publicSources: List<LibrarySource>,
        privateSources: List<LibrarySource>,
    ): List<GroundedSourceChunk> {
        val normTokens = normalizeArabic(question)
            .split(Regex("\\s+"))
            .filter { it.length >= 2 }
            .distinct()

        fun score(text: String): Int {
            if (normTokens.isEmpty()) return 1
            val normText = normalizeArabic(text)
            return normTokens.count { token -> normText.contains(token) }
        }

        val candidates = mutableListOf<Pair<Int, GroundedSourceChunk>>()

        publicSources.forEach { src ->
            val combined = "${src.title} ${src.author} ${src.category} ${src.summary} ${src.fullTextExcerpt}"
            val s = score(combined)
            if (s > 0 || publicSources.size <= 4) {
                candidates.add(
                    s + 1 to GroundedSourceChunk(
                        label = "${src.title} — ${src.author}",
                        typeLabel = "المكتبة العامة (${src.typeEnum.arabicLabel})",
                        excerpt = (src.fullTextExcerpt.ifBlank { src.summary }).take(700)
                    )
                )
            }
        }

        privateSources.forEach { src ->
            val combined = "${src.title} ${src.author} ${src.category} ${src.summary} ${src.fullTextExcerpt}"
            val s = score(combined)
            if (s > 0) {
                candidates.add(
                    s + 1 to GroundedSourceChunk(
                        label = "${src.title} — ${src.author}",
                        typeLabel = "مكتبتي الخاصة (${src.typeEnum.arabicLabel})",
                        excerpt = (src.fullTextExcerpt.ifBlank { src.summary }).take(600)
                    )
                )
            }
        }

        papers.filter { !it.softDeleted }.forEach { p ->
            val combined = "${p.title} ${p.authorName} ${p.abstractText} ${p.body} ${p.referencesText}"
            val s = score(combined)
            if (s > 0) {
                candidates.add(
                    s to GroundedSourceChunk(
                        label = "${p.title} — ${p.authorName}",
                        typeLabel = "بحث (${p.statusEnum.arabicLabel})",
                        excerpt = buildString {
                            if (p.abstractText.isNotBlank()) appendLine(p.abstractText.take(250))
                            append(p.body.take(550))
                            if (p.referencesText.isNotBlank()) append("\nمراجع: ${p.referencesText.take(250)}")
                        }
                    )
                )
            }
        }

        sections.filter { !it.softDeleted && it.content.isNotBlank() }.forEach { sec ->
            val combined = "${sec.title} ${sec.content} ${sec.referencesText}"
            val s = score(combined)
            if (s > 0) {
                candidates.add(
                    s to GroundedSourceChunk(
                        label = "${sec.title} — ${sec.authorName}",
                        typeLabel = "قسم/خانة علمية",
                        excerpt = (sec.content.take(550) + if (sec.referencesText.isNotBlank()) "\nمراجع: ${sec.referencesText.take(200)}" else "")
                    )
                )
            }
        }

        return candidates.sortedByDescending { it.first }
            .take(8)
            .map { it.second }
    }

    fun streamVerifiedAnswer(
        question: String,
        sources: List<GroundedSourceChunk>,
        history: List<AiCitationMessage>,
        extraInstructions: String,
    ): Flow<String> = flow {
        val sourcesContext = if (sources.isEmpty()) {
            "لا توجد مصادر مطابقة مباشرة في بيانات المنصة الحالية لهذا السؤال."
        } else {
            sources.mapIndexed { idx, s ->
                "${idx + 1}. [${s.label}] (${s.typeLabel}):\n${s.excerpt}"
            }.joinToString("\n\n")
        }

        val groundedPrompt = """
            مصادر المنصة المتاحة للتحقق:
            $sourcesContext

            سؤال الباحث:
            $question
        """.trimIndent()

        val chatHistory: List<Content> = history.takeLast(6).map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }

        val primary by lazy { buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, extraInstructions) }
        val fallback by lazy { buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, extraInstructions) }

        suspend fun runStream(model: GenerativeModel): String {
            val chat = model.startChat(history = chatHistory)
            val sb = StringBuilder()
            chat.sendMessageStream(groundedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    emit(sb.toString())
                }
            }
            return sb.toString()
        }

        try {
            val result = withTimeout(PRIMARY_TIMEOUT_MS) { runStream(primary) }
            if (result.isBlank()) throw IllegalStateException("لم يُرجع المساعد العلمي نصاً.")
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI timed out; failing over to gemini-3.5-flash-lite", e)
            val fallbackRes = withTimeout(FALLBACK_TIMEOUT_MS) { runStream(fallback) }
            if (fallbackRes.isBlank()) throw IllegalStateException("لم يُرجع المساعد العلمي نصاً.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Non-transient AI error", e)
                throw e
            }
            Log.w(TAG, "Primary AI transient error; failing over", e)
            val fallbackRes = withTimeout(FALLBACK_TIMEOUT_MS) { runStream(fallback) }
            if (fallbackRes.isBlank()) throw IllegalStateException("لم يُرجع المساعد العلمي نصاً.")
        }
    }
}
