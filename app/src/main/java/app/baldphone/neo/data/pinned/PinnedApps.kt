package app.baldphone.neo.data.pinned

/**
 * A single entry pinned to the home screen.
 *
 * @property key Stable identifier of the pinned entry. One of:
 * - `"predefined:<id>"` for predefined (built-in) apps. The id never changes
 * - `"<package>/<class>"` (flattened component name) for installed apps.
 * @property userId Serial number of the user profile the app belongs to (0 for the main profile).
 */
data class PinnedApp(
    val key: String,
    val userId: Long = 0L
)

/**
 * Encodes an ordered list of [PinnedApp] into a single string stored in SharedPreferences.
 *
 * Format: one entry per line, each entry is `"$key#$userId"`.
 * The order of lines is the display order of the pinned apps.
 */
internal object PinnedAppsSerializer {
    private const val ENTRY_SEPARATOR = '\n'
    private const val USER_SEPARATOR = '#'

    fun encode(apps: List<PinnedApp>): String =
        apps.joinToString(ENTRY_SEPARATOR.toString()) { "${it.key}$USER_SEPARATOR${it.userId}" }

    fun decode(value: String?): List<PinnedApp> {
        if (value.isNullOrEmpty()) return emptyList()
        return value
            .split(ENTRY_SEPARATOR)
            .mapNotNull(::decodeEntry)
            .distinct()
    }

    private fun decodeEntry(line: String): PinnedApp? {
        val entry = line.trim()
        val separatorIndex = entry.lastIndexOf(USER_SEPARATOR)
        if (separatorIndex <= 0) return null

        val key = entry.substring(0, separatorIndex)
        val userId = entry.substring(separatorIndex + 1).toLongOrNull()
        return userId?.let { PinnedApp(key, it) }
    }
}
