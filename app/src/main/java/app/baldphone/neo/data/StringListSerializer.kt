package app.baldphone.neo.data

/**
 * Encodes an ordered list of strings into a single string for SharedPreferences storage.
 *
 * Format: one entry per line (`\n`-separated). The order of lines is preserved, blank entries are
 * dropped and duplicates are removed keeping the first occurrence.
 *
 * Entries themselves must not contain newlines.
 */
internal object StringListSerializer {
    private const val ENTRY_SEPARATOR = '\n'

    fun encode(values: List<String>): String = values.joinToString(ENTRY_SEPARATOR.toString())

    fun decode(value: String?): List<String> {
        if (value.isNullOrEmpty()) return emptyList()
        return value
            .split(ENTRY_SEPARATOR)
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()
    }
}
