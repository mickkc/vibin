package de.mickkc.vibin.utils

import de.mickkc.vibin.config.EnvUtil
import de.mickkc.vibin.images.ImageCache
import java.io.File
import kotlin.io.path.Path

object PathUtils {

    /**
     * Gets a path for storing a thumbnail of the specified type and name.
     *
     * @param name The name of the thumbnail file.
     * @return A File object representing the path to the thumbnail.
     */
    fun getThumbnailPath(name: String): File {
        val basePath = EnvUtil.getOrError(EnvUtil.THUMBNAIL_DIR)
        return getFile(basePath, name)
    }

    /**
     * Gets a thumbnail file from a given relative path.
     *
     * @param path The relative path to the thumbnail file.
     * @return A File object representing the thumbnail file.
     */
    fun getThumbnailFileFromPath(path: String): File {
        val basePath = EnvUtil.getOrError(EnvUtil.THUMBNAIL_DIR)
        return getFile(basePath, path)
    }

    /**
     * Converts a File object to a relative track path based on the music directory.
     *
     * @param file The File object representing the track.
     * @return The relative path of the track as a String.
     */
    fun getTrackPathFromFile(file: File): String {
        val songsDir = EnvUtil.getOrError(EnvUtil.MUSIC_DIR)
        return file.toRelativeString(songsDir)
    }

    /**
     * Gets a track file from a given relative path.
     *
     * @param path The relative path of the track.
     * @return A File object representing the track file.
     */
    fun getTrackFileFromPath(path: String): File {
        val songsDir = EnvUtil.getOrError(EnvUtil.MUSIC_DIR)
        return getFile(songsDir, path)
    }

    fun getUploadFileFromPath(path: String): File {

        val uploadsPath = EnvUtil.getOrError(EnvUtil.UPLOADS_DIR)
        return getFile(uploadsPath, path)
    }

    private fun getFile(base: File, relativePath: String): File {
        val path = Path(base.absolutePath, relativePath)

        if (!path.normalize().startsWith(Path(base.absolutePath).normalize())) {
            throw SecurityException("Attempted directory traversal attack: $relativePath")
        }

        return path.toFile().also { it.parentFile.mkdirs() }
    }

    fun getDefaultImage(type: String, quality: Int): File? {

        val localFile = getThumbnailPath("default_${type}.png")
        if (!localFile.exists()) {
            val resource = this::class.java.getResource("/img/default_${type}.png") ?: return null
            resource.openStream().use { input ->
                localFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }

        return ImageCache.getImageFile(
            originalFile = localFile,
            size = quality,
            name = "default_${type}"
        )
    }

    /**
     * List of forbidden characters in file and directory names
     */
    private val forbiddenCharsInFileNames = listOf(
        '/', // Linux
        '<', '>', ':', '"', '\\', '|', '?', '*' // Windows
    )

    /**
     * List of forbidden filenames on Windows (thanks Microslop)
     */
    private val forbiddenFilenames = listOf(
        "CON", "PRN", "AUX", "NUL",
        "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
        "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9",

        ".", ".."
    )


    private fun isPrintableChar(c: Char): Boolean {
        val block = Character.UnicodeBlock.of(c)
        return !c.isISOControl()
                && c.isDefined()
                && block != null
                && block !== Character.UnicodeBlock.SPECIALS
    }


    fun sanitizePath(path: String): String {
        return path.split("/", "\\").joinToString(File.separator) { component ->
            sanitizePathComponent(component)
        }
    }

    fun sanitizePathComponent(component: String): String {
        return component.let { c ->
            return@let if (c.uppercase().substringBefore('.') in forbiddenFilenames) "_${c}" else c
        }.map { c ->
            return@map if (c in forbiddenCharsInFileNames || !isPrintableChar(c)) '_'
            else c
        }.joinToString("")
    }

    fun formatFileSize(sizeInBytes: Long): String {
        val kiloByte = 1024.0
        val megaByte = kiloByte * 1024
        val gigaByte = megaByte * 1024

        return when {
            sizeInBytes >= gigaByte -> String.format("%.2f GB", sizeInBytes / gigaByte)
            sizeInBytes >= megaByte -> String.format("%.2f MB", sizeInBytes / megaByte)
            sizeInBytes >= kiloByte -> String.format("%.2f KB", sizeInBytes / kiloByte)
            else -> "$sizeInBytes B"
        }
    }
}