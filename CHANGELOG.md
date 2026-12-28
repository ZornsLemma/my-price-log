# Changelog

## v0.4 - 9 (2026-12-21)

- Add shopping list.

- Re-work internals of home screen data fetching to simplify the code. This may also fix a very rare bug where the home screen gets stuck showing a spinner.

- Be more discreet about disabling controls during "minor" asynchronous database operations on the home screen. We still try to stop the user starting other "significant" activities during them, but we make it a lot less obvious. In particular, we disable items *within* menus, not the menus themselves. In practice database operations are fast enough the user should never even get a chance to notice anything is disabled. Full screen edit dialogs still openly disable everything they can (some controls don't really have a disabled display state) during asynchronous operations.

- Don't propagate changes to the displayed unit price denominator on the edit price and view price history screens back up to the home screen. These take their initial value from the home screen, but changes made on those screens don't affect the home screen.

- Add option to have store selection apply to all collections.

- Fix some minor "double tap navigation" issues.

## v0.3.4 - 8 (2026-09-28)

- Add French translation by MonsieurSpirale and oleole39. Thanks!

- Support setting the app language independently of the system language.

## v0.3.3 - 7 (2026-06-03)

- Always use 0 fractional digits for COP and IDR currencies.

- Remove SVC currency.

## v0.3.2 - 6 (2026-06-03)

- Add missing IDR currency. Thanks to RudzLong for reporting this.

## v0.3.1 - 5 (2026-05-30)

- Show a dark mode splash screen when the app starts up with the system in dark mode. Thanks to dav23r for reporting this (issue #13).

- Set exportSchema=true. This should help Room validate database upgrades in future.

## v0.3 - 4 (2026-03-30)

- Add Italian translation by DZ-Aladan. Thanks!

- Add option to enter prices in (e.g.) cents rather than dollars, with an implicit decimal point. Thanks to naul06 for the suggestion.

## v0.2 - 3 (2026-01-14)

- Show a unit price on the add/edit price screen, along with the current unit price and a percentage change when editing an existing price.

- Try to improve the automatic selection of unit price denominators. A new algorithm is used which may avoid poor choices in some corner cases.

- Persist a manually selected unit price denominator until a different product is selected.

- Use the more intuitive half-up rounding mode ($0.045 rounds to $0.05) when displaying currency amounts, instead of the default half-even rounding mode ($0.045 rounds to $0.04).

- Restrict the main screen's navigation drawer to 2/3 of the screen width on narrow screens. (It was always supposed to behave like this, but I had accidentally broken it shortly before the v0.1 release.)

- Handle the back button/gesture correctly when the main screen navigation drawer is open. This now closes the drawer. Previously it ignored the drawer and navigated back from the main screen, typically exiting the app.

## v0.1.1 - 2 (2025-12-20)

- Update gradle-wrapper to 8.13 and add a distributionSha256Sum to gradle-wrapper.properties.

## v0.1 - 1 (2025-12-18)

- First public release
