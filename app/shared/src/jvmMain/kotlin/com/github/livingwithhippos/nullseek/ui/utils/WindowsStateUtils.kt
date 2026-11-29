package com.github.livingwithhippos.nullseek.ui.utils



/**
 * Different type of navigation supported by app depending on device size and state.
 */
enum class NullNavigationType {
    BOTTOM_NAVIGATION,
    NAVIGATION_RAIL,
    PERMANENT_NAVIGATION_DRAWER,
}

/**
 * Different position of navigation content inside Navigation Rail, Navigation Drawer depending on device size and state.
 */
enum class NullNavigationContentPosition {
    TOP,
    CENTER,
}

/**
 * App Content shown depending on device size and state.
 */
enum class NullContentType {
    SINGLE_PANE,
    DUAL_PANE,
}
