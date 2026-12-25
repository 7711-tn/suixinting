package com.suixinting.app.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import java.io.File

/**
 * 本地音乐扫描：
 *  1) MediaStore 里的全部音乐（需要「音频」权限）
 *  2) 若授予了「所有文件访问权限」，再直接扫 文档/音匣 和 Music/随心听 两个目录
 *     （音匣把解密后的歌存到 文档/音匣）
 */
object LocalLibrary {
    private val AUDIO_EXT = setOf("mp3", "flac", "wav", "ogg", "m4a", "aac", "ape", "wma", "opus")

    fun audioPermission(): String =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    fun hasAudioPermission(ctx: Context): Boolean =
        ContextCompat.checkSelfPermission(ctx, audioPermission()) == PackageManager.PERMISSION_GRANTED

    fun isAllFilesManager(ctx: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()

    fun scan(ctx: Context): List<Track> {
        val out = LinkedHashMap<String, Track>()
        if (hasAudioPermission(ctx)) runCatching { scanMediaStore(ctx, out) }
        if (isAllFilesManager(ctx)) runCatching { scanDirs(ctx, out) }
        return out.values.toList()
    }

    private fun scanMediaStore(ctx: Context, out: MutableMap<String, Track>) {
        val cols = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATA
        )
        val sel = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        ctx.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            cols,
            sel,
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val title = c.getString(1)?.takeIf { it.isNotBlank() } ?: "未知歌曲"
                val artist = clean(c.getString(2))
                val album = clean(c.getString(3))
                val duration = c.getLong(4)
                val albumId = c.getLong(5)
                val path = c.getString(6)
                if (duration < 10_000L) continue // 跳过提示音一类的短音频
                val cover = if (albumId > 0)
                    ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId).toString()
                else null
                val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id).toString()
                val t = Track(
                    key = "local:ms:$id",
                    source = Source.LOCAL,
                    songId = id.toString(),
                    title = title,
                    artist = artist,
                    album = album,
                    durationMs = duration,
                    cover = cover,
                    localUri = uri,
                    path = path
                )
                out[t.key] = t
            }
        }
    }

    private fun scanDirs(ctx: Context, out: MutableMap<String, Track>) {
        val root = Environment.getExternalStorageDirectory()
        val dirs = listOf(File(root, "Documents/音匣"), File(root, "Music/随心听"))
        val seen = out.values.map { sig(it.title, it.artist, it.durationMs) }.toMutableSet()
        for (d in dirs) {
            if (!d.exists() || !d.isDirectory) continue
            d.listFiles()?.forEach { f ->
                if (!f.isFile) return@forEach
                if (f.extension.lowercase() !in AUDIO_EXT) return@forEach
                val t = readFile(ctx, f) ?: return@forEach
                val s = sig(t.title, t.artist, t.durationMs)
                if (s !in seen) {
                    out[t.key] = t
                    seen.add(s)
                }
            }
        }
    }

    private fun readFile(ctx: Context, f: File): Track? {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(f.absolutePath)
            val title = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: f.nameWithoutExtension
            val artist = clean(
                r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?: r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_AUTHOR)
            )
            val album = clean(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM))
            val dur = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            var cover: String? = null
            val pic = r.embeddedPicture
            if (pic != null && pic.isNotEmpty()) {
                val dir = File(ctx.cacheDir, "covers").apply { mkdirs() }
                val cf = File(dir, Integer.toHexString(f.absolutePath.hashCode()) + ".img")
                if (!cf.exists()) runCatching { cf.writeBytes(pic) }
                cover = Uri.fromFile(cf).toString()
            }
            Track(
                key = "local:file:${f.absolutePath}",
                source = Source.LOCAL,
                songId = f.absolutePath,
                title = title,
                artist = artist,
                album = album,
                durationMs = dur,
                cover = cover,
                localUri = Uri.fromFile(f).toString(),
                path = f.absolutePath
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { r.release() }
        }
    }

    private fun sig(title: String, artist: String, durMs: Long) =
        (title + "|" + artist + "|" + (durMs / 1000)).lowercase()

    private fun clean(s: String?): String {
        val v = s?.trim().orEmpty()
        return if (v.equals("<unknown>", true)) "" else v
    }
}