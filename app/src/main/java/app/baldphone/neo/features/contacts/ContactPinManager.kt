// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.features.contacts

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.provider.ContactsContract
import android.util.Log

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext

import app.baldphone.neo.data.PrefKeys
import app.baldphone.neo.data.Prefs
import app.baldphone.neo.features.contacts.data.source.ContactReader
import app.baldphone.neo.features.contacts.model.PinnedContact
import app.baldphone.neo.permissions.PermissionRepository
import app.baldphone.neo.utils.hasPermission

/**
 * Manages pinning contacts to the Home Screen (HomePage3).
 */
class ContactPinManager(context: Context) {
    private val appContext = context.applicationContext
    private val contactReader = ContactReader(appContext)

    private var pinnedKeys: List<String>
        get() = Prefs.pinnedContacts
        set(value) {
            Prefs.pinnedContacts = value
        }

    private val pinnedKeysFlow: Flow<List<String>> =
        callbackFlow {
            val prefs = appContext.getSharedPreferences(PrefKeys.PREFS_NAME, Context.MODE_PRIVATE)

            trySend(pinnedKeys)

            val listener =
                SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                    // "key == null" is sent on clear();
                    if (key == null || key == PrefKeys.KEY_PINNED_CONTACTS) {
                        Log.d(TAG, "Pinned contacts changed")
                        trySend(pinnedKeys)
                    }
                }

            prefs.registerOnSharedPreferenceChangeListener(listener)
            awaitClose {
                prefs.unregisterOnSharedPreferenceChangeListener(listener)
            }
        }.distinctUntilChanged()

    /**
     * Emits the resolved pinned contacts whenever the pinned set or the
     * [Manifest.permission.READ_CONTACTS] grant state changes.
     *
     * Missing permission yields an empty list. Contacts that no longer resolve (e.g. deleted)
     * are pruned from the store.
     */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val pinnedContactsFlow: Flow<List<PinnedContact>> =
        combine(
            pinnedKeysFlow,
            PermissionRepository.isGrantedFlow(appContext, Manifest.permission.READ_CONTACTS)
        ) { keys, _ -> keys }
            .mapLatest { keys -> resolvePinnedContacts(keys) }
            .distinctUntilChanged()
            .flowOn(Dispatchers.IO)

    /** Checks if a contact is currently pinned to the home screen. */
    fun isPinned(lookupKey: String): Boolean = pinnedKeys.contains(lookupKey)

    /** Toggles the pinned status of a contact. */
    suspend fun togglePin(lookupKey: String): Result<Boolean> =
        withContext(Dispatchers.IO) {
            runCatching {
                val isNowPinned = pinnedKeys.contains(lookupKey)
                update {
                    if (isNowPinned) it.remove(lookupKey) else it.add(lookupKey)
                }
                !isNowPinned
            }
        }

    /**
     * Resolves the given [lookupKeys] into [PinnedContact]s, sorted by display name.
     *
     * A lookup key can change when a contact is edited (e.g. renamed). Before treating a key as
     * stale we try to recover the current key via [ContactReader.resolveLatestLookupKey]. Recovered
     * keys are migrated in-place in the store. Keys that still don't resolve (deleted contacts) are
     * pruned.
     */
    private suspend fun resolvePinnedContacts(lookupKeys: List<String>): List<PinnedContact> {
        if (lookupKeys.isEmpty() || !appContext.hasPermission(Manifest.permission.READ_CONTACTS)) {
            return emptyList()
        }

        return runCatching {
            val resolved = mutableListOf<PinnedContact>()
            val migrations = linkedMapOf<String, String>()
            val staleKeys = mutableListOf<String>()

            for (lookupKey in lookupKeys) {
                queryContact(lookupKey)?.let {
                    resolved += it
                    continue
                }

                val freshKey = contactReader.resolveLatestLookupKey(lookupKey)
                val recovered = freshKey?.let(::queryContact)

                if (recovered != null) {
                    if (freshKey != lookupKey) {
                        migrations[lookupKey] = freshKey
                    }
                    resolved += recovered
                } else {
                    staleKeys += lookupKey
                }
            }

            if (migrations.isNotEmpty() || staleKeys.isNotEmpty()) {
                applyKeyChanges(migrations, staleKeys.toSet())
            }

            resolved.sortedBy { it.name }
        }.onFailure {
            Log.e(TAG, "Failed to resolve pinned contacts", it)
        }.getOrDefault(emptyList())
    }

    /** Queries a single contact by its exact lookup key, or null when it doesn't resolve. */
    private fun queryContact(lookupKey: String): PinnedContact? =
        appContext.contentResolver
            .query(
                ContactsContract.Contacts.CONTENT_URI,
                CONTACTS_PROJECTION,
                "${ContactsContract.Contacts.LOOKUP_KEY} = ?",
                arrayOf(lookupKey),
                null
            )?.use { cursor ->
                if (!cursor.moveToFirst()) {
                    return@use null
                }

                val nameIndex = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME)
                val photoIndex = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.PHOTO_URI)

                PinnedContact(
                    lookupKey = lookupKey,
                    name = cursor.getString(nameIndex),
                    photoUri = cursor.getString(photoIndex)
                )
            }

    /** Applies recovered key [renamed] (old -> new) and removes genuinely [removed] keys */
    private fun applyKeyChanges(renamed: Map<String, String>, removed: Set<String>) {
        update { currentSet ->
            val updated = LinkedHashSet<String>()
            for (key in currentSet) {
                if (key !in removed) {
                    updated.add(renamed[key] ?: key)
                }
            }
            currentSet.clear()
            currentSet.addAll(updated)
        }
    }

    private inline fun update(block: (LinkedHashSet<String>) -> Unit) {
        pinnedKeys = LinkedHashSet(pinnedKeys).apply(block).toList()
    }

    private companion object {
        private const val TAG = "ContactPinManager"

        private val CONTACTS_PROJECTION =
            arrayOf(
                ContactsContract.Contacts.LOOKUP_KEY,
                ContactsContract.Contacts.DISPLAY_NAME,
                ContactsContract.Contacts.PHOTO_URI
            )
    }
}
