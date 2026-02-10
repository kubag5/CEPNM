package pl.kubag5.cepnm.io

import pl.kubag5.cepnm.data.Point

object PointCsv {
    private val header = listOf("title", "description", "lat", "lon", "category", "address", "createdAt")

    fun encode(points: List<Point>): String {
        val sb = StringBuilder()
        sb.append(header.joinToString(",")).append("\n")
        points.forEach { p ->
            val fields = listOf(
                p.title,
                p.description,
                p.lat.toString(),
                p.lon.toString(),
                p.category,
                p.address.orEmpty(),
                p.createdAt.toString()
            )
            sb.append(fields.joinToString(",") { escape(it) }).append("\n")
        }
        return sb.toString()
    }

    fun decode(text: String): List<Point> {
        val lines = text.split("\n").map { it.trimEnd('\r') }.filter { it.isNotBlank() }
        val startIndex = if (lines.isNotEmpty() && lines[0].lowercase().startsWith("title,")) 1 else 0
        val points = mutableListOf<Point>()
        for (i in startIndex until lines.size) {
            val cols = parseCsvLine(lines[i])
            if (cols.size < 4) continue
            val title = cols.getOrNull(0)?.trim().orEmpty().ifBlank { Point.DEFAULT_TITLE }
            val desc = cols.getOrNull(1)?.trim().orEmpty()
            val lat = cols.getOrNull(2)?.trim()?.toDoubleOrNull() ?: continue
            val lon = cols.getOrNull(3)?.trim()?.toDoubleOrNull() ?: continue
            val category = cols.getOrNull(4)?.trim().orEmpty().ifBlank { Point.DEFAULT_CATEGORY }
            val address = cols.getOrNull(5)?.trim()?.takeIf { it.isNotBlank() }
            val createdAt = cols.getOrNull(6)?.trim()?.toLongOrNull() ?: System.currentTimeMillis()
            points.add(
                Point(
                    title = title,
                    description = desc,
                    lat = lat,
                    lon = lon,
                    category = category,
                    address = address,
                    createdAt = createdAt
                )
            )
        }
        return points
    }

    private fun escape(value: String): String {
        var v = value
        val needsQuotes = v.contains(',') || v.contains('"') || v.contains('\n') || v.contains('\r')
        if (v.contains('"')) {
            v = v.replace("\"", "\"\"")
        }
        return if (needsQuotes) "\"$v\"" else v
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    sb.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (c == ',' && !inQuotes) {
                result.add(sb.toString())
                sb.setLength(0)
            } else {
                sb.append(c)
            }
            i++
        }
        result.add(sb.toString())
        return result
    }
}
