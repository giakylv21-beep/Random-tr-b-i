package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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

private const val TAG = "AiSpotlightRepo"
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

private const val SYSTEM_DETECT_PROMPT = """
Bạn là trợ lý thị giác AI cho giáo viên tại Việt Nam để hỗ trợ gọi học sinh/người trả bài ngẫu nhiên từ ảnh chụp camera.
Nhiệm vụ của bạn:
1. Phát hiện TẤT CẢ những người nhìn thấy rõ trong bức ảnh (tối đa 20 người, ưu tiên học sinh/người ngồi rõ mặt hoặc rõ thân trên).
2. Với mỗi người, trả về tọa độ khung bao (bounding box) theo hệ chuẩn hóa 0..1000 của toàn bộ ảnh gốc: boxYMin (trên), boxXMin (trái), boxYMax (dưới), boxXMax (phải). Khung nên ôm trọn đầu và vai/thân trên của người đó để giáo viên dễ nhận ra.
3. Mô tả ngắn gọn, lịch sự, tích cực bằng tiếng Việt (KHÔNG bình phẩm ngoại hình tiêu cực, KHÔNG đoán tuổi/cân nặng/nhạy cảm): ví dụ màu áo, kính mắt, kiểu tóc gọn gàng, vị trí ngồi ("Hàng trước • Bên trái", "Giữa lớp", "Hàng sau • Bên phải").
4. Tuyệt đối KHÔNG trả về người trong tranh treo tường hay màn hình nhỏ nếu không phải người thật trong phòng.
5. Nếu không thấy ai rõ ràng trong ảnh, trả về mảng people rỗng.
"""

private val personSchema = Schema.obj(
    properties = mapOf(
        "id" to Schema.integer(description = "Số thứ tự người trong ảnh, bắt đầu từ 1"),
        "label" to Schema.string(description = "Nhãn ngắn gọn tiếng Việt dễ gọi, tối đa 6 từ, ví dụ: Bạn áo trắng đeo kính"),
        "appearance" to Schema.string(description = "Đặc điểm nhận diện lịch sự (màu áo, phụ kiện, tư thế) tối đa 15 từ"),
        "seatPosition" to Schema.string(description = "Vị trí trong khung hình: ví dụ Hàng trước • Bên trái, Giữa lớp, Hàng sau • Bên phải"),
        "boxYMin" to Schema.integer(description = "Tọa độ Y mép trên (0..1000)"),
        "boxXMin" to Schema.integer(description = "Tọa độ X mép trái (0..1000)"),
        "boxYMax" to Schema.integer(description = "Tọa độ Y mép dưới (0..1000)"),
        "boxXMax" to Schema.integer(description = "Tọa độ X mép phải (0..1000)"),
        "confidence" to Schema.enumeration(
            values = listOf("high", "medium"),
            description = "Mức độ rõ nét của người trong ảnh"
        ),
    )
)

private val detectionResponseSchema = Schema.obj(
    properties = mapOf(
        "sceneSummary" to Schema.string(description = "Tóm tắt ngắn khung cảnh lớp học/nhóm bằng tiếng Việt"),
        "calloutMessage" to Schema.string(description = "Một câu cổ vũ vui vẻ, ngắn gọn của giáo viên khi gọi trả bài"),
        "people" to Schema.array(
            items = personSchema,
            description = "Danh sách tất cả những người thật nhìn thấy rõ trong ảnh"
        )
    )
)

private fun detectionGenerationConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = detectionResponseSchema
    maxOutputTokens = 8192
    thinkingConfig = thinkingConfig {
        thinkingLevel = level
    }
}

private fun warmupGenerationConfig(level: ThinkingLevel) = generationConfig {
    maxOutputTokens = 1024
    thinkingConfig = thinkingConfig {
        thinkingLevel = level
    }
}

class AiSpotlightRepository {
    private val primaryDetectModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = detectionGenerationConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(SYSTEM_DETECT_PROMPT) }
        )
    }

    private val fallbackDetectModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = detectionGenerationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(SYSTEM_DETECT_PROMPT) }
        )
    }

    private val primaryWarmupModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = warmupGenerationConfig(ThinkingLevel.MINIMAL),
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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun ensureFirebaseReady() {
        val apps = runCatching { com.google.firebase.FirebaseApp.getApps(com.google.firebase.FirebaseApp.getInstance().applicationContext) }
        if (apps.isFailure) {
            throw IllegalStateException(
                "Bản APK này thiếu cấu hình Firebase (google-services.json). " +
                    "Vui lòng cài file apk/GoiBaiAI-debug.apk hoặc xuất APK trực tiếp từ AI Studio, " +
                    "hoặc thêm secret GOOGLE_SERVICES_JSON trong GitHub Actions."
            )
        }
    }

    suspend fun detectPeople(bitmap: Bitmap, subject: String): DetectionResult {
        ensureFirebaseReady()
        val userPrompt = content {
            image(bitmap)
            text(
                "Hãy quét bức ảnh này (môn học: $subject). Xác định tất cả người thật có mặt trong ảnh " +
                    "cùng khung bao chính xác 0..1000, mô tả lịch sự ngắn gọn và vị trí ngồi."
            )
        }

        val jsonText = runWithFallback(
            primary = primaryDetectModel,
            fallback = fallbackDetectModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI không trả về dữ liệu phân tích. Vui lòng thử lại.")
        }

        return parseDetectionJson(jsonText)
    }

    suspend fun generateWarmupQuestion(
        subject: String,
        studentLabel: String,
        onStreamingText: (String) -> Unit
    ): String {
        ensureFirebaseReady()
        val prompt = """
            Bạn là giáo viên vui tính tại Việt Nam. Hãy tạo ĐÚNG 1 câu hỏi khởi động hoặc câu đố nhanh cực ngắn (tối đa 25 từ) phù hợp môn "$subject" để gọi "$studentLabel" trả lời ngay.
            Không chào hỏi dài dòng, không đánh số, chỉ trả về nội dung câu hỏi.
        """.trimIndent()

        return withTimeout(PRIMARY_TIMEOUT_MS) {
            val buffer = StringBuilder()
            primaryWarmupModel.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamingText(buffer.toString().trim())
                }
            }
            buffer.toString().trim()
        }
    }

    private fun parseDetectionJson(raw: String): DetectionResult {
        val root = JSONObject(raw)
        val sceneSummary = root.optString("sceneSummary", "").ifBlank { "Đã quét xong khung hình" }
        val calloutMessage = root.optString("calloutMessage", "").ifBlank { "Mời bạn tự tin trả lời nhé!" }
        val peopleJson = root.optJSONArray("people")
        val list = mutableListOf<DetectedPerson>()

        if (peopleJson != null) {
            for (i in 0 until peopleJson.length()) {
                val obj = peopleJson.optJSONObject(i) ?: continue
                val id = obj.optInt("id", i + 1)
                val label = obj.optString("label", "Bạn số ${i + 1}").ifBlank { "Bạn số ${i + 1}" }
                val appearance = obj.optString("appearance", "Trong khung hình lớp học")
                val seatPosition = obj.optString("seatPosition", "Trung tâm")
                val box = NormalizedBox(
                    yMin = obj.optInt("boxYMin", 150),
                    xMin = obj.optInt("boxXMin", 150),
                    yMax = obj.optInt("boxYMax", 650),
                    xMax = obj.optInt("boxXMax", 650),
                ).clamped()
                val confidence = obj.optString("confidence", "medium")
                list.add(
                    DetectedPerson(
                        id = if (id > 0) id else i + 1,
                        label = label,
                        appearance = appearance,
                        seatPosition = seatPosition,
                        box = box,
                        confidence = confidence
                    )
                )
            }
        }

        // Re-index cleanly 1..N left-to-right, top-to-bottom for easy visual scanning
        val sorted = list
            .sortedWith(compareBy({ (it.box.yMin / 200) }, { it.box.xMin }))
            .mapIndexed { index, person -> person.copy(id = index + 1) }

        return DetectionResult(
            people = sorted,
            sceneSummary = sceneSummary,
            calloutMessage = calloutMessage
        )
    }
}
