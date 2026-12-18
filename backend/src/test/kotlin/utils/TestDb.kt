package utils

import de.mickkc.vibin.config.EnvUtil
import de.mickkc.vibin.config.allTables
import de.mickkc.vibin.config.createDefaultAdminUser
import de.mickkc.vibin.db.SessionState
import de.mickkc.vibin.module
import de.mickkc.vibin.parsing.MetadataFetchingType
import de.mickkc.vibin.repos.SessionRepo
import de.mickkc.vibin.repos.SettingsRepo
import de.mickkc.vibin.repos.UserRepo
import de.mickkc.vibin.settings.server.AlbumMetadataFetchType
import de.mickkc.vibin.settings.server.ArtistMetadataFetchType
import de.mickkc.vibin.settings.server.LyricsMetadataSource
import io.ktor.server.application.*
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.util.*

val testToken = "test-token"

fun initTestDb(tables: Array<Table> = allTables) {
    val testId = UUID.randomUUID().toString()
    Database.connect("jdbc:h2:mem:test-$testId;DB_CLOSE_DELAY=-1;", driver = "org.h2.Driver")
    transaction {
        SchemaUtils.create(*tables)
    }

    EnvUtil.addOverride(EnvUtil.DEFAULT_ADMIN_PASSWORD, "admin")
    EnvUtil.addOverride(EnvUtil.SETTINGS_ENCRYPTION_KEY, "kGMdQzMzmeRSATHkSAU7BkvqxCuFWK77OS901LgmzcA=")
    createDefaultAdminUser()

    val user = UserRepo.getById(1)!!
    SessionRepo.addSession(user, testToken, "defaultDeviceId", "Test Device", SessionState.Valid)

    SettingsRepo.updateServerSetting(AlbumMetadataFetchType, MetadataFetchingType.NONE.name)
    SettingsRepo.updateServerSetting(ArtistMetadataFetchType, MetadataFetchingType.NONE.name)
    SettingsRepo.updateServerSetting(LyricsMetadataSource, "None")

}

fun Application.testModule() {
    module()
}
