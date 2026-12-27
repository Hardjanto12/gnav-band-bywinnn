package com.gnav.band

import java.util.Locale
import kotlin.math.roundToInt

enum class BandVisualStyle(val id: String, val label: String) {
    PROGRESS_BAR("progress", "Arrow + Progress Bar"),
    TRIPLE_ARROW("triple", "Big Arrow Banner"),
    MINIMAL("minimal", "Clean Minimal");

    companion object {
        fun fromId(id: String?): BandVisualStyle {
            return entries.firstOrNull { it.id == id } ?: PROGRESS_BAR
        }
    }
}

data class TurnInfo(
    val arrow: String,
    val shortDirection: String,
    val distanceText: String?,
    val distanceMeters: Int?,
    val instruction: String,
    val etaText: String?
) {
    fun localizedDirection(language: AppLanguage = AppLanguage.ENGLISH): String {
        if (language == AppLanguage.ENGLISH) return shortDirection
        return when (shortDirection) {
            "RIGHT" -> "KANAN"
            "LEFT" -> "KIRI"
            "SLIGHT RIGHT" -> "SERONG KANAN"
            "SLIGHT LEFT" -> "SERONG KIRI"
            "SHARP RIGHT" -> "TAJAM KANAN"
            "SHARP LEFT" -> "TAJAM KIRI"
            "U-TURN" -> "PUTAR BALIK"
            "ROUNDABOUT" -> "BUNDARAN"
            "ARRIVE" -> "TIBA"
            else -> "LURUS"
        }
    }

    fun formatTitle(
        style: BandVisualStyle = BandVisualStyle.PROGRESS_BAR,
        language: AppLanguage = AppLanguage.ENGLISH
    ): String {
        val dist = distanceText?.takeIf { it.isNotBlank() }
        val dir = localizedDirection(language)
        return when (style) {
            BandVisualStyle.TRIPLE_ARROW -> {
                val repeated = if (arrow.length == 1) "$arrow$arrow$arrow" else arrow
                if (dist != null) "$repeated $dist" else "$repeated $dir"
            }
            BandVisualStyle.PROGRESS_BAR,
            BandVisualStyle.MINIMAL -> {
                if (dist != null) "$arrow $dist" else "$arrow $dir"
            }
        }
    }

    fun formatBody(
        style: BandVisualStyle = BandVisualStyle.PROGRESS_BAR,
        language: AppLanguage = AppLanguage.ENGLISH
    ): String {
        val translatedInstruction = NavigationTranslator.translate(instruction, language)
        val translatedEta = etaText?.let { NavigationTranslator.translate(it, language) }

        return when (style) {
            BandVisualStyle.PROGRESS_BAR -> buildString {
                distanceMeters?.let { meters ->
                    append(buildProgressBar(meters))
                    append("\n")
                }
                append(translatedInstruction)
                if (!translatedEta.isNullOrBlank()) {
                    append("\n")
                    append(translatedEta)
                }
            }
            BandVisualStyle.TRIPLE_ARROW -> buildString {
                // Only prefix short direction in body when the title showed distance (avoid duplicate e.g. "↑↑↑ LURUS" + "LURUS · ...")
                val titleHasDistance = !distanceText.isNullOrBlank()
                if (titleHasDistance) {
                    append(localizedDirection(language))
                    if (translatedInstruction.isNotBlank()) {
                        append(" · ")
                        append(translatedInstruction)
                    }
                } else {
                    append(translatedInstruction)
                }
                if (!translatedEta.isNullOrBlank()) {
                    append("\n")
                    append(translatedEta)
                }
            }
            BandVisualStyle.MINIMAL -> buildString {
                append(translatedInstruction)
                if (!translatedEta.isNullOrBlank()) {
                    append("\n")
                    append(translatedEta)
                }
            }
        }
    }

    /** Normalized key representing the maneuver/street without fluctuating distance numbers. */
    fun maneuverKey(): String {
        val cleaned = instruction
            .lowercase(Locale.ROOT)
            .replace(DISTANCE_REGEX, "")
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return "$arrow|$cleaned"
    }

    companion object {
        internal val DISTANCE_REGEX = Regex(
            """\b(\d+(?:[.,]\d+)?)\s*(km|m|mi|ft|yd|meter|kilometer)\b""",
            RegexOption.IGNORE_CASE
        )

        /**
         * Renders a 7-step proximity bar (fits on a single line on Huawei Band 10):
         * more filled dots as you get closer to the turn.
         * 1000m+ -> 1 dot, 500m -> 4 dots, 200m -> 6 dots, <=50m -> 7 dots.
         */
        internal fun buildProgressBar(distanceMeters: Int): String {
            val total = 7
            val filled = when {
                distanceMeters <= 50 -> 7
                distanceMeters <= 200 -> 6
                distanceMeters <= 350 -> 5
                distanceMeters <= 500 -> 4
                distanceMeters <= 700 -> 3
                distanceMeters <= 900 -> 2
                else -> 1
            }
            return "●".repeat(filled) + "○".repeat(total - filled)
        }
    }
}

object TurnParser {

    private val ETA_HINT_REGEX = Regex(
        """(\b\d+\s*(min|mins|hr|hrs|mnt|menit|jam)\b|\bETA\b|\d{1,2}:\d{2})""",
        RegexOption.IGNORE_CASE
    )

    fun parse(
        title: String?,
        text: String?,
        subText: String?,
        bigText: String?
    ): TurnInfo? {
        val parts = listOfNotNull(
            title?.trim()?.takeIf { it.isNotEmpty() },
            bigText?.trim()?.takeIf { it.isNotEmpty() && it != title?.trim() },
            text?.trim()?.takeIf { it.isNotEmpty() && it != title?.trim() && it != bigText?.trim() }
        )
        if (parts.isEmpty()) return null

        val etaText = subText?.trim()?.takeIf { it.isNotEmpty() }
            ?: parts.lastOrNull { ETA_HINT_REGEX.containsMatchIn(it) && parts.size > 1 }

        val instructionParts = parts.filter { it != etaText }
        val combined = instructionParts.joinToString(" · ").ifBlank { parts.first() }

        val distanceMatch = TurnInfo.DISTANCE_REGEX.find(combined)
        val distanceText = distanceMatch?.let { normalizeDistanceLabel(it.groupValues[1], it.groupValues[2]) }
        val distanceMeters = distanceMatch?.let { toMeters(it.groupValues[1], it.groupValues[2]) }

        // Strip leading distance prefix like "150 m – " or "150 m · " from instruction body
        val cleanedInstruction = combined
            .replace(
                Regex("""^\s*\d+(?:[.,]\d+)?\s*(?:km|m|mi|ft|yd|meter|kilometer)\s*[-–—·:]*\s*""", RegexOption.IGNORE_CASE),
                ""
            )
            .trim()
            .ifBlank { combined }

        val (arrow, shortDir) = detectDirection(combined)

        return TurnInfo(
            arrow = arrow,
            shortDirection = shortDir,
            distanceText = distanceText,
            distanceMeters = distanceMeters,
            instruction = cleanedInstruction,
            etaText = etaText
        )
    }

    internal fun detectArrow(raw: String): String = detectDirection(raw).first

    internal fun detectDirection(raw: String): Pair<String, String> {
        val s = raw.lowercase(Locale.ROOT)
        return when {
            containsAny(s, "u-turn", "u turn", "make a u", "putar balik", "balik arah") -> "↓" to "U-TURN"
            containsAny(s, "roundabout", "rotary", "traffic circle", "bundaran") -> "◎" to "ROUNDABOUT"
            containsAny(s, "arrive", "arrived", "destination", "tiba", "tujuan") -> "★" to "ARRIVE"
            containsAny(s, "sharp left", "belok tajam ke kiri", "tajam ke kiri") -> "↙" to "SHARP LEFT"
            containsAny(s, "sharp right", "belok tajam ke kanan", "tajam ke kanan") -> "↘" to "SHARP RIGHT"
            containsAny(s, "slight left", "keep left", "bear left", "sedikit ke kiri", "tetap di kiri", "ambil kiri", "serong kiri") -> "↖" to "SLIGHT LEFT"
            containsAny(s, "slight right", "keep right", "bear right", "sedikit ke kanan", "tetap di kanan", "ambil kanan", "serong kanan") -> "↗" to "SLIGHT RIGHT"
            containsAny(s, "turn left", "left onto", "left toward", "belok kiri", "ke kiri", "kiri", "left") -> "←" to "LEFT"
            containsAny(s, "turn right", "right onto", "right toward", "belok kanan", "ke kanan", "kanan", "right") -> "→" to "RIGHT"
            else -> "↑" to "STRAIGHT"
        }
    }

    internal fun toMeters(numberStr: String, unitRaw: String): Int? {
        val value = numberStr.replace(',', '.').toDoubleOrNull() ?: return null
        return when (unitRaw.lowercase(Locale.ROOT)) {
            "m", "meter" -> value.roundToInt()
            "km", "kilometer" -> (value * 1000.0).roundToInt()
            "ft" -> (value * 0.3048).roundToInt()
            "yd" -> (value * 0.9144).roundToInt()
            "mi" -> (value * 1609.34).roundToInt()
            else -> null
        }
    }

    private fun normalizeDistanceLabel(numberStr: String, unitRaw: String): String {
        val unit = when (unitRaw.lowercase(Locale.ROOT)) {
            "meter" -> "m"
            "kilometer" -> "km"
            else -> unitRaw.lowercase(Locale.ROOT)
        }
        return "$numberStr $unit"
    }

    private fun containsAny(text: String, vararg needles: String): Boolean {
        return needles.any { text.contains(it) }
    }
}
