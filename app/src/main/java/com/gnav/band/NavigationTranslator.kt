package com.gnav.band

import java.util.Locale

/**
 * Lightweight offline translator for common Google Maps navigation phrases
 * between English and Bahasa Indonesia so Band 10 alerts stay consistent
 * even if Google Maps and Gnav Band use different languages.
 */
object NavigationTranslator {

    private data class Rule(val regex: Regex, val replacement: String)

    private val enToIdRules = listOf(
        Rule(Regex("""\bmake a u-?turn\b""", RegexOption.IGNORE_CASE), "Putar balik"),
        Rule(Regex("""\bu-?turn\b""", RegexOption.IGNORE_CASE), "Putar balik"),
        Rule(Regex("""\bat the roundabout,\s*take (?:the )?(\d+)(?:st|nd|rd|th)? exit\b""", RegexOption.IGNORE_CASE), "Di bundaran, keluar ke-$1"),
        Rule(Regex("""\btake (?:the )?(\d+)(?:st|nd|rd|th)? exit\b""", RegexOption.IGNORE_CASE), "Ambil keluar ke-$1"),
        Rule(Regex("""\bat the roundabout\b""", RegexOption.IGNORE_CASE), "Di bundaran"),
        Rule(Regex("""\bsharp left onto\b""", RegexOption.IGNORE_CASE), "Belok tajam kiri ke"),
        Rule(Regex("""\bsharp left\b""", RegexOption.IGNORE_CASE), "Belok tajam kiri"),
        Rule(Regex("""\bsharp right onto\b""", RegexOption.IGNORE_CASE), "Belok tajam kanan ke"),
        Rule(Regex("""\bsharp right\b""", RegexOption.IGNORE_CASE), "Belok tajam kanan"),
        Rule(Regex("""\bslight left onto\b""", RegexOption.IGNORE_CASE), "Serong kiri ke"),
        Rule(Regex("""\bslight left\b""", RegexOption.IGNORE_CASE), "Serong kiri"),
        Rule(Regex("""\bslight right onto\b""", RegexOption.IGNORE_CASE), "Serong kanan ke"),
        Rule(Regex("""\bslight right\b""", RegexOption.IGNORE_CASE), "Serong kanan"),
        Rule(Regex("""\bkeep left\b""", RegexOption.IGNORE_CASE), "Tetap di kiri"),
        Rule(Regex("""\bkeep right\b""", RegexOption.IGNORE_CASE), "Tetap di kanan"),
        Rule(Regex("""\bturn left onto\b""", RegexOption.IGNORE_CASE), "Belok kiri ke"),
        Rule(Regex("""\bturn left toward\b""", RegexOption.IGNORE_CASE), "Belok kiri arah"),
        Rule(Regex("""\bturn left\b""", RegexOption.IGNORE_CASE), "Belok kiri"),
        Rule(Regex("""\bturn right onto\b""", RegexOption.IGNORE_CASE), "Belok kanan ke"),
        Rule(Regex("""\bturn right toward\b""", RegexOption.IGNORE_CASE), "Belok kanan arah"),
        Rule(Regex("""\bturn right\b""", RegexOption.IGNORE_CASE), "Belok kanan"),
        Rule(Regex("""\bcontinue straight onto\b""", RegexOption.IGNORE_CASE), "Lanjut lurus ke"),
        Rule(Regex("""\bcontinue straight\b""", RegexOption.IGNORE_CASE), "Lanjut lurus"),
        Rule(Regex("""\bcontinue onto\b""", RegexOption.IGNORE_CASE), "Lanjut ke"),
        Rule(Regex("""\bcontinue\b""", RegexOption.IGNORE_CASE), "Lanjut"),
        Rule(Regex("""\bmerge onto\b""", RegexOption.IGNORE_CASE), "Masuk ke"),
        Rule(Regex("""\bhead northeast\b""", RegexOption.IGNORE_CASE), "Arah timur laut"),
        Rule(Regex("""\bhead northwest\b""", RegexOption.IGNORE_CASE), "Arah barat laut"),
        Rule(Regex("""\bhead southeast\b""", RegexOption.IGNORE_CASE), "Arah tenggara"),
        Rule(Regex("""\bhead southwest\b""", RegexOption.IGNORE_CASE), "Arah barat daya"),
        Rule(Regex("""\bhead north\b""", RegexOption.IGNORE_CASE), "Arah utara"),
        Rule(Regex("""\bhead south\b""", RegexOption.IGNORE_CASE), "Arah selatan"),
        Rule(Regex("""\bhead east\b""", RegexOption.IGNORE_CASE), "Arah timur"),
        Rule(Regex("""\bhead west\b""", RegexOption.IGNORE_CASE), "Arah barat"),
        Rule(Regex("""\byour destination is on the left\b""", RegexOption.IGNORE_CASE), "Tujuan di kiri"),
        Rule(Regex("""\byour destination is on the right\b""", RegexOption.IGNORE_CASE), "Tujuan di kanan"),
        Rule(Regex("""\btoward\b""", RegexOption.IGNORE_CASE), "arah"),
        Rule(Regex("""\bonto\b""", RegexOption.IGNORE_CASE), "ke"),
        Rule(Regex("""\barrive at\b""", RegexOption.IGNORE_CASE), "Tiba di"),
        Rule(Regex("""\barrive\b""", RegexOption.IGNORE_CASE), "Tiba"),
        Rule(Regex("""\bETA\b"""), "Tiba"),
        Rule(Regex("""\b(\d+)\s*mins?\b""", RegexOption.IGNORE_CASE), "$1 mnt"),
        Rule(Regex("""\b(\d+)\s*hrs?\b""", RegexOption.IGNORE_CASE), "$1 jam")
    )

    private val idToEnRules = listOf(
        Rule(Regex("""\bputar balik\b""", RegexOption.IGNORE_CASE), "Make a U-turn"),
        Rule(Regex("""\bbalik arah\b""", RegexOption.IGNORE_CASE), "Make a U-turn"),
        Rule(Regex("""\bdi bundaran,\s*ambil (?:jalan )?keluar ke-(\d+)\b""", RegexOption.IGNORE_CASE), "Roundabout, exit $1"),
        Rule(Regex("""\bdi bundaran,\s*keluar ke-(\d+)\b""", RegexOption.IGNORE_CASE), "Roundabout, exit $1"),
        Rule(Regex("""\bdi bundaran\b""", RegexOption.IGNORE_CASE), "At the roundabout"),
        Rule(Regex("""\bbelok tajam (?:ke )?kiri (?:ke|menuju)\b""", RegexOption.IGNORE_CASE), "Sharp left onto"),
        Rule(Regex("""\bbelok tajam (?:ke )?kiri\b""", RegexOption.IGNORE_CASE), "Sharp left"),
        Rule(Regex("""\bbelok tajam (?:ke )?kanan (?:ke|menuju)\b""", RegexOption.IGNORE_CASE), "Sharp right onto"),
        Rule(Regex("""\bbelok tajam (?:ke )?kanan\b""", RegexOption.IGNORE_CASE), "Sharp right"),
        Rule(Regex("""\b(?:serong kiri|sedikit ke kiri) (?:ke|menuju)\b""", RegexOption.IGNORE_CASE), "Slight left onto"),
        Rule(Regex("""\b(?:serong kiri|sedikit ke kiri)\b""", RegexOption.IGNORE_CASE), "Slight left"),
        Rule(Regex("""\b(?:serong kanan|sedikit ke kanan) (?:ke|menuju)\b""", RegexOption.IGNORE_CASE), "Slight right onto"),
        Rule(Regex("""\b(?:serong kanan|sedikit ke kanan)\b""", RegexOption.IGNORE_CASE), "Slight right"),
        Rule(Regex("""\btetap di kiri\b""", RegexOption.IGNORE_CASE), "Keep left"),
        Rule(Regex("""\btetap di kanan\b""", RegexOption.IGNORE_CASE), "Keep right"),
        Rule(Regex("""\bbelok kiri ke\b""", RegexOption.IGNORE_CASE), "Turn left onto"),
        Rule(Regex("""\bbelok kiri (?:menuju|arah)\b""", RegexOption.IGNORE_CASE), "Turn left toward"),
        Rule(Regex("""\bbelok kiri\b""", RegexOption.IGNORE_CASE), "Turn left"),
        Rule(Regex("""\bbelok kanan ke\b""", RegexOption.IGNORE_CASE), "Turn right onto"),
        Rule(Regex("""\bbelok kanan (?:menuju|arah)\b""", RegexOption.IGNORE_CASE), "Turn right toward"),
        Rule(Regex("""\bbelok kanan\b""", RegexOption.IGNORE_CASE), "Turn right"),
        Rule(Regex("""\b(?:lanjutkan|lanjut|terus) lurus ke\b""", RegexOption.IGNORE_CASE), "Continue straight onto"),
        Rule(Regex("""\b(?:lanjutkan|lanjut|terus) ke\b""", RegexOption.IGNORE_CASE), "Continue onto"),
        Rule(Regex("""\bmasuk ke\b""", RegexOption.IGNORE_CASE), "Merge onto"),
        Rule(Regex("""\barah timur laut\b""", RegexOption.IGNORE_CASE), "Head northeast"),
        Rule(Regex("""\barah barat laut\b""", RegexOption.IGNORE_CASE), "Head northwest"),
        Rule(Regex("""\barah tenggara\b""", RegexOption.IGNORE_CASE), "Head southeast"),
        Rule(Regex("""\barah barat daya\b""", RegexOption.IGNORE_CASE), "Head southwest"),
        Rule(Regex("""\barah utara\b""", RegexOption.IGNORE_CASE), "Head north"),
        Rule(Regex("""\barah selatan\b""", RegexOption.IGNORE_CASE), "Head south"),
        Rule(Regex("""\barah timur\b""", RegexOption.IGNORE_CASE), "Head east"),
        Rule(Regex("""\barah barat\b""", RegexOption.IGNORE_CASE), "Head west"),
        Rule(Regex("""\btujuan di (?:sebelah )?kiri\b""", RegexOption.IGNORE_CASE), "Destination on left"),
        Rule(Regex("""\btujuan di (?:sebelah )?kanan\b""", RegexOption.IGNORE_CASE), "Destination on right"),
        Rule(Regex("""\btiba di\b""", RegexOption.IGNORE_CASE), "Arrive at"),
        Rule(Regex("""\btiba\b""", RegexOption.IGNORE_CASE), "Arrive"),
        Rule(Regex("""\b(\d+)\s*(?:mnt|menit)\b""", RegexOption.IGNORE_CASE), "$1 min"),
        Rule(Regex("""\b(\d+)\s*jam\b""", RegexOption.IGNORE_CASE), "$1 hr")
    )

    fun translate(text: String, target: AppLanguage): String {
        if (text.isBlank()) return text
        val rules = when (target) {
            AppLanguage.INDONESIAN -> enToIdRules
            AppLanguage.ENGLISH -> idToEnRules
        }
        var result = text
        for (rule in rules) {
            result = rule.regex.replace(result, rule.replacement)
        }
        return result.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString()
        }
    }
}
