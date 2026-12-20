package dev.srwalkerb.duckhq.data.metadata

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

/** Campos do ComicInfo.xml (padrão ComicRack) que o app usa. */
data class ComicInfo(
    val series: String? = null,
    val number: String? = null,
    val year: Int? = null,
    val writer: String? = null,
    val artist: String? = null,
    val summary: String? = null,
)

object ComicInfoParser {
    fun parse(xml: String): ComicInfo? = runCatching {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))
        val values = HashMap<String, String>()
        var tag: String? = null
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                XmlPullParser.START_TAG -> tag = parser.name
                XmlPullParser.TEXT -> tag?.let { t -> parser.text?.trim()?.takeIf { it.isNotEmpty() }?.let { values[t] = it } }
                XmlPullParser.END_TAG -> tag = null
            }
        }
        ComicInfo(
            series = values["Series"],
            number = values["Number"]?.let { FilenameParser.normalizeNumber(it.replace(',', '.')) },
            year = values["Year"]?.toIntOrNull(),
            writer = values["Writer"],
            artist = values["Penciller"] ?: values["Artist"],
            summary = values["Summary"],
        )
    }.getOrNull()
}
