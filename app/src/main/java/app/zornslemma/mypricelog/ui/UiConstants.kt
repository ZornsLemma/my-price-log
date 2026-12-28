package app.zornslemma.mypricelog.ui

import androidx.compose.ui.unit.dp

// Unicode characters expressed explicitly via variables to make it obvious where they are used
// (rather than relying on us recognising visually that we have "—" rather than "-" in a string
// literal).
const val emDash = "\u2014"
const val copyrightSymbol = "\u00a9"
const val bulletPoint = "\u2022"
const val nonBreakingSpace = "\u00a0"
const val zeroWidthSpace = "\u200b"

// Standard transition durations for the app's navigation animations. Android's system-level support
// for tweaking animation speeds means there's no need to allow these to be tweakable via Settings.
const val tweenDurationMillisEnter = 300
const val tweenDurationMillisExit = 250

// The home screen crossfades between the prices and shopping list tabs. This is deliberately
// quicker than the standard navigation transitions so that switching tabs feels immediate.
const val homeScreenTabCrossfadeDurationMillis = 120

// The shopping list highlights a just-added or just-reprioritised entry by scrolling to it and then
// pulsing its background. The pulse animates the background alpha directly (0 -> max -> 0), so the
// Animatable's value is exactly the alpha that gets drawn.
const val shoppingListPulseMaxAlpha = 0.5f
const val shoppingListPulseFadeInDurationMillis = 150
const val shoppingListPulseHoldDurationMillis = 300L
const val shoppingListPulseFadeOutDurationMillis = 1200

// We wait for the outgoing screen transition to finish before pulsing, so that it doesn't distract
// the user's attention away from the highlight.
const val shoppingListHighlightExitDelayMillis = tweenDurationMillisExit + 50L

// Since all our data is local, we generally expect to be able to respond promptly to user requests.
// Things like the dropdown they touched closing or the button they touched animating provide
// feedback that their touch has been noticed. We don't immediately show a spinner because AIUI
// "short" delays are mostly perceived as instantaneous, and if we showed a spinner (especially a
// full screen one with scrim) immediately only to remove it after 50ms, that would be jarring.
// Instead we leave the UI unaltered for spinnerDelay ms; if we complete our operations within that
// time, the user never sees a spinner. If things take longer than that, we need to do something as
// the user is not going to perceive the operation as instantaneous anyway, so we show a spinner
// until it completes. We don't update the UI until the operation completes - we acknowledge a
// user's change to a dropdown by the dropdown disappearing, but we don't want to show the new value
// in that dropdown immediately while the rest of the screen still contains data related to the old
// value. The spinner (which in this case is likely to be on a full-screen scrim) shows that the
// on-screen data is outdated, but we retain consistency. Even if the data retrieval is quicker than
// spinnerDelay ms, we don't want a janky double-update where the dropdown's content changes
// instantly then the associated data changes a few ms later.
const val spinnerDelayMillis = 200L

// This value is a trade-off between showing the user validation failures ASAP and not annoying them
// by showing transient validation failures while they are in the middle of actively editing. This
// feels reasonable-ish and we can always tweak it later.
const val defaultValidationMessageDelayMillis = 200L

// ENHANCE: If this is too long, the user can break something different, click Save again and have
// to wait until the first animation finishes. Let's start with 1000 and see how it goes.
const val errorHighlightBoxVisibleTimeMillis = 1000L

const val inputPersistenceDebounceTimeMillis = 300L

// https://m3.material.io/foundations/layout/applying-layout/compact says 16dp left and right
// margins, so let's try to follow this. That said, I've used edge-to-edge lists in some places and
// I also don't use this for the top app bar and I don't know if that's expected.
val screenHorizontalBorder = 16.dp
// ENHANCE: This is arguably misnamed; it's never applied at the very top of the screen but just
// below the top bar instead. It also tends to get used for top/bottom borders on larger "regions"
// like scrollable tab content. Not a big deal but maybe rename it regionVerticalBorder?
val screenVerticalBorder = 8.dp

// MD3 specs say there should be a 24.dp horizontal border, but this seems quite ugly. The left hand
// edge of the dialog's body controls don't line up with the close icon and the right hand edges
// don't line up with the right hand edge of the "Save" text button. Some of the screenshots in the
// documentation seem to show some but not all of these misalignments. It just feels half-baked and
// inconsistent so I'm going to go with this.
val fullScreenDialogHorizontalBorder = 16.dp

val fullScreenDialogVerticalBorder = 8.dp

// MD3 says 12.dp but MyExposedDropdownMenuBox's dropdown item text doesn't line up with the parent
// TextField text with that.
val menuLeftPadding = 16.dp
// Seems best to make the right padding symmetrical.
val menuRightPadding = menuLeftPadding

val defaultErrorHighlightOffset = 6.dp

// MD3 (while deprecating the navigation drawer anyway) says the width should be 360.dp. We don't
// properly respect that because I think it looks bad on a phone to have the drawer fill the whole
// screen, but we do respect it as far as using it as a maximum width. This will probably never kick
// in unless someone is using the app on a tablet, but still.
val maxNavigationDrawerWidth = 360.dp

// MD3 standard values
val oneLineListItemHeight = 56.dp
val listItemHorizontalPadding = 16.dp
val buttonIconTextSpacing = 8.dp

// This height is used (possibly adjusted to allow for additional container padding) for dummy items
// at the end of lists on screens with a FAB, in order to allow the user to scroll the last item of
// the list high enough to avoid part of it being covered by the FAB.
val dummyListItemHeightForFloatingActionButton = 88.dp

// These arbitrary lengths apply to the UI only (not the database) and are just intended to stop the
// user typing insane amounts of text into TextFields and breaking layouts. They may need to be
// tweaked later.
const val maxDataSetNameLength = 32
const val maxItemNameLength = 32
const val maxSourceNameLength = 32
const val maxNotesLength = 1024
const val maxSearchLength = 32

// Above this many crossed-off items, the "delete crossed-off items" confirmation dialog shows a
// count instead of listing the names, so that the dialog stays a manageable size. The number is a
// tunable guess rather than a measured value: product names are short enough to usually fit on one
// line, so this many names normally fit on a phone at the default font size. The dialog's list is
// still scrollable as an emergency fallback for extreme cases (very large fonts, long names).
const val maxCrossedOffItemsShownInDeleteDialog = 7

// 11 is a bit arbitrary but we're just trying to avoid the user filling the TextField with hundreds
// of characters of junk and breaking the screen layout badly. 11 is pretty generous as it allows
// just under a million with two decimal places and a (manually entered) thousands separator, so we
// could tighten this up a bit if desirable.
const val maxDecimalLength = 11

const val storePriceGridLeftColumnWeight = 0.5f
const val storePriceGridRightColumnWeight = 0.5f
val storePriceGridGutterWidth = 4.dp
