package app.zornslemma.mypricelog.common

import android.util.Log

private const val TAG = "WarningHelpers"

// This is intended for use in cases where I really don't think the fallback is necessary but
// because it's UI code, weird unexpected corner cases I overlooked feel at least slightly plausible
// and it's better to have the UI show something a bit odd rather than crashing the app.
// ENHANCE: While a bit of a generic observation, it's possible that fresh eyes or patient analysis
// on the callers of this might allow me to remove individual uses.
fun <T : Any> T?.orWarn(fallback: T, caller: String): T =
    this ?: fallback.also { Log.w(TAG, "Unexpected null in $caller, using fallback $fallback") }
