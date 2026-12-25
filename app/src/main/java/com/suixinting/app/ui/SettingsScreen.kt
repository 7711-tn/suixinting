package com.suixinting.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(onMenu: () -> Unit) {
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("设置", onMenu)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp)
        ) {
            Section("本地音乐从哪儿来") {
                Line("📁 文档/音匣", "音匣解密后保存的歌都在这儿")
                Line("📁 Music/随心听", "也可以自己把歌放进这个目录")
                Line("💡 如果扫不到「文档/音匣」里的歌", "回「本地音乐」页点一下「去授权」，给它「所有文件访问权限」")
            }

            Section("在线音源") {
                Line("🎵 网易云 · 酷狗 · QQ 音乐", "用的是公开 Web 接口，搜到就能放")
                Line("🎧 标了「可能需会员」的歌", "一般拿不到播放地址，换别的版本或换个音源试试")
                Line("🔥 热门 / 翻唱", "首页是网易云热歌榜；也可以点 #抖音热歌 #抖音翻唱 这些关键词去搜")
            }

            Section("说明") {
                Line("🔒 隐私", "本地歌只在手机上读；搜索和播放时才联网，不上传任何文件")
                Line("⚖️ 声明", "本软件仅供个人学习交流使用，音乐版权归原平台所有。在线接口可能随时失效")
            }

            Section("关于") {
                Line("🎧 随心听 v1.0.0", "本地 + 在线听歌")
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { uri.openUri("https://github.com/7711-tn/suixinting") }) {
                    Text("github.com/7711-tn/suixinting", fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun Line(title: String, desc: String) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
        Text(desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}