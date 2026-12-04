package com.openflow.android

import org.junit.Assert.assertEquals
import org.junit.Test

class KeyboardSpaceTest {
    @Test fun noKeyboardKeepsTheTabsAboveTheNavigationBar() {
        assertEquals(KeyboardSpace.Layout(tabsShown = true, tabsPadding = 48, pagePadding = 0), KeyboardSpace.layout(navBar = 48, ime = 0))
    }

    @Test fun keyboardHidesTheTabsAndLiftsThePageAboveIt() {
        // The keyboard inset already includes the navigation bar under it.
        assertEquals(KeyboardSpace.Layout(tabsShown = false, tabsPadding = 0, pagePadding = 900), KeyboardSpace.layout(navBar = 48, ime = 900))
    }

    @Test fun keyboardInsetNoTallerThanTheBarIsNoKeyboard() {
        // Some phones report the navigation bar height as the keyboard inset while it is closed.
        assertEquals(KeyboardSpace.Layout(tabsShown = true, tabsPadding = 48, pagePadding = 0), KeyboardSpace.layout(navBar = 48, ime = 48))
    }

    @Test fun olderAndroidReportsTheKeyboardInsideTheSystemInset() {
        // Before Android 11: system inset 948 with a stable (bar) inset of 48 = a 900 px keyboard.
        assertEquals(KeyboardSpace.layout(navBar = 48, ime = 948), KeyboardSpace.fromLegacy(systemBottom = 948, stableBottom = 48))
        assertEquals(KeyboardSpace.layout(navBar = 48, ime = 0), KeyboardSpace.fromLegacy(systemBottom = 48, stableBottom = 48))
    }
}
