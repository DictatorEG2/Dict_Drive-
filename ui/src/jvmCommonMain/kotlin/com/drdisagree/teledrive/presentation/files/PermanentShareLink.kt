package com.drdisagree.teledrive.presentation.files

/**
 * Creates a permanent HTTPS share record in the Dict_Drive Firestore project.
 * The file itself remains in the configured public Telegram channel.
 */
expect suspend fun createPermanentShareLink(
    name: String,
    mimeType: String,
    sizeBytes: Long,
    telegramUsername: String,
    messageId: String
): String
