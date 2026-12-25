package com.suixinting.app.net

import com.suixinting.app.data.Source
import com.suixinting.app.data.Track
import org.json.JSONArray
import org.json.JSONObject

/** 在线音源统一接口：搜索 / 取播放地址 / 取歌词 / 热歌 */
interface MusicProvider {
    val source: Source
    suspend fun search(keyword: String, limit: Int = 30): List<Track>
    suspend fun playUrl(track: Track): String?
    suspend fun lyric(track: Track): String
    suspend fun hotSongs(): List<Track> = emptyList()
}

object Providers {
    val all: List<MusicProvider> = listOf(NeteaseProvider, KugouProvider, QQProvider)
    fun of(source: Source): MusicProvider? = all.firstOrNull { it.source == source }
}

/* ---------- JSON 小工具（Android 自带 org.json） ---------- */

/** JSONObject.optString 会把 JSON null 变成 "null"，统一清掉 */
internal fun JSONObject.str(name: String): String {
    val v = opt(name)
    return if (v == null || v == JSONObject.NULL) "" else v.toString()
}

internal fun JSONArray.obj(i: Int): JSONObject? = optJSONObject(i)

internal fun JSONObject.obj(name: String): JSONObject? = optJSONObject(name)

internal fun JSONObject.arr(name: String): JSONArray? = optJSONArray(name)

/** 把 [{"name":"A"},{"name":"B"}] 拼成 "A / B" */
internal fun joinNames(arr: JSONArray?): String {
    if (arr == null) return ""
    val names = ArrayList<String>()
    for (i in 0 until arr.length()) {
        val n = arr.optJSONObject(i)?.str("name").orEmpty()
        if (n.isNotEmpty()) names.add(n)
    }
    return names.joinToString(" / ")
}