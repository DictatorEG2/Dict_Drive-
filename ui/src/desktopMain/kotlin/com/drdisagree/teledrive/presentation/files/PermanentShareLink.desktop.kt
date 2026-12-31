package com.drdisagree.teledrive.presentation.files

actual suspend fun createPermanentShareLink(
    name: String,
    mimeType: String,
    sizeBytes: Long,
    telegramUsername: String,
    messageId: String
): String = error("Permanent HTTPS sharing is available in the Android app.")
