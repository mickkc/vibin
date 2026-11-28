package de.mickkc.vibin.troubleshooting.impl.serverversion

import kotlinx.serialization.Serializable

@Serializable
data class ForgejoRelease(
    val name: String,
    val html_url: String,
    val prerelease: Boolean
)
