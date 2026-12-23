// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.ui.pager

import app.baldphone.neo.features.home.model.HomePinItem

/** A single page of the Home Screen pager. */
sealed interface HomePageItem {
    data object Page2 : HomePageItem // HomePage2

    data object Main : HomePageItem // HomePage1

    data class Page3(val index: Int, val items: List<HomePinItem>) : HomePageItem // One HomePage3

    companion object {
        const val PINS_PER_PAGE = 8
    }
}

fun buildHomePageList(
    pins: List<HomePinItem>,
    showPage2: Boolean = true,
    showPage3: Boolean = true
): List<HomePageItem> =
    buildList {
        if (showPage2) add(HomePageItem.Page2)
        add(HomePageItem.Main)
        if (showPage3) {
            pins.chunked(HomePageItem.PINS_PER_PAGE).forEachIndexed { index, pageItems ->
                add(HomePageItem.Page3(index, pageItems))
            }
        }
    }

fun mainPageIndex(pages: List<HomePageItem>): Int =
    pages.indexOf(HomePageItem.Main).coerceAtLeast(0)
