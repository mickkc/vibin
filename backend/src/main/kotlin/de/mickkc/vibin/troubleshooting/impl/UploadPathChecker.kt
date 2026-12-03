package de.mickkc.vibin.troubleshooting.impl

import de.mickkc.vibin.settings.Settings
import de.mickkc.vibin.settings.server.UploadPath
import de.mickkc.vibin.troubleshooting.CheckResult
import de.mickkc.vibin.troubleshooting.CheckResultMessageType
import de.mickkc.vibin.troubleshooting.Checker
import java.io.File

object UploadPathChecker : Checker("upload_path") {

    override suspend fun check(): CheckResult {

        val template = Settings.get(UploadPath)

        val path1 = template
            .replace("{uploaderId}", "1")
            .replace("{album}", "Album 1")
            .replace("{title}", "Track 1")
            .replace("{artist}", "Artist 1")
            .replace("{artists}", "Artist 1")
            .replace("{name}", "example1")
            .replace("{ext}", "mp3")
            .replace("{sep}", File.separator)


        val path2 = template
            .replace("{uploaderId}", "2")
            .replace("{album}", "Album 2")
            .replace("{title}", "Track 2")
            .replace("{artist}", "Artist 2")
            .replace("{artists}", "Artist 2")
            .replace("{name}", "example2")
            .replace("{ext}", "ogg")
            .replace("{sep}", File.separator)

        if (path1 == path2) {
            return error(CheckResultMessageType.UploadPathsCollide, path1, path2)
        }


        if (hasLeftoverPlaceholders(path1)) return error(CheckResultMessageType.InvalidPlaceholder, path1)
        if (hasLeftoverPlaceholders(path2)) return error(CheckResultMessageType.InvalidPlaceholder, path2)

        return success(CheckResultMessageType.UploadPathsValid)
    }

    private fun hasLeftoverPlaceholders(s: String) = s.contains('{') || s.contains('}')
}