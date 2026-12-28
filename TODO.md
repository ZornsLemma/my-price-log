- Switch metadata locale for spanish to es-ES and re-enable the Play Store metadata check? Or switch en-US to en and leave it off? I am currently inconsistent, using an irrelevant region code for one locale and not for the other.

- Should we be using TextFieldState and the associated rememberTextFieldState() function instead of working with TextFieldValue?

- Perplexity suggests this as a global last resort "show a dialog and then die" exception handler:

class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            showCrashDialog(throwable)
            defaultHandler?.uncaughtException(thread, throwable)  // Chain to default (forces crash after dialog)
        }
    }

    private fun showCrashDialog(t: Throwable) {
        // Run on Main (safe)
        Handler(Looper.getMainLooper()).post {
            AlertDialog.Builder(this)
                .setTitle("App Error")
                .setMessage("Unexpected error: ${t.message}\n\nTap OK to close.")
                .setCancelable(false)
                .setPositiveButton("OK", null)
                .show()
        }
    }
}

Try this?

- Add the notes on keyboard_capitalization_* and content_description_* string resources from https://github.com/ZornsLemma/my-price-log/issues/11 somewhere in the repository (perhaps in a new translator's notes document?)

- It is just possible (but I am far from clear and this is based on a single ChatGPT conversation and I should research it first) that I should clone my (already monochrome with no background) ic_launcher_foreground.xml icon as ic_launcher_monochrome.xml and/or add a <monochrome> XML tag referencing the ic_launcher_foreground.xml version directly as a monochrome icon.

- I have found myself editing a price on first opening the app without checking the current store and you can't see the current store on the edit price screen, so I had to cancel my edit to go back and check. Is there any way we can make the current store visible on the edit price screen without making the layuout weird? (I think you can see it. But I really did have a problem, maybe I got confused.)

- I need to fully consider but some quick notes based on personal use over time: 
  - Having to use the per-item menu to bring up "edit list item" is annoying. That said, I don't have a good solution here - it's not obvious to me that tapping on the row to go the price tab for the item is a bad choice. It's possible having the dialog to set the priority when you add a new item (now implemented; the setting plumbing is kept but the tile is hidden) would make this much less of an issue, as most of the time when I "edit list item" it is to set the priority or note on a newly added item.

- Add a feature graphic to the metadata? Possibly not worth it given the F-Droid website doesn't seem to use a feature graphic and in the F-Droid app a feature graphic which is "just our icon, but on a larger rectangle" doesn't really add all that much.

- Change the metadata so the icons don't have "circles" baked in and let F-Droid apply this if it wants? This might not be unreasonable, but it's not as if lots of apps don't have circles baked in, there is no general consistency or obvious rule about this and it doesn't look particularly bad.
