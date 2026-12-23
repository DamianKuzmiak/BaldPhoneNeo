// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

import app.baldphone.neo.features.contacts.model.PinnedContact
import app.baldphone.neo.features.home.model.HomePinItem
import app.baldphone.neo.launcher.ui.pager.HomePageItem
import app.baldphone.neo.launcher.ui.pager.buildHomePageList
import app.baldphone.neo.launcher.ui.pager.mainPageIndex

class HomePageItemTest {
    private fun pins(count: Int): List<HomePinItem> = List(count) { pin(it) }

    private fun pin(id: Int): HomePinItem =
        HomePinItem.Contact(PinnedContact(lookupKey = "key$id", name = "Name $id", photoUri = null))

    @Test
    fun noPinsGivesTilesAndMain() {
        assertEquals(
            listOf(
                HomePageItem.Page2,
                HomePageItem.Main
            ),
            buildHomePageList(emptyList())
        )
    }

    @Test
    fun eightPinsGiveOnePinsPage() {
        val pages = buildHomePageList(pins(8))

        assertEquals(3, pages.size)
        assertEquals(HomePageItem.Page3(0, pins(8)), pages[2])
    }

    @Test
    fun ninePinsGiveTwoPinsPages() {
        val allPins = pins(9)
        val pages = buildHomePageList(allPins)

        assertEquals(4, pages.size)
        assertEquals(HomePageItem.Page3(0, allPins.take(8)), pages[2])
        assertEquals(HomePageItem.Page3(1, allPins.drop(8)), pages[3])
    }

    @Test
    fun mainPageFollowsTilesPage() {
        assertEquals(1, mainPageIndex(buildHomePageList(pins(9))))
    }

    @Test
    fun hiddenTilesPageMovesMainPageToStart() {
        val pages = buildHomePageList(pins(3), showPage2 = false)

        assertEquals(
            listOf(
                HomePageItem.Main,
                HomePageItem.Page3(0, pins(3))
            ),
            pages
        )
        assertEquals(0, mainPageIndex(pages))
    }

    @Test
    fun hiddenPinsPagesRemoveAllPinsPages() {
        assertEquals(
            listOf(
                HomePageItem.Page2,
                HomePageItem.Main
            ),
            buildHomePageList(pins(20), showPage3 = false)
        )
    }

    @Test
    fun hidingBothLeavesOnlyMainPage() {
        val pages = buildHomePageList(pins(20), showPage2 = false, showPage3 = false)

        assertEquals(listOf(HomePageItem.Main), pages)
        assertEquals(0, mainPageIndex(pages))
    }
}
