package com.suixinting.app.net

import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/** 简单的同步 HTTP 封装（调用方负责放到 IO 线程） */
object Http {
    private const val UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    fun get(url: String, referer: String? = null): String {
        val b = Request.Builder().url(url).header("User-Agent", UA)
        if (referer != null) b.header("Referer", referer)
        client.newCall(b.build()).execute().use { resp ->
            val body = resp.body?.string() ?: ""
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return body
        }
    }

    fun postForm(url: String, form: Map<String, String>, referer: String? = null): String {
        val fb = FormBody.Builder()
        for ((k, v) in form) fb.add(k, v)
        val b = Request.Builder().url(url).header("User-Agent", UA).post(fb.build())
        if (referer != null) b.header("Referer", referer)
        client.newCall(b.build()).execute().use { resp ->
            val body = resp.body?.string() ?: ""
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return body
        }
    }

    fun postJson(url: String, json: String, referer: String? = null): String {
        val b = Request.Builder().url(url).header("User-Agent", UA)
            .post(json.toRequestBody("application/json; charset=utf-8".toMediaType()))
        if (referer != null) b.header("Referer", referer)
        client.newCall(b.build()).execute().use { resp ->
            val body = resp.body?.string() ?: ""
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return body
        }
    }

    /** 探测一个地址是不是真的音频（跟随重定向，只取 1 字节） */
    fun probeAudio(url: String, referer: String? = null): Boolean = runCatching {
        val b = Request.Builder().url(url).header("User-Agent", UA).header("Range", "bytes=0-0")
        if (referer != null) b.header("Referer", referer)
        client.newCall(b.build()).execute().use { resp ->
            if (!resp.isSuccessful) return false
            val ct = resp.header("Content-Type").orEmpty()
            ct.startsWith("audio", true) || ct.contains("octet-stream", true) || ct.contains("mpegurl", true)
        }
    }.getOrDefault(false)
}