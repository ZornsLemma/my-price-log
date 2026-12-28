package app.zornslemma.mypricelog.ui.common

import android.icu.text.Collator
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

// Collator creation is moderately expensive, so we cache one prototype per locale. Collator is
// mutable and not thread-safe, so callers receive a cloned instance.
//
// We intentionally cache by locale rather than maintaining a single collator tied to
// EnvironmentManager's current locale, because passing locales explicitly makes locale-aware
// behaviour visible at the call site.
object CollatorCache {
    private val map = ConcurrentHashMap<Locale, Collator>()

    fun getPrimaryStrengthCollator(locale: Locale): Collator {
        val prototype =
            map.computeIfAbsent(locale) {
                Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
            }
        return (prototype.clone() as Collator) // safe per-thread/usage copy
    }
}
