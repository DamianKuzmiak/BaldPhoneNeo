package app.baldphone.neo.features.contacts.model

/**
 * Minimal projection of a contact pinned to the Home Screen.
 */
data class PinnedContact(
    val lookupKey: String,
    val name: String?,
    val photoUri: String?
)
