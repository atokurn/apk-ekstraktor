package com.example.apkvault.utils

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object ZipUtils {

    /**
     * Zips the specified files and a manifest file into the output stream.
     * @param filesMap Map of entry name (in ZIP) to File object on disk.
     * @param manifestContent String content of manifest.json to include in the root of the ZIP.
     * @param outputStream Target output stream for the ZIP file.
     */
    fun createApks(
        filesMap: Map<String, File>,
        manifestContent: String,
        outputStream: OutputStream
    ) {
        ZipOutputStream(BufferedOutputStream(outputStream)).use { zos ->
            // 1. Write files
            filesMap.forEach { (entryName, file) ->
                if (file.exists() && file.isFile) {
                    val entry = ZipEntry(entryName)
                    zos.putNextEntry(entry)
                    FileInputStream(file).use { fis ->
                        BufferedInputStream(fis).use { bis ->
                            bis.copyTo(zos)
                        }
                    }
                    zos.closeEntry()
                }
            }

            // 2. Write manifest.json
            val manifestEntry = ZipEntry("manifest.json")
            zos.putNextEntry(manifestEntry)
            zos.write(manifestContent.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
    }

    /**
     * Unzips the input stream into the destination directory.
     * Returns a map of entry name to the extracted File object.
     */
    fun unzip(
        inputStream: InputStream,
        destDir: File
    ): List<File> {
        if (!destDir.exists()) {
            destDir.mkdirs()
        }

        val extractedFiles = mutableListOf<File>()
        ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                // Prevent Zip Slip vulnerability
                val destFile = File(destDir, entry.name)
                val canonicalDirPath = destDir.canonicalPath
                val canonicalDestPath = destFile.canonicalPath
                if (!canonicalDestPath.startsWith(canonicalDirPath + File.separator)) {
                    throw SecurityException("Blocked Zip Slip exploit for path: " + entry.name)
                }

                if (entry.isDirectory) {
                    destFile.mkdirs()
                } else {
                    destFile.parentFile?.mkdirs()
                    FileOutputStream(destFile).use { fos ->
                        BufferedOutputStream(fos).use { bos ->
                            zis.copyTo(bos)
                        }
                    }
                    extractedFiles.add(destFile)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return extractedFiles
    }
}
