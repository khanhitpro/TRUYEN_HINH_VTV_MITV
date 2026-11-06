package com.xiaomi.vtvmitv

data class Channel(
    val name: String,
    val streamUrls: List<String>,
    val logoUrl: String = "",
    val groupTitle: String = ""
)