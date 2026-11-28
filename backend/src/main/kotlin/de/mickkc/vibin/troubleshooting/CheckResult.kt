package de.mickkc.vibin.troubleshooting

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
    DbUpToDate
}

data class CheckResult(
    val name: String,
    val state: CheckResultState,
    val type: CheckResultMessageType,
    val args: List<String>
)
