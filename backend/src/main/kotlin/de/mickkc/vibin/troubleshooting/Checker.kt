package de.mickkc.vibin.troubleshooting

abstract class Checker(val name: String) {

    fun error(type: CheckResultMessageType, vararg args: String) = CheckResult(name, CheckResultState.Error, type, args.toList())
    fun warning(type: CheckResultMessageType, vararg args: String) = CheckResult(name, CheckResultState.Warning, type, args.toList())
    fun info(type: CheckResultMessageType, vararg args: String) = CheckResult(name, CheckResultState.Info, type, args.toList())
    fun success(type: CheckResultMessageType, vararg args: String) = CheckResult(name, CheckResultState.Success, type, args.toList())

    private var cached: CheckResult? = null

    open suspend fun shouldCheck() = true

    abstract suspend fun check(): CheckResult

    final suspend fun performCheck(): CheckResult? {
        if (cached == null || shouldCheck()) {
            cached = check()
        }
        return cached
    }
}