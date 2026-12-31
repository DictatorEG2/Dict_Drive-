package com.drdisagree.teledrive.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

fun interface FileSharer {

    fun share(paths: List<String>, mimeType: String, chooserTitle: String)

    /** Shares a plain HTTPS link using the platform share sheet when available. */
    fun shareText(text: String, chooserTitle: String) = Unit
}

val LocalFileSharer = staticCompositionLocalOf<FileSharer> {
    error("FileSharer is not provided")
}
