package com.suixinting.app.data

data class LrcLine(val timeMs: Long, val text: String)

/** LRC 歌词解析（支持一行多个时间标签、[mm:ss.xx] / [mm:ss.xxx]） */
object LrcParser {
    private val timeTag = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")

    fun parse(raw: String): List<LrcLine> {
        if (raw.isBlank()) return emptyList()
        val out = ArrayList<LrcLine>()
        for (line in raw.lines()) {
            val matches = timeTag.findAll(line).toList()
            if (matches.isEmpty()) continue
            val text = timeTag.replace(line, "").trim()
            for (m in matches) {
                val min = m.groupValues[1].toLongOrNull() ?: continue
                val sec = m.groupValues[2].toLongOrNull() ?: continue
                val frac = m.groupValues[3]
                val ms = when (frac.length) {
                    0 -> 0L
                    1 -> (frac.toLongOrNull() ?: 0L) * 100L
                    2 -> (frac.toLongOrNull() ?: 0L) * 10L
                    else -> frac.take(3).toLongOrNull() ?: 0L
                }
                out.add(LrcLine((min * 60L + sec) * 1000L + ms, text))
            }
        }
        out.sortBy { it.timeMs }
        return out
    }

    /** 当前时间对应的歌词行索引（二分）；没有歌词时返回 -1 */
    fun indexAt(lines: List<LrcLine>, posMs: Long): Int {
        if (lines.isEmpty()) return -1
        var lo = 0
        var hi = lines.size - 1
        var ans = 0
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (lines[mid].timeMs <= posMs) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }
}