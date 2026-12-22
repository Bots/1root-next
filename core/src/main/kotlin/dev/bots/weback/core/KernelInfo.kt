package dev.bots.weback.core

data class KernelInfo(
    val release: String,
    val version: String?,
)

object KernelInfoParser {

    /**
     * Parses `/proc/version` ("Linux version <release> ... #1 SMP PREEMPT ...")
     * into the exact uname release and the version suffix used as a tie-break.
     */
    fun parseProcVersion(text: String): KernelInfo? {
        val trimmed = text.trim()
        if (!trimmed.startsWith("Linux version ")) return null
        val rest = trimmed.removePrefix("Linux version ").trim()
        if (rest.isEmpty()) return null
        val release = rest.substringBefore(' ').trim()
        if (release.isEmpty()) return null
        val hash = rest.indexOf('#')
        val version = if (hash >= 0) rest.substring(hash).trim() else null
        return KernelInfo(release, version)
    }
}
