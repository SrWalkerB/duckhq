package dev.srwalkerb.duckhq.data.metadata

data class ParsedName(
    val series: String,
    val number: String?,
    val year: Int?,
    val group: String?,
)

/**
 * Extrai série, número, ano e grupo de scan do nome do arquivo.
 * Ex.: "[MultiversoHQ.com]Guerras_Secretas_01[2015].cbz" -> Guerras Secretas, 1, 2015, MultiversoHQ.com
 */
object FilenameParser {
    private val knownExt = Regex("""\.(cbz|cbr|cb7|zip|rar|pdf|epub)$""", RegexOption.IGNORE_CASE)
    private val brackets = Regex("""[\[({]([^\])}]*)[\])}]""")
    private val yearRegex = Regex("""^((?:19|20)\d{2})(?:\s*-\s*(?:(?:19|20)?\d{2})?)?$""")
    private val ignoredTags = setOf(
        "digital", "c2c", "webrip", "web", "hd", "hq", "scan", "scans", "pt-br", "ptbr", "pt", "br",
        "español", "espanol", "english", "eng", "completo", "complete", "color", "colorido",
    )
    private val hashNumber = Regex("""#\s*(\d+(?:[.,]\d+)?)""")
    private val trailingNumber = Regex("""(?:^|[\s\-–])(\d{1,4}(?:[.,]\d+)?)(?:\s*-\s*\d{1,4})?\s*$""")
    private val keywordNumber = Regex(
        """(?i)(?:^|\s)(?:n[º°o]\.?|ed(?:i[cç][aã]o)?\.?|issue|cap(?:[ií]tulo)?\.?|ch(?:apter)?\.?|vol(?:ume)?\.?|v)\s*(\d{1,4}(?:[.,]\d+)?)(?=\s|$)"""
    )

    private val trailingKeyword = Regex(
        """(?i)\s+(?:n[º°o]\.?|ed(?:i[cç][aã]o)?\.?|issue|cap(?:[ií]tulo)?\.?|ch(?:apter)?\.?)$"""
    )

    fun parse(fileName: String): ParsedName {
        var s = knownExt.replace(fileName.trim(), "")
        var year: Int? = null
        var group: String? = null

        brackets.findAll(s).forEach { m ->
            val content = m.groupValues[1].trim()
            val y = yearRegex.matchEntire(content)
            when {
                y != null -> if (year == null) year = y.groupValues[1].toInt()
                content.isEmpty() -> Unit
                content.lowercase() in ignoredTags -> Unit
                group == null && content.any { it.isLetter() } -> group = content
            }
        }
        s = brackets.replace(s, " ")
        s = s.replace('_', ' ')
        if (!s.contains(' ')) s = s.replace('.', ' ')
        s = s.replace(Regex("""\s+"""), " ").trim()

        var number: String? = null
        val match = hashNumber.find(s) ?: trailingNumber.find(s) ?: keywordNumber.find(s)
        if (match != null) {
            val raw = match.groupValues[1].replace(',', '.')
            val asInt = raw.toIntOrNull()
            if (raw.length == 4 && asInt != null && asInt in 1900..2100 && year == null && match.range.first > 0) {
                year = asInt
            } else {
                number = normalizeNumber(raw)
            }
            s = s.removeRange(match.range)
        }

        var series = s.replace(Regex("""\s+"""), " ").trim().trim('-', '–', ':', '.', ' ').trim()
        series = trailingKeyword.replace(series, "").trim()
        if (series.isEmpty()) series = knownExt.replace(fileName, "").trim()
        if (series == series.lowercase()) series = series.split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.titlecase() } }

        return ParsedName(series = series, number = number, year = year, group = group)
    }

    fun normalizeNumber(raw: String): String {
        val parts = raw.split('.')
        val int = parts[0].trimStart('0').ifEmpty { "0" }
        return if (parts.size > 1 && parts[1].trimEnd('0').isNotEmpty()) "$int.${parts[1].trimEnd('0')}" else int
    }

    fun numberSort(number: String?): Double = number?.toDoubleOrNull() ?: Double.MAX_VALUE
}
