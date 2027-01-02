package com.drdisagree.teledrive.core.telegram

data class StorageChannel(
    val chatId: Long,
    val title: String,
    val documentCount: Int,
    val photoPath: String? = null,
    val isPublicShare: Boolean = false,
    val publicUsername: String? = null
)
