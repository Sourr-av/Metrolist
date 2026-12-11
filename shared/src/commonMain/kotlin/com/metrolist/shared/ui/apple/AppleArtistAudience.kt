package com.metrolist.shared.ui.apple

import com.metrolist.shared.utils.parseAudienceCount
import kotlin.math.roundToLong

/** Format only understood monthly-listener counts. Unknown/localized units keep their source text. */
internal fun artistMonthlyListenersInMillions(raw: String?): String? {
    val count = parseAudienceCount(raw)?.text ?: return null
    val normalized = count.lowercase().replace(Regex("""\p{Cf}"""), "")
        .replace(Regex("""\s+monthly\s+(?:listeners|audience)\s*$"""), "").trim()
    val match = Regex("""^([0-9][0-9.,'’\p{Zs}\s]*?)\s*([a-z]+)?\.?$""").matchEntire(normalized) ?: return null
    val number = match.groupValues[1].replace(Regex("""[\p{Zs}\s'’]"""), "")
    val unit = match.groupValues[2]
    val multiplier = when (unit) {
        "" -> 1.0
        "k" -> 1_000.0
        "m", "mln", "mio", "mn" -> 1_000_000.0
        "b", "bn" -> 1_000_000_000.0
        "t" -> 1_000_000_000_000.0
        "lakh", "lakhs", "lac" -> 100_000.0
        "crore", "crores", "cr" -> 10_000_000.0
        else -> return null
    }
    val value = if (unit.isEmpty()) {
        // Whole people only: plain digits, consistent thousands groups, or Indian digit grouping.
        if (!Regex("""(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+|[0-9]{1,3}(?:\.[0-9]{3})+|[0-9]{1,2}(?:,[0-9]{2})+,[0-9]{3})""").matches(number)) return null
        number.replace(",", "").replace(".", "").toDoubleOrNull()
    } else {
        // Compact counts use a decimal dot/comma. Do not guess ambiguous grouping/precision.
        if (!Regex("""[0-9]+(?:[.,][0-9]{1,2})?""").matches(number)) return null
        number.replace(',', '.').toDoubleOrNull()
    } ?: return null
    val millions = value * multiplier / 1_000_000.0
    if (!millions.isFinite() || millions < 0 || millions > Long.MAX_VALUE / 100.0) return null
    if (millions > 0 && millions < 0.01) return "<0.01"
    val hundredths = (millions * 100).roundToLong()
    val fraction = (hundredths % 100).toString().padStart(2, '0').trimEnd('0')
    return (hundredths / 100).toString() + if (fraction.isNotEmpty()) ".$fraction" else ""
}
