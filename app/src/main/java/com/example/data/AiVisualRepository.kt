package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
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

private const val TAG = "AiVisualRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_EDIT_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiVisualRepository {

    private val primaryGuideModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackGuideModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val nanoBananaEditModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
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

    /**
     * Streams concise English + Bengali visual diagnosis or design guidance
     * focused on the user's tapped point (normalized x,y coordinates).
     */
    fun streamPointAnalysis(
        bitmap: Bitmap,
        pointXPercent: Int,
        pointYPercent: Int,
        instruction: String
    ): Flow<String> = flow {
        val prompt = content {
            image(bitmap)
            text(
                """
                You are a practical local service & visual design assistant for ShebaBD in Bangladesh.
                The user pointed directly at coordinates (X: $pointXPercent% from left, Y: $pointYPercent% from top) on this image.
                User request: "$instruction"

                Respond concisely in clear English followed by a brief Bengali summary (বাংলায় সারাংশ).
                1. Identify what is at that pointed spot.
                2. Give actionable advice (either how to modify/improve it visually, or what repair/maintenance is likely needed).
                3. Name the best matching ShebaBD service category (e.g., Electronics Mechanic, Agro Machinery Mechanic, Electrician, Plumber, Mobile Servicing, Hospital).
                """.trimIndent()
            )
        }

        val emitChunks: suspend (GenerativeModel) -> Unit = { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("AI returned an empty response. Please try again.")
            }
        }

        try {
            withTimeout(PRIMARY_TIMEOUT_MS) { emitChunks(primaryGuideModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { emitChunks(fallbackGuideModel) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { emitChunks(fallbackGuideModel) }
        }
    }

    /**
     * Edits the uploaded photo at the pointed area using Nano Banana (gemini-nano-banana-2.1).
     * Never returns fake mock drawings on failure.
     */
    suspend fun editImageAtPoint(
        bitmap: Bitmap,
        pointXPercent: Int,
        pointYPercent: Int,
        instruction: String
    ): Result<Bitmap> {
        return try {
            val editPrompt = content {
                image(bitmap)
                text(
                    "Focus specifically on the area around X=$pointXPercent% from the left and Y=$pointYPercent% from the top of the image. " +
                        "Edit the image according to this instruction while keeping everything else natural and unchanged: $instruction"
                )
            }
            val resultBitmap = withTimeout(IMAGE_EDIT_TIMEOUT_MS) {
                val response = nanoBananaEditModel.generateContent(editPrompt)
                response.candidates.firstOrNull()
                    ?.content?.parts
                    ?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()?.image
            }
            if (resultBitmap != null) {
                Result.success(resultBitmap)
            } else {
                Result.failure(IllegalStateException("Nano Banana did not return an edited image."))
            }
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Image edit timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Nano Banana edit failed", e)
            Result.failure(e)
        }
    }
}
