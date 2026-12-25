package com.suixinting.app.data

import android.content.Context
import com.suixinting.app.net.NeteaseProvider
import com.suixinting.app.net.Providers
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** 歌词获取：在线歌走对应音源；本地歌优先找同名 .lrc，没有再拿歌名去网易云搜一个 */
object LyricsRepository {
    private val cache = ConcurrentHashMap<String, String>()

    suspend fun get(ctx: Context, t: Track): String {
        cache[t.key]?.let { return it }
        val raw = runCatching {
            if (t.source == Source.LOCAL) {
                localLrc(t).ifBlank { onlineFallback(t) }
            } else {
                Providers.of(t.source)?.lyric(t).orEmpty()
            }
        }.getOrDefault("")
        cache[t.key] = raw
        return raw
    }

    private fun localLrc(t: Track): String {
        val p = t.path ?: return ""
        val f = File(p)
        val lrc = File(f.parentFile, f.nameWithoutExtension + ".lrc")
        if (lrc.exists() && lrc.canRead()) {
            return runCatching { lrc.readText() }.getOrDefault("")
        }
        return ""
    }

    private suspend fun onlineFallback(t: Track): String {
        return runCatching {
            val q = listOf(t.title, t.artist).filter { it.isNotBlank() }.joinToString(" ")
            val hit = NeteaseProvider.search(q, 1).firstOrNull() ?: return ""
            NeteaseProvider.lyric(hit)
        }.getOrDefault("")
    }
}