package app.baldphone.neo.features.home.model

import app.baldphone.neo.features.contacts.model.PinnedContact
import app.baldphone.neo.launcher.apps.data.db.AppEntry

/**
 * A single item pinned to the Home Screen - Page3.
 */
sealed interface HomePinItem {
    data class App(val appEntry: AppEntry) : HomePinItem

    data class Contact(val pinnedContact: PinnedContact) : HomePinItem
}
