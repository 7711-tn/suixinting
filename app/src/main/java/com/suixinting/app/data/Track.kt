package com.suixinting.app.data

/** 歌曲来源 */
enum class Source(val label: String) {
    LOCAL("本地"),
    NETEASE("网易云"),
    KUGOU("酷狗"),
    QQ("QQ音乐");
}

/** 一首歌（本地或在线） */
data class Track(
    /** 全局唯一 key，例如 netease:123456 / kugou:<hash> / qq:<mid> / local:<uri> */
    val key: String,
    val source: Source,
    /** 平台内 id：网易云数字 id、酷狗 hash、QQ 歌曲 mid、本地则存 uri 或路径 */
    val songId: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val durationMs: Long = 0L,
    /** 封面：网络 url、content:// 或 file:// */
    val cover: String? = null,
    /** 仅本地歌：可直接播放的 uri（content:// 或 file://） */
    val localUri: String? = null,
    /** 仅本地歌：文件路径（用来找同名 .lrc） */
    val path: String? = null,
    /** 仅供参考：该曲可能在平台需要会员 */
    val vip: Boolean = false
)