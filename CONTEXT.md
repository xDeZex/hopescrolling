# Hopescrolling

A personal RSS/Atom feed reader for Android. Users subscribe to feeds, browse articles in a timeline, and read article content fetched from the web.

## Language

**Feed**:
An RSS or Atom subscription the user has added by URL. Identified by a stable id, a name, and a URL.
_Avoid_: Feed source, subscription, channel

**Article**:
A single entry published by a **Feed**. Has a title, link, description, publication date, and a reference to its source Feed. An article is either **read** or **unread** — once opened in the Reader, it is permanently marked read.
_Avoid_: Item, entry, post

**Reader**:
The screen that fetches and displays the full content of a single Article, parsed from the article's web page.
_Avoid_: Detail view, article view, content screen

**Timeline**:
The main screen showing all articles from all subscribed Feeds, sorted by publication date descending.
_Avoid_: Feed, inbox, home, list

**Settings**:
The screen for managing Feeds (add, rename, delete) and checking for app updates.
_Avoid_: Feed management, preferences

## Example dialogue

> "I opened the app and the Timeline was empty."
> "Had you added any Feeds in Settings?"
> "No — so I added a couple, went back to the Timeline, and the Articles showed up."
> "Did you open any?"
> "Yeah, I tapped one and the Reader loaded the full text. Now it shows as read in the Timeline."

