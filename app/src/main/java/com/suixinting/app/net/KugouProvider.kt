package com.suixinting.app.net

import android.util.Base64
import com.suixinting.app.data.Source
import com.suixinting.app.data.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder

/** 酷狗音乐 —— 公开 Web 接口 */
object KugouProvider : MusicProvider {
    override val source = Source.KUGOU
    private const val REF = "https://www.kugou.com/"
    private val tagRe = Regex("<[^>]+>")

    override suspend fun search(keyword: String, limit: Int): List<Track> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(keyword, "UTF-8")
        val url = "http://songsearch.kugou.com/song_search_v2?keyword=$q&platform=WebFilter&format=json&page=1" +
            "&pagesize=$limit&userid=-1&clientver=&tag=em&filter=2&iscorrection=1&privilege_filter=0"
        val body = Http.get(url, REF)
        val lists = JSONObject(body).obj("data")?.arr("lists") ?: return@withContext emptyList()
        val list = ArrayList<Track>()
        for (i in 0 until lists.length()) {
            val s = lists.obj(i) ?: continue
            val hash = s.str("FileHash")
            if (hash.isEmpty()) continue
            val title = tagRe.replace(s.str("SongName"), "").trim()
            list.add(
                Track(
                    key = "kugou:$hash",
                    source = Source.KUGOU,
                    songId = hash,
                    title = title,
                    artist = tagRe.replace(s.str("SingerName"), "").trim(),
                    album = tagRe.replace(s.str("AlbumName"), "").trim(),
                    durationMs = s.optLong("Duration") * 1000L,
                    cover = s.str("Image").replace("{size}", "400").ifEmpty { null },
                    vip = s.optInt("Privilege") >= 10 || s.optInt("PayType") >= 3
                )
            )
        }
        list
    }

    override suspend fun playUrl(track: Track): String? = withContext(Dispatchers.IO) {
        runCatching {
            val body = Http.get(
                "http://m.kugou.com/app/i/getSongInfo.php?cmd=playInfo&hash=${track.songId}",
                "http://m.kugou.com/"
            )
            JSONObject(body).str("url").ifEmpty { null }
        }.getOrNull()
    }

    override suspend fun lyric(track: Track): String = withContext(Dispatchers.IO) {
        runCatching {
            val s = Http.get(
                "https://krcs.kugou.com/search?ver=1&man=yes&client=mobi&hash=${track.songId}",
                REF
            )
            val c = JSONObject(s).arr("candidates")?.obj(0) ?: return@runCatching ""
            val id = c.str("id")
            val ak = c.str("accesskey")
            val d = Http.get(
                "https://lyrics.kugou.com/download?ver=1&client=pc&id=$id&accesskey=$ak&fmt=lrc&charset=utf8",
                REF
            )
            val content = JSONObject(d).str("content")
            if (content.isEmpty()) "" else String(Base64.decode(content, Base64.DEFAULT))
        }.getOrDefault("")
    }
}
