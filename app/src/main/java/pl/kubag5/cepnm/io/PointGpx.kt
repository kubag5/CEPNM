package pl.kubag5.cepnm.io

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import pl.kubag5.cepnm.data.Point
import java.io.StringReader

object PointGpx {
    fun encode(points: List<Point>): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<gpx version=\"1.1\" creator=\"CEPNM\">\n")
        points.forEach { p ->
            sb.append("  <wpt lat=\"").append(p.lat).append("\" lon=\"").append(p.lon).append("\">\n")
            sb.append("    <name>").append(escapeXml(p.title)).append("</name>\n")
            sb.append("    <desc>").append(escapeXml(p.description)).append("</desc>\n")
            sb.append("    <extensions>\n")
            sb.append("      <category>").append(escapeXml(p.category)).append("</category>\n")
            if (!p.address.isNullOrBlank()) {
                sb.append("      <address>").append(escapeXml(p.address)).append("</address>\n")
            }
            sb.append("      <createdAt>").append(p.createdAt).append("</createdAt>\n")
            sb.append("    </extensions>\n")
            sb.append("  </wpt>\n")
        }
        sb.append("</gpx>\n")
        return sb.toString()
    }

    fun decode(text: String): List<Point> {
        val points = mutableListOf<Point>()
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(StringReader(text))

        var event = parser.eventType
        var lat: Double? = null
        var lon: Double? = null
        var title = ""
        var desc = ""
        var category = Point.DEFAULT_CATEGORY
        var address: String? = null
        var createdAt = System.currentTimeMillis()

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "wpt" -> {
                            lat = parser.getAttributeValue(null, "lat")?.toDoubleOrNull()
                            lon = parser.getAttributeValue(null, "lon")?.toDoubleOrNull()
                            title = ""
                            desc = ""
                            category = Point.DEFAULT_CATEGORY
                            address = null
                            createdAt = System.currentTimeMillis()
                        }
                        "name" -> title = parser.nextText()
                        "desc" -> desc = parser.nextText()
                        "category" -> category = parser.nextText()
                        "address" -> address = parser.nextText()
                        "createdAt" -> createdAt = parser.nextText().toLongOrNull() ?: System.currentTimeMillis()
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "wpt") {
                        if (lat != null && lon != null) {
                            val finalTitle = title.trim().ifBlank { Point.DEFAULT_TITLE }
                            val finalCategory = category.trim().ifBlank { Point.DEFAULT_CATEGORY }
                            val finalAddress = address?.trim()?.takeIf { it.isNotBlank() }
                            points.add(
                                Point(
                                    title = finalTitle,
                                    description = desc.trim(),
                                    lat = lat!!,
                                    lon = lon!!,
                                    category = finalCategory,
                                    address = finalAddress,
                                    createdAt = createdAt
                                )
                            )
                        }
                        lat = null
                        lon = null
                    }
                }
            }
            event = parser.next()
        }
        return points
    }

    private fun escapeXml(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
