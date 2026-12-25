package com.suixinting.app.net

import com.suixinting.app.data.Source
import com.suixinting.app.data.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder
import kotlin.random.Random

/** QQ 音乐 —— 公开 Web 接口 */
object QQProvider : MusicProvider {
    override val source = Source.QQ
    private const val REF = "https://y.qq.com/"

    override suspend fun search(keyword: String, limit: Int): List<Track> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(keyword, "UTF-8")
        val body = Http.get(
            "https://c.y.qq.com/soso/fcgi-bin/client_search_cp?w=$q&format=json&cr=1&new_json=1&p=1&n=$limit",
            REF
        )
        val listJson = JSONObject(body).obj("data")?.obj("song")?.arr("list")
            ?: return@withContext emptyList()
        val list = ArrayList<Track>()
        for (i in 0 until listJson.length()) {
            val s = listJson.obj(i) ?: continue
            val mid = s.str("mid")
            if (mid.isEmpty()) continue
            val albumMid = s.obj("album")?.str("mid").orEmpty()
            val cover = if (albumMid.isNotEmpty())
                "https://y.gtimg.cn/music/photo_new/T002R300x300M000$albumMid.jpg" else null
            list.add(
                Track(
                    key = "qq:$mid",
                    source = Source.QQ,
                    songId = mid,
                    title = s.str("name"),
                    artist = joinNames(s.optJSONArray("singer")),
                    album = s.obj("album")?.str("name").orEmpty(),
                    durationMs = s.optLong("interval") * 1000L,
                    cover = cover,
                    vip = s.obj("pay")?.optInt("pay_play") == 1
                )
            )
        }
        list
    }

    override suspend fun playUrl(track: Track): String? = withContext(Dispatchers.IO) {
        runCatching {
            val mid = track.songId
            val guid = Random.nextLong(1_000_000_000L, 9_000_000_000L)
            val json = """{"comm":{"cv":4747474,"ct":24,"format":"json","inCharset":"utf-8","outCharset":"utf-8","notice":0,"platform":"yqq.json","needNewCode":1,"uin":0},"req_1":{"module":"music.vkey.GetVkey","method":"UrlGetVkey","param":{"guid":"$guid","songmid":["$mid"],"songtype":[0],"uin":"0","loginflag":1,"platform":"20","filename":["C400$mid.m4a"]}}}"""
            val body = Http.postJson("https://u.y.qq.com/cgi-bin/musicu.fcg", json, REF)
            val d = JSONObject(body).obj("req_1")?.obj("data")
            val purl = d?.arr("midurlinfo")?.obj(0)?.str("purl").orEmpty()
            if (purl.isEmpty()) return@runCatching null
            val sip = d?.arr("sip")?.optString(0).orEmpty().ifEmpty { "https://dl.stream.qqmusic.qq.com/" }
            sip + purl
        }.getOrNull()
    }

    override suspend fun lyric(track: Track): String = withContext(Dispatchers.IO) {
        runCatching {
            val body = Http.get(
                "https://c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg?songmid=${track.songId}&format=json&nobase64=1",
                REF
            )
            unescapeHtml(JSONObject(body).str("lyric"))
        }.getOrDefault("")
    }

    private fun unescapeHtml(s: String): String = s
        .replace("&apos;", "'")
        .replace("&#39;", "'")
        .replace("&#58;", ":")
        .replace("&#46;", ".")
        .replace("&nbsp;", " ")
        .replace("&quot;", "\"")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
}