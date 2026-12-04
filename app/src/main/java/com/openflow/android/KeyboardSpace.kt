package com.openflow.android

/**
 * Room for the keyboard in the app's own screens. Plain code, unit tested. The app draws behind the system bars,
 * so it has to make space for the keyboard itself, or the keyboard covers the text box being typed in.
 */
object KeyboardSpace {
    data class Layout(val tabsShown: Boolean, val tabsPadding: Int, val pagePadding: Int)

    /** [navBar]: bottom system bar height; [ime]: keyboard inset (which already includes the bar under it), px. */
    fun layout(navBar: Int, ime: Int): Layout =
        if (ime > navBar) Layout(tabsShown = false, tabsPadding = 0, pagePadding = ime)   // keyboard open: tabs step aside
        else Layout(tabsShown = true, tabsPadding = navBar, pagePadding = 0)

    /** Before Android 11 the keyboard is inside the system inset; the stable inset is the bar alone. */
    fun fromLegacy(systemBottom: Int, stableBottom: Int): Layout =
        layout(navBar = stableBottom, ime = if (systemBottom > stableBottom) systemBottom else 0)
}
