package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "HamrahKarAI"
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

class AiRepository {

    private val letterSchema = Schema.obj(
        properties = mapOf(
            "letterNumber" to Schema.string(description = "شماره نامه در صورت وجود، در غیر این صورت رشته خالی"),
            "letterDateJalali" to Schema.string(description = "تاریخ شمسی نامه با فرمت YYYY/MM/DD"),
            "sender" to Schema.string(description = "فرستنده نامه"),
            "recipient" to Schema.string(description = "گیرنده نامه"),
            "subject" to Schema.string(description = "موضوع دقیق نامه"),
            "suggestedType" to Schema.enumeration(
                values = LetterType.entries.map { it.name },
                description = "نوع پیشنهادی نامه",
            ),
            "suggestedPriority" to Schema.enumeration(
                values = PriorityLevel.entries.map { it.name },
                description = "اولویت پیشنهادی نامه",
            ),
            "summary" to Schema.string(description = "خلاصه مدیریتی فارسی در دو تا سه جمله"),
            "requiredActions" to Schema.string(description = "اقدامات و درخواست‌های موردنیاز از نامه"),
            "responseDeadlineJalali" to Schema.string(description = "مهلت پاسخ به شمسی YYYY/MM/DD در صورت وجود"),
            "suggestedUnitName" to Schema.string(description = "نام مدیریت یا واحد پیشنهادی برای ارجاع"),
            "relatedHint" to Schema.string(description = "اشاره به نامه‌ها یا مصوبات مرتبط احتمالی"),
        ),
    )

    private val meetingSchema = Schema.obj(
        properties = mapOf(
            "transcript" to Schema.string(description = "متن کامل و اصلاح‌شده فارسی جلسه با تفکیک گوینده در صورت امکان"),
            "topicsSummary" to Schema.string(description = "موضوعات کلیدی مطرح‌شده در جلسه"),
            "minutesDraft" to Schema.string(description = "پیش‌نویس رسمی صورت‌جلسه شورای داخلی معاونت"),
            "decisions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "text" to Schema.string(description = "متن دقیق مصوبه"),
                        "suggestedOwner" to Schema.string(description = "نام مسئول پیشنهادی اجرا"),
                        "suggestedUnit" to Schema.string(description = "مدیریت یا واحد پیشنهادی"),
                        "suggestedDeadlineJalali" to Schema.string(description = "مهلت شمسی YYYY/MM/DD در صورت اشاره"),
                    ),
                ),
                description = "فهرست تصمیم‌ها و مصوبات استخراج‌شده",
            ),
        ),
    )

    private fun letterConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = letterSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun meetingConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = meetingSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val letterSystemInstruction = content {
        text(
            "تو یک نامه‌خوان هوشمند سازمانی در یک معاونت فارسی‌زبان هستی. " +
                "فقط اطلاعات موجود یا قابل استنباط دقیق از متن یا تصویر نامه را استخراج کن. " +
                "تمام خروجی‌ها باید به زبان فارسی رسمی و اداری باشند. " +
                "اگر تاریخ یا شماره در متن نبود رشته خالی برگردان. هرگز شماره اندیکاتور جدید نساز."
        )
    }

    private val meetingSystemInstruction = content {
        text(
            "تو دستیار رسمی دبیرخانه شورای داخلی معاونت هستی. " +
                "فایل صوتی یا متن مذاکرات جلسه را با دقت به فارسی پیاده‌سازی و اصلاح کن، " +
                "گویندگان را در صورت تشخیص تفکیک کن، موضوعات مهم، پیش‌نویس رسمی صورت‌جلسه و مصوبات عملیاتی را استخراج کن."
        )
    }

    private val primaryLetterModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = letterConfig(ThinkingLevel.LOW),
            systemInstruction = letterSystemInstruction,
        )
    }

    private val fallbackLetterModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = letterConfig(ThinkingLevel.MINIMAL),
            systemInstruction = letterSystemInstruction,
        )
    }

    private val primaryMeetingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = meetingConfig(ThinkingLevel.LOW),
            systemInstruction = meetingSystemInstruction,
        )
    }

    private val fallbackMeetingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = meetingConfig(ThinkingLevel.MINIMAL),
            systemInstruction = meetingSystemInstruction,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun extractLetterInfo(
        letterText: String,
        pageBitmap: Bitmap?,
        availableDirectorates: List<String>,
        existingLetterSubjects: List<String>,
    ): Result<AiLetterExtraction> {
        return try {
            val unitsList = availableDirectorates.take(15).joinToString("، ")
            val recentLetters = existingLetterSubjects.take(12).joinToString(" | ")
            val promptContent: Content = content {
                if (pageBitmap != null) {
                    image(pageBitmap)
                }
                text(
                    buildString {
                        appendLine("این نامه اداری را تحلیل و اطلاعات ساخت‌یافته آن را استخراج کن.")
                        if (unitsList.isNotBlank()) {
                            appendLine("مدیریت‌های موجود سازمان (بهترین گزینه را پیشنهاد بده): $unitsList")
                        }
                        if (recentLetters.isNotBlank()) {
                            appendLine("موضوعات نامه‌های قبلی برای تشخیص ارتباط: $recentLetters")
                        }
                        if (letterText.isNotBlank()) {
                            appendLine("متن نامه:")
                            appendLine(letterText.take(15000))
                        }
                    }
                )
            }

            val jsonString = runWithFallback(primaryLetterModel, fallbackLetterModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("پاسخ هوش مصنوعی خالی بود."))
            }

            val obj = JSONObject(jsonString)
            Result.success(
                AiLetterExtraction(
                    letterNumber = obj.optString("letterNumber"),
                    letterDateJalali = obj.optString("letterDateJalali"),
                    sender = obj.optString("sender"),
                    recipient = obj.optString("recipient"),
                    subject = obj.optString("subject"),
                    suggestedType = LetterType.safeParse(obj.optString("suggestedType")),
                    suggestedPriority = PriorityLevel.safeParse(obj.optString("suggestedPriority")),
                    summary = obj.optString("summary"),
                    requiredActions = obj.optString("requiredActions"),
                    responseDeadlineJalali = obj.optString("responseDeadlineJalali"),
                    suggestedUnitName = obj.optString("suggestedUnitName"),
                    relatedHint = obj.optString("relatedHint"),
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Letter extraction timed out", e)
            Result.failure(IllegalStateException("زمان پردازش نامه‌خوان به پایان رسید. لطفاً دوباره تلاش کنید."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Letter extraction failed", e)
            Result.failure(e)
        }
    }

    suspend fun processMeetingContent(
        meetingTitle: String,
        transcriptText: String,
        audioBytes: ByteArray?,
        audioMimeType: String?,
        availableDirectorates: List<String>,
        staffNames: List<String>,
    ): Result<AiMeetingExtraction> {
        return try {
            val unitsList = availableDirectorates.take(15).joinToString("، ")
            val namesList = staffNames.take(30).joinToString("، ")
            val promptContent: Content = content {
                if (audioBytes != null && audioBytes.isNotEmpty() && audioBytes.size <= 18_000_000) {
                    inlineData(audioBytes, audioMimeType ?: "audio/mp4")
                }
                text(
                    buildString {
                        appendLine("جلسه: $meetingTitle")
                        if (unitsList.isNotBlank()) {
                            appendLine("مدیریت‌های معاونت: $unitsList")
                        }
                        if (namesList.isNotBlank()) {
                            appendLine("اسامی نیروها و مدیران: $namesList")
                        }
                        if (transcriptText.isNotBlank()) {
                            appendLine("یادداشت یا متن پیاده‌سازی‌شده:")
                            appendLine(transcriptText.take(20000))
                        } else {
                            appendLine("فایل صوتی پیوست را به فارسی پیاده‌سازی کن و مصوبات، موضوعات کلیدی و پیش‌نویس صورت‌جلسه را استخراج نما.")
                        }
                    }
                )
            }

            val jsonString = runWithFallback(primaryMeetingModel, fallbackMeetingModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("پاسخ هوش مصنوعی خالی بود."))
            }

            val obj = JSONObject(jsonString)
            val decisionsArr = obj.optJSONArray("decisions")
            val decisions = if (decisionsArr != null) {
                (0 until decisionsArr.length()).map { idx ->
                    val d = decisionsArr.getJSONObject(idx)
                    AiExtractedDecision(
                        text = d.optString("text"),
                        suggestedOwner = d.optString("suggestedOwner"),
                        suggestedUnit = d.optString("suggestedUnit"),
                        suggestedDeadlineJalali = d.optString("suggestedDeadlineJalali"),
                    )
                }.filter { it.text.isNotBlank() }
            } else {
                emptyList()
            }

            Result.success(
                AiMeetingExtraction(
                    transcript = obj.optString("transcript"),
                    topicsSummary = obj.optString("topicsSummary"),
                    minutesDraft = obj.optString("minutesDraft"),
                    decisions = decisions,
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Meeting AI processing timed out", e)
            Result.failure(IllegalStateException("زمان پردازش هوشمند جلسه به پایان رسید. لطفاً دوباره تلاش کنید."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Meeting AI processing failed", e)
            Result.failure(e)
        }
    }
}
