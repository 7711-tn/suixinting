package com.suixinting.app.net

import com.suixinting.app.data.Source
import com.suixinting.app.data.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** 网易云音乐 —— 公开 Web 接口 */
object NeteaseProvider : MusicProvider {
    override val source = Source.NETEASE
    private const val REF = "https://music.163.com/"

    override suspend fun search(keyword: String, limit: Int): List<Track> = withContext(Dispatchers.IO) {
        val body = Http.postForm(
            "https://music.163.com/api/search/get/web",
            mapOf("s" to keyword, "type" to "1", "limit" to limit.toString(), "offset" to "0"),
            REF
        )
        val songs = JSONObject(body).obj("result")?.arr("songs") ?: return@withContext emptyList()
        val list = ArrayList<Track>()
        for (i in 0 until songs.length()) {
            val s = songs.obj(i) ?: continue
            val id = s.optLong("id").toString()
            if (id == "0") continue
            val artist = joinNames(s.optJSONArray("artists"))
            val album = s.obj("album")?.str("name").orEmpty()
            list.add(
                Track(
                    key = "netease:$id",
                    source = Source.NETEASE,
                    songId = id,
                    title = s.str("name"),
                    artist = artist,
                    album = album,
                    durationMs = s.optLong("duration"),
                    cover = null,
                    vip = s.optInt("fee") == 1
                )
            )
        }
        // 搜索接口不带封面，再批量补一下
        fillCovers(list)
    }

    private fun fillCovers(list: List<Track>): List<Track> {
        if (list.isEmpty()) return list
        return runCatching {
            val ids = list.joinToString(",") { it.songId }
            val body = Http.get("https://music.163.com/api/song/detail?ids=[$ids]", REF)
            val arr = JSONObject(body).arr("songs") ?: return list
            val map = HashMap<String, String>()
            for (i in 0 until arr.length()) {
                val o = arr.obj(i) ?: continue
                val url = o.obj("album")?.str("picUrl").orEmpty()
                if (url.isNotEmpty()) map[o.str("id")] = url
            }
            list.map { t -> map[t.songId]?.let { t.copy(cover = it) } ?: t }
        }.getOrDefault(list)
    }

    override suspend fun playUrl(track: Track): String? = withContext(Dispatchers.IO) {
        val id = track.songId
        val apiUrl = runCatching {
            val body = Http.get(
                "https://music.163.com/api/song/enhance/player/url/v1?ids=%5B$id%5D&level=standard&encodeType=mp3",
                REF
            )
            JSONObject(body).arr("data")?.obj(0)?.str("url").orEmpty()
        }.getOrDefault("")
        if (apiUrl.isNotEmpty()) return@withContext apiUrl

        val outer = "https://music.163.com/song/media/outer/url?id=$id.mp3"
        if (Http.probeAudio(outer, REF)) outer else null
    }

    override suspend fun lyric(track: Track): String = withContext(Dispatchers.IO) {
        runCatching {
            val body = Http.get(
                "https://music.163.com/api/song/lyric?id=${track.songId}&lv=1&kv=1&tv=-1",
                REF
            )
            JSONObject(body).obj("lrc")?.str("lyric").orEmpty()
        }.getOrDefault("")
    }

    /** 热歌榜 */
    override suspend fun hotSongs(): List<Track> = withContext(Dispatchers.IO) {
        runCatching {
            val body = Http.get("https://music.163.com/api/v6/playlist/detail?id=3778678&n=60", REF)
            val tracks = JSONObject(body).obj("playlist")?.arr("tracks") ?: return@runCatching emptyList()
            val list = ArrayList<Track>()
            for (i in 0 until tracks.length()) {
                val t = tracks.obj(i) ?: continue
                val id = t.optLong("id").toString()
                val ar = t.optJSONArray("ar")
                val al = t.obj("al")
                list.add(
                    Track(
                        key = "netease:$id",
                        source = Source.NETEASE,
                        songId = id,
                        title = t.str("name"),
                        artist = joinNames(ar),
                        album = al?.str("name").orEmpty(),
                        durationMs = t.optLong("dt"),
                        cover = al?.str("picUrl")?.ifEmpty { null },
                        vip = t.optInt("fee") == 1
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }
}