// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.ui

import android.content.res.Configuration
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup

import androidx.core.view.isInvisible

import coil3.load
import coil3.request.error
import coil3.request.fallback

import app.baldphone.neo.R
import app.baldphone.neo.databinding.ViewHomePage3Binding
import app.baldphone.neo.extensions.applyTopBarInsets
import app.baldphone.neo.features.contacts.model.PinnedContact
import app.baldphone.neo.features.contacts.ui.details.ContactDetailsActivity
import app.baldphone.neo.features.home.model.HomePinItem
import app.baldphone.neo.launcher.apps.AppIconBinder
import app.baldphone.neo.launcher.apps.data.db.AppEntry
import app.baldphone.neo.utils.startComponentName

import com.bald.uriah.baldphone.views.home.HomeView

/** A single Home Screen page with pinned apps and contacts. */
@Suppress("ViewConstructor")
class HomePage3(homeScreen: HomeScreenActivity) : HomeView(homeScreen, homeScreen) {
    // Assigned in onCreateView!
    private lateinit var slots: List<HomeTileView>

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup): View {
        val binding = ViewHomePage3Binding.inflate(inflater, container, false)

        slots =
            listOf(
                binding.a00,
                binding.a10,
                binding.a01,
                binding.a11,
                binding.a02,
                binding.a12,
                binding.a03,
                binding.a13
            )

        if (context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            binding.root.applyTopBarInsets()
        }

        return binding.root
    }

    fun populate(index: Int) {
        val adapter = homeScreen.baldPagerAdapter ?: return
        val pageItems = adapter.pinnedList.drop(AMOUNT_PER_PAGE * index).take(AMOUNT_PER_PAGE)

        pageItems.forEachIndexed { i, item ->
            val view = slots[i]
            when (item) {
                is HomePinItem.App -> view.bindApp(item.appEntry)
                is HomePinItem.Contact -> view.bindContact(item.pinnedContact)
            }
            view.isInvisible = false
        }
    }

    fun recycle() {
        slots.forEach { view ->
            view.reset()
            view.isInvisible = true
        }
    }

    private fun HomeTileView.bindApp(appEntry: AppEntry) {
        setTitle(appEntry.label)
        AppIconBinder.loadPic(appEntry, iconView)
        setOnClickListener {
            it.context.startComponentName(appEntry)
        }
    }

    private fun HomeTileView.bindContact(contact: PinnedContact) {
        setTitle(contact.name)
        iconView.load(contact.photoUri) {
            error(R.drawable.face_on_button)
            fallback(R.drawable.face_on_button)
        }
        setOnClickListener {
            ContactDetailsActivity.openContact(it.context, contact.lookupKey, true)
        }
    }

    companion object {
        const val AMOUNT_PER_PAGE = 8
    }
}
