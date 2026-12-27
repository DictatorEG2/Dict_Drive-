package com.drdisagree.teledrive.presentation.files

import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.presentation.common.folderPathOf
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Builds a portable archive from locally available drive files.
 *
 * This is intentionally device-local: it does not publish a link or expose the owner's
 * private Telegram channel. The caller must verify every selected file is present locally.
 */
internal suspend fun createFolderShareArchive(
    files: List<DriveFile>,
    fileRepository: FileRepository,
    cacheDirectory: File
): File = withContext(Dispatchers.IO) {
    require(files.isNotEmpty()) { "Cannot share an empty folder" }

    val exportDirectory = File(cacheDirectory, "share_exports")
    check(exportDirectory.exists() || exportDirectory.mkdirs()) {
        "Could not create the temporary share directory"
    }

    // Remove only archives created by this feature, and only after they have aged out.
    val expiry = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
    exportDirectory.listFiles()
        ?.filter { it.isFile && it.name.startsWith("dict-drive-folder-") && it.lastModified() < expiry }
        ?.forEach(File::delete)

    val archive = File.createTempFile("dict-drive-folder-", ".zip", exportDirectory)
    try {
        ZipOutputStream(archive.outputStream().buffered()).use { zip ->
            files.forEach { driveFile ->
                val localPath = requireNotNull(driveFile.localPath) {
                    "A selected file is not available on this device"
                }
                val source = File(localPath)
                require(source.isFile && source.canRead()) {
                    "A selected file is missing or unreadable"
                }

                val folderPath = fileRepository.folderPathOf(driveFile.folderId)
                    .split('/')
                    .filter { it.isNotBlank() && it != "." && it != ".." }
                    .joinToString("/")
                val safeName = driveFile.name
                    .replace('/', '_')
                    .replace('\\', '_')
                    .ifBlank { "file" }
                val entryName = listOf(folderPath, safeName)
                    .filter { it.isNotBlank() }
                    .joinToString("/")

                zip.putNextEntry(ZipEntry(entryName))
                source.inputStream().buffered().use { input -> input.copyTo(zip) }
                zip.closeEntry()
            }
        }
        archive
    } catch (error: Throwable) {
        archive.delete()
        throw error
    }
}
