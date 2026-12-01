package app.baldphone.neo.features.home.data

import android.content.Context

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

import app.baldphone.neo.features.contacts.ContactPinManager
import app.baldphone.neo.features.home.model.HomePinItem
import app.baldphone.neo.launcher.apps.data.AppsRepository

class HomePinsRepository(context: Context) {
    private val contactPinManager = ContactPinManager(context.applicationContext)

    /**
     * Emits the aggregated home pins whenever either source changes: pinned apps first
     * (as in the legacy), then pinned contacts sorted by name.
     */
    val homePinsFlow: Flow<List<HomePinItem>> =
        combine(
            AppsRepository.pinnedAppsFlow,
            contactPinManager.pinnedContactsFlow
        ) { apps, contacts ->
            apps.map(HomePinItem::App) + contacts.map(HomePinItem::Contact)
        }.distinctUntilChanged()
}
