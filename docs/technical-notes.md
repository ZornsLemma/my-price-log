# Technical notes

## Overview

This document just contains a few miscellaneous technical notes including some fragmentary coding standards/conventions.

## Terminology

The user interface talks about "collections" which contain "stores" and "products". Internally, the code calls these "data sets", "sources" and "items". The idea is that the code is a bit more technically precise/abstract while the UI uses terms that fit well for the "grocery shopping" domain the user is likely to be working in. Arguably this is confusing but here we are.

## Jank, database queries and consistency

I have tried to avoid the problem of jank caused by the first few compositions of a screen waiting for asynchronous database queries to return, meaning the screen has to be drawn with no or dummy data at first. I'm constantly told by LLMs that drawing with dummy data is fine, but we can get annoying animations as things animate from their "dummy/null" state to the actual state which make the transition even more obvious, the app's UI is not particularly conducive to dummy data looking plausible (the size of on-screen components can vary with the amount of data to show).

For screens other than the home screen, we generally have the necessary data available in the previous screen and we pass it through via SharedViewModel to make it immediately avaiable. (In a few places, we do retrieve some data asynchronously but it's usually data we need for validation rather than display, and waiting a few milliseconds for it to arrive isn't noticeable in practice.)

For the home screen, we can't avoid this problem when the app has just started up. We instead take steps to avoid showing a partial UI as data is fetched and leave the screen blank for the few milliseconds while the data arrives. We use stateIn(SharingStarted.Eagerly) for the data flows on the home screen so once the data has been fetched during application startup, we have it readily avaiable during navigation around the app. We can get away with this for the home screen because it is the heart of the app and it's not wasteful to be actively collecting data updates.

Because the app is single user and all data is local, we don't have to worry too much about data changing arbitrarily in the background.

A screen typically blends together the results of multiple separate database queries, emitted via Room flows. These do not give us a referentially consistent view of the data, but in practice it doesn't matter. Suppose:
- the user changes the name of source 1 from Foo to Bar
- the user changes the name of item 10 from Baz to Quux
- the item flow emits first and the home screen updates to show source 1=Foo and item 10=Quux

This is technically inconsistent and out of order, but in practice no one will notice or care. The window of inconsistency is a few milliseconds and a few milliseconds later there will be an emission from the source flow and everything will be correct. Since all data changes are user-initiated, it's also extremely unlikely the user can operate the app fast enough to even have multiple changes flowing through Room at the same time in the first place.

Although the user's relative human slowness compared to the local database mean it's not likely to be a problem, a more concerning source of inconsistency would be one that could cause longer term data integrity problems. Suppose:
- the user changes the selected data set from 1 to 2 and we re-query the sources and items using the new data set ID
- the item flow emits first
- the user adds a price for a item from data set 2 for a source from data set 1
- the source flow emits, but too late to stop that happening

To avoid this, we re-start all the parameterised database queries when the user changes the current data set, source, item or application settings. This is probably overzealous (changing the source or item probably doesn't need to trigger this) but since the database is local and queries are cheap this is fine. We combine() the resulting flows and bundle everything into a consistent state snapshot data class (HomeScreenUiContent, PriceComparisonUiContent, ShoppingListUiContent). This includes a copy of the user preferences, so by reading those instead of querying the "live" settings we don't risk inconsistency where the user has changed a preference but the flows haven't been re-created yet. By accessing all data from these data classes, we don't need to worry about seeing inconsistent state in practice. This doesn't prevent us seeing theoretical slow or re-ordered updates as in the first example above (e.g. the user adds a new item and puts it on a shopping list, but we see the shopping list flow update before the item flow update and briefly don't know what the item ID represents), but it does prevent the more fundamental integrity concerns.

Earlier versions of the code tried to be clever and avoid re-issuing redundant queries as part of all this. I think there were some subtle bugs which I did fix (but never released) and then decided it was all far more complex than necessary. The earlier versions of the code included logic to show a spinner if the home screen queries didn't return promply, which added further complexity, and in hindsight all of this is unnecessary for a local database.

## First-composition hand-off and process death

The "fully formed on the first composition" behaviour is one mechanism, not just the blank-until-data gate on the home screen. At navigation time the current screen puts the destination's editable and static content into `SharedViewModel`; the destination's ViewModel factory hands it to `PersistentUiContent`, which copies it into the `SavedStateHandle` as soon as the destination composes. `SharedViewModel` itself is deliberately transient (plain `var`s, cleared on entry) and is not process-death safe, and it does not need to be: by the time the process can be killed, the `SavedStateHandle` already holds the content. If the process dies abruptly before `onSaveInstanceState` runs, there is no saved state at all, so the NavHost restarts at the home screen and reloads from the database rather than resuming the destination.

The maintenance rule this implies is that `PersistentUiContent` needs a non-null initial value for each of its three keys and throws if both the initial and saved values are missing. A new screen must therefore either be given initial content by its caller or pass `EmptyParcelable`; forgetting this is a hard crash rather than a graceful fallback.

## Full-screen dialogs

I must have written this out in comments or git commit messages or questions to LLMs multiple times but for the record (and writing a few days after I finally "solved" it, so my memory might be imperfect) as of right now the best way to implement this seems to be to fake it, having the full-screen dialog actually be a full-screen composable accessed through the regular app navigation structure. The level of actual trickery to make this work is relatively small - really just that the enter/exit transition needs to be a dialog-like vertical slide, not a sibling-like horizontal slide. The full-screen dialog ought to have a dialog-style top bar with a close button and a "confirm" button and the back button/gesture needs overriding to behave like the close button, but those would probably be necessary however it's implemented.

The other suggestions I received from LLMs and tried very very hard to implement were:

Dialog: This is the obvious way to do it. The documentation does note that it's not intended for full-screen dialogs. The killer problem for me here was that since I needed keyboard input in my dialog, I had to allow for the on-screen keyboard sliding in and this really seemed to interact badly, even though it was near trivial to get it to work in normal full-screen composables. 

Popup: This does (I think) "guarantee" that the stuff on the popup is "on top", although it still requires finicky hacks to trap focus and avoid touch input sometimes going to the screen underneath. The killer problem for me was that a simple editable TextField didn't work on it, even using a hardware keyboard in the emulator. I never got to the point of trying it with an on-screen keyboard.

Box with high Z-order: This visually ensures our fake dialog's stuff is "on top", but (as with Popup) in ways I don't fully understand, you need to stop touch input sometimes going to the screen underneath and without the separate context (?) created by Popup, the touch input hacks become less reliable. I never actually saw a problem caused by touch input going to the lower screen, but that's not to say it could never happen. (The other miscellaneous Dialog-emulating hacks required by Popup are also required here.)

Using an actual full-screen activity which is navigated to and has a full-fledged non-dialog status avoids nearly all of this. Because it *is* a full-fledged screen, there's no "hidden" stuff which could somehow steal touch input or whatever, focus navigation of the contents "just works", the on-screen keyboard "just works" (once you make the appropriate tweaks to AndroidManifest.xml required to make this work anywhere).

Grok suggested that I should wrap a Box with:
    Modifier.semantics {
        role = Role.Dialog // Marks this as a dialog for TalkBack
        contentDescription = "Full-screen dialog for [task, e.g., entering details]" // Optional: describe purpose
        liveRegion = LiveRegionMode.Polite // Announce when dialog opens
    }
around the Scaffold on my fake full-screen dialogs for the benefit of screen reader users, but I got conflicting advice when I attempted to follow this up so I haven't implemented anything like this yet. Even if this is a good idea, I'd rather not introduce a Box if I could just put this modifier directly on the Scaffold instead.

## Disabling controls and operations during asynchronous write operations

On full screen dialogs, where a save or delete is explicitly invoked by the user and likely to close the screen and is a relatively big deal, we openly disable every control that could do something like leave the screen or allow the user to edit the being-saved entity during the save.

On the home screen, where a conceptually trivial operation like confirming a price or checking/unchecking the done flag on a shopping list item occurs, these are instantly saved into the database. We try to subtly disable actions that might cause confusion if they happen before the write completes, but we try to avoid making it obvious. Instead of visibly disabling out controls, we disable menu items the user likely won't see, or we continue to show buttons with their normal colours even though they are disabled. This avoids visual glitches. In practice the write operation is so quick there is no chance on human timescales for the user to click a button and get no response.

TODO: OK?

## Configuration changes

Rotations are the canonical example of activities being destroyed and re-created fairly casually, but remember they are not the *only* way this happens. In particular, a light/dark theme toggle (which might happen at an arbitrary point because battery saver kicks in, for example) also does this. So although the app currently disables rotations for layout reasons, a) this might change in future b) even if it doesn't, it doesn't remove the need to handle being destroyed and re-created properly.

## SavedStateHandles across app upgrades

An earlier version of this note claimed that saved state can survive an in-place app upgrade and be handed to the new version, crashing if the `Parcelable` schema changed. We can find no solid evidence for this. The Android docs say saved state is tied to the task stack and is lost when the task goes away (force stop, removal from recents, reboot), and the accepted answer to [Is savedInstanceState kept during updates?](https://stackoverflow.com/questions/37123798/is-savedinstancestate-kept-during-updates) states that saved instance data is not preserved across updates. The lack of widespread "my app crashed after an in-place upgrade" reports is consistent with that.

Our position: saved state is a best-effort optimisation, not something we rely on. The app already handles its absence (`PersistentUiContent` falls back to the caller's initial content). Unless we see solid evidence or an authoritative claim that saved state crosses an upgrade, we won't contort the code to guard against it. If that ever changes, the simplest mitigation is a one-off restart after an upgrade, which discards any saved state.

## Constant naming and use of "const"

As a novice Kotlin/Android developer I am seeing somewhat contradictory opinions here. My inclination is to follow what I think are the widely-recognised coding standards and use UPPER_SNAKE_CASE for "const" and top-level object vals, but not to use "const" where it isn't needed and therefore be allowed to use camelCase for the name. However, if I do this, Android Studio gives me suggestions that I could make things like "val spinnerDelayMillis = 200L" const - but if I follow this suggestion, I ought to rename the variable SPINNER_DELAY_MILLIS, which I don't want to do. In order to get rid of these suggestions without introducing lots of ugly annotations or being forced to use UPPER_SNAKE_CASE, I am going to use const on them anyway.

I have used const and the probably-standard UPPER_SNAKE_CASE naming for what feel like C/C++-style build feature macros, such as LOG_SQL. This is by choice and not to get rid of the Android Studio suggestion.

TL;DR: I hope I'm doing the Right Thing except that I have added "const" in some places I otherwise wouldn't (and which thus might trigger lint warnings) just to keep Android Studio quiet.

## Miscellaneous notes

* Don't use raw TextFields without taking explicit steps to limit the amount of text that can be entered. In practice, use one of the custom composables which wraps a TextField and adds this kind of restriction. This limit can be fairly generous but in general we don't want users maliciously or accidentally entering megabytes of text. Even a few hundred characters in some text fields might be enough to wreck the screen layout and make the app almost unrecoverable.

* Locale.getDefault() is initialised to the current locale when our app process starts and is not automatically updated if the user changes the system locale while the app is running. However, Compose's LocalConfiguration.current.locales[0] is updated live and immediately reflects locale changes, triggering recompositions as needed. So we should avoid using Locale.getDefault in general, except for one-off initialisation during startup. (It is apparently possible - though risky because of race conditions with recomposition and non-composable code - to update Locale.getDefault() via Locale.setDefault() to match LocalConfiguration.current.locales[0], but we avoid this.)

* `^(?!.*//).*".*"` is a reasonable regular expression to find literal strings (for localisation) which aren't in comments.

* Notes fields are generally trimmed when deciding if they are empty or not but otherwise leading/trailing spaces are allowed with no attempt to strip them. They don't really do any harm and if a user wants them, let's persist them. More "significant" text fields, in particular names, are generally trimmed on being written to the database; code working with pre-database names will trim on the fly as necessary, and code working with post-database names can assume the values are already trimmed.

## Translations

During development, only add new strings to `values/strings.xml` (English). Do not create
translations in `values-it`, `values-es`, `values-en-rUS` etc. as you go: the English text is still
evolving, and a translation made now risks silently drifting out of sync with it. A translation pass
is done at the end, once the English strings have settled down.

If a string is re-purposed or its meaning changes, delete its existing translations rather than
leaving them in place. That way the string is reconsidered during the translation pass instead of a
stale translation being carried forward unnoticed.

## Database conventions

* The primary key in a table is just called "id", not "table_id".

* Foreign keys in a table have a "_id" suffix.

* The "_id" suffix on column names is exclusively used for foreign keys. Other things (like units) which are referenced by internal code IDs don't have this suffix. (I dithered about this, but Perplexity and ChatGPT both seemed to agree on this convention so I went with it.)

* An "_at" suffix on a column name indicates a date/time represented as an Instant in EpochMilli integer form.

## Pre-release checklist

* Check all debug constants are set to their release values, unless there's a specific reason.

* Check for missing or out-of-date translations.

* Run spotless autoformatter.

* Bump versionCode and versionName in app/build.gradle.kts.

* Update CHANGELOG.md.

* Create metadata/changelogs entry for new versionCode.

* Tag the release.

* Perform a clean signed build in Android Studio after tagging, to make sure it has the correct commit hash embedded.
