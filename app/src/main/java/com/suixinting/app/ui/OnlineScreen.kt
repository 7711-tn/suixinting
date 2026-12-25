package com.suixinting.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suixinting.app.data.Source
import com.suixinting.app.player.PlayerViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun OnlineScreen(onlineVm: OnlineViewModel, playerVm: PlayerViewModel, onMenu: () -> Unit) {
    val st by onlineVm.state.collectAsState()
    val pState by playerVm.state.collectAsState()
    var query by remember { mutableStateOf("") }
    val kb = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) { onlineVm.loadHot() }

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("在线听", onMenu)

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = { Text("搜歌名 / 歌手 / 「抖音热歌」") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                androidx.compose.material3.IconButton(onClick = {
                    kb?.hide()
                    onlineVm.search(query)
                }) {
                    Icon(Icons.Rounded.Search, contentDescription = "搜索")
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                kb?.hide()
                onlineVm.search(query)
            })
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(Source.NETEASE, Source.KUGOU, Source.QQ).forEach { src ->
                FilterChip(
                    selected = src in st.sources,
                    onClick = { onlineVm.toggleSource(src) },
                    label = { Text(src.label) }
                )
            }
            listOf("抖音热歌", "抖音翻唱", "DJ版", "经典老歌", "网络热歌").forEach { k ->
                AssistChip(
                    onClick = {
                        query = k
                        kb?.hide()
                        onlineVm.search(k)
                    },
                    label = { Text("#$k") }
                )
            }
        }

        when {
            st.searching -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            st.results.isNotEmpty() -> {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 12.dp)) {
                    item {
                        Text(
                            "「${st.query}」· ${st.results.size} 首",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                    itemsIndexed(st.results) { i, t ->
                        TrackRow(t, active = pState.current?.key == t.key) {
                            playerVm.playFrom(st.results, i)
                        }
                    }
                }
            }

            st.message != null && st.query.isNotBlank() -> EmptyBox("🙈", st.message ?: "", "换个关键词试试～")

            else -> {
                if (st.hotLoading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 12.dp)) {
                        item {
                            Text(
                                "网易云热歌榜 · ${st.hot.size} 首",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                        itemsIndexed(st.hot) { i, t ->
                            TrackRow(t, active = pState.current?.key == t.key) {
                                playerVm.playFrom(st.hot, i)
                            }
                        }
                    }
                }
            }
        }
    }
}