package de.mickkc.vibin.troubleshooting

import de.mickkc.vibin.dto.TroubleshootingDto

enum class CheckResultState {
    Error,
    Warning,
    Info,
    Success
}

enum class CheckResultMessageType {
    EnvironmentVariableNotSet,
    IsFileNotDir,
    NotReadable,
    NotWritable,
    NotWritableUploads,
    ReadableAndWritable,
    DoesNotExist,
    VersionCheckFailed,
    UpdateAvailable,
    NewestVersion,
    DatabaseConnectionFailed,
    DatabaseConnected,
    MigrationsFailed,
    MigrationsPending,
    DbUpToDate,
    NoExternalUrl,
    UnsupportedProtocol,
    ExternalUrlIsLocal,
    ExternalUrlInvalid,
    ExternalUrlValid,
    FreeSpaceCheckFailed,
    LowFreeStorageSpace,
    FreeStorageSpace,
    MissingOrInvalidEnv,
    EnvSuccess,
    ProgramAvailable,
    ProgramNotAvailable,
    ErrorWhileChecking,
    UploadPathsCollide,
    InvalidPlaceholder,
    UploadPathsValid
}

data class CheckResult(
    val name: String,
    val state: CheckResultState,
    val type: CheckResultMessageType,
    val args: List<String>
) {
    fun formatName(lang: String): String
        = TroubleshootingManager.translator.getTranslation(lang, "status.name.$name")

    fun formatMessage(lang: String): String
        = TroubleshootingManager.translator.getTranslation(lang, "status.${type.name.lowercase()}", *args.toTypedArray())

    fun toDto(lang: String) = TroubleshootingDto(name, state, formatName(lang), formatMessage(lang))
}