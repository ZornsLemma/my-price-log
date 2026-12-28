# My Price Log specification

## Purpose

My Price Log is a simple, offline price tracker application to assist the user with keeping track of prices at local shops. It uses a deliberately simple data model to make keeping the data up to date by hand as low effort as possible.

Up to and including the unreleased initial implementation of the shopping list functionality in v0.4, the application has been written entirely by hand by the project's sole human maintainer. AI coding assistance is now being introduced, but it is very important that the code remains human-readable and the documentation and comments do not devolve into a pile of verbose AI slop.

Because the project was developed manually, this specification is being written retroactively. It may be fleshed out as confusion or need arises.

As a one developer project, this specification aims to tie down important decisions and outline the basic structure of the application. Where code exists, it itself fleshes out the specification and fills in the details. The specification itself is not intended to be so thorough it could be handed in isolation to someone else and the app re-implemented identically. The specification is not handed down by an external team and is not binding - it can be revised after discussion with the human maintainer to clarify, correct or extend it. It exists to serve as a sanity check - the spec should be respected as far as it goes, and be corrected if it is wrong rather than being ignored.

## UI style

The app aims to follow Material 3 guidelines, although deviating consciously where this feels more appropriate.

The app should have a quiet professional tone - it is a quality tool, something which allows you to work comfortably and get a (perhaps onerous) job done with minimum fuss. The app's UI and behaviour should be such that the user can perceive attention to detail and that the app is solid and reliable.

## User manual extracts

In lieu of a detailed existing specification, the following extracts from the user manual provide some context.

### Overview

This Android app helps you record prices of products at local stores and compare them. It works entirely offline:

    You enter a list of stores.
    You enter a list of products sold at those stores.
    You enter, update and confirm the prices of those products at those stores as you shop.
    The app shows you the unit price of a product at all the stores which sell it, allowing you to decide where to buy it.

There’s nothing particularly fancy or clever here. It’s a very simple, specialised database with a user interface optimised for easy use when you’re standing in a supermarket aisle with a basket or trolley.

The app tracks how old each price is, so you won’t be misled by out-of-date prices. Old prices are indicated by icons and a simplistic inflation adjustment is applied to try to keep them somewhat useful, although for best results you should update the prices yourself. You can view a price’s history if you want to see how it has changed over time.

The app will make a recommendation as to whether a price is good, OK or bad if it has enough information. A list of unit prices is also shown so you can decide for yourself.

Customer loyalty scheme discounts can be specified for each store and these will be used to adjust the unit price when making a comparison between stores.

Unit conversions are handled automatically, both within and between measurement systems. Metric, imperial and US customary units are all supported.

### Collections

You can have as many collections as you like. Each of these is almost like a completely separate database - each collection has its own independent list of stores, products and prices. The demo data is placed in a collection called “Groceries (demo)” to keep it separate.

Each collection remembers its own current store and product. As an option, the user can have store selection apply across collections: when they select a store, the app also selects the store with the same name (matched after the same normalisation used to enforce name uniqueness within a collection) in their other collections, where it is present. (That's what it looks like to the user; the actual implementation need not be quite so eager, as long as the user can't see the difference.) This is off by default.

### Design philosophy

Entering all the data yourself obviously means more work than an app using a crowd-sourced database, website scraping or with the app owner curating a database of prices. However, it also means:

    You can trust the data, because you entered it.
    The data reflects the actual local prices and availability. If ValueMart’s website shows foozles cost $4/dozen but you live in a city and your local ValueMart is a ValueMart Express which charges a higher price, or doesn’t even stock foozles, the app won’t mislead you into making a trip to ValueMart to buy your foozles.
    The data reflects how you choose to think about products and your own tastes.

The last point is key. Suppose you drink coffee but aren’t brand-sensitive. You might create a product “Ground coffee” and record the price of the best value coffee (regardless of brand) at each store. In the app, you will see all these prices compared together so you can buy the cheapest. There’s no need to track each brand separately and categorise them all as “coffee” so you can compare across the different brands. If you’re not brand-sensitive but hate ValueMart’s own brand coffee, you can just remember that and ignore it when updating the price for “Ground coffee” at ValueMart. You can also write a note within the app if you want to jog your memory the next time you’re buying coffee at ValueMart.

On the other hand, suppose you’re brand-sensitive when it comes to cereals. You can create separate products for “Jones’ Wheaty Flakes” or “Smith’s Sugarcorn” and track them separately. When you decide you need to buy a new packet of Jones’ Wheaty Flakes, you can see where the cheapest place to buy it is and ignore Smith’s Sugarcorn completely.

Either way, there is at most one current price for each combination of store and product.

This is a very simplistic way of representing the price data, but in practice I think it is a good compromise between ease of use and tracking what needs to be tracked. A more advanced data model would allow a better representation of the real world, but it would also require extra effort to navigate and maintain while you’re standing in the supermarket aisle.

The app is not intended to allow you to gather an objective and detailed history of prices for everything you buy. Its purpose is to assist you by remembering prices and whether those prices are recent ones or not.

## Shopping list

Adding an item to the shopping list opens the edit dialog for that item, so you can set its priority or add a note before saving. Nothing is written until you choose Save, and cancelling leaves the list unchanged. If a non-done entry with the same name already exists, that entry is reused and opened for editing rather than duplicated. The setting plumbing for a quicker "add immediately" behaviour exists but is not exposed in the UI, so the add flow always goes via the edit dialog.

This matches how the rest of the app creates and edits entities (one edit screen, persisted only on Save) and reflects that most shopping-list edits are setting the priority or note on a freshly added item.

The shopping list and the price comparison are related, but the interaction between them is one-way: tapping an entry on the shopping list jumps to that product's price comparison, so the user can decide where (and whether) to buy without losing their place in the list. The reverse direction, adding the currently displayed product to the list from the price comparison tab, was considered and deliberately not implemented. In practice the user adds to the list because they have realised they need something, not because they were browsing prices. A button on the price comparison card would be a solution looking for a problem, and every candidate placement was either store-scoped (the list entry is not store-specific), conditional (the store price card is absent when no store is selected), or otherwise shoehorned. If a genuine "track this product" need ever emerges it would be a separate feature, not an add button on the price card.
