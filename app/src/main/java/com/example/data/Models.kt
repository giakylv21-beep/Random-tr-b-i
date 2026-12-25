package com.example.data

enum class PickMode(val count: Int) {
    SINGLE(1),
    PAIR(2)
}

enum class PickStatus(val storageKey: String, val labelVi: String) {
    PENDING("pending", "Chờ trả bài"),
    ANSWERED("answered", "Đã trả bài"),
    BONUS("bonus", "Điểm cộng"),
    ABSENT("absent", "Vắng / Miễn");

    companion object {
        fun fromKey(key: String): PickStatus =
            entries.firstOrNull { it.storageKey == key } ?: PENDING
    }
}

object SubjectPresets {
    val all = listOf(
        "Tự do",
        "Toán học",
        "Ngữ văn",
        "Tiếng Anh",
        "Vật lý",
        "Hóa học",
        "Sinh học",
        "Lịch sử",
        "Địa lý",
        "Tin học",
    )
}

data class NormalizedBox(
    val yMin: Int, // 0..1000
    val xMin: Int, // 0..1000
    val yMax: Int, // 0..1000
    val xMax: Int, // 0..1000
) {
    fun clamped(): NormalizedBox {
        val safeYMin = yMin.coerceIn(0, 990)
        val safeXMin = xMin.coerceIn(0, 990)
        val safeYMax = yMax.coerceIn(safeYMin + 10, 1000)
        val safeXMax = xMax.coerceIn(safeXMin + 10, 1000)
        return NormalizedBox(safeYMin, safeXMin, safeYMax, safeXMax)
    }

    fun containsNormalized(normX: Float, normY: Float): Boolean {
        val x = (normX * 1000f).toInt()
        val y = (normY * 1000f).toInt()
        return x in xMin..xMax && y in yMin..yMax
    }

    val centerX: Float get() = (xMin + xMax) / 2000f
    val centerY: Float get() = (yMin + yMax) / 2000f
}

data class DetectedPerson(
    val id: Int,
    val label: String,
    val appearance: String,
    val seatPosition: String,
    val box: NormalizedBox,
    val confidence: String,
)

data class DetectionResult(
    val people: List<DetectedPerson>,
    val sceneSummary: String,
    val calloutMessage: String,
)

data class AppSettings(
    val className: String = "",
    val subject: String = "Tự do",
    val pickMode: PickMode = PickMode.SINGLE,
    val noRepeatInRound: Boolean = true,
    val enableRoulette: Boolean = true,
    val enableHaptics: Boolean = true,
    val autoWarmupQuestion: Boolean = false,
    val timerSeconds: Int = 60,
)
