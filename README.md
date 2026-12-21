# Guest Tracker

A [RuneLite](https://runelite.net) plugin that records guests joining and leaving your clan chat or friends chat and shows a timestamped history in a side panel.

Formerly named "Clan Guests". Settings and history carry over.

## Features

- Logs every guest (players with the Guest rank) who joins or leaves your clan chat channel
- Optional friends chat support, where guests are players the chat owner has not ranked; quick rejoins such as world hops are ignored, so leaves are reported about 30 seconds late
- History grouped by day with time, world and chat name; green for joins, red for leaves
- "Guests online now" list showing who is currently in chat as a guest; click the title to hide or show it
- Separate Clan and Friends chat views, each with its own online list and history
- Search by player name and filter by joins/leaves
- Right-click an entry to copy the name, show that player's history, or remove the entry
- Compact history: one line per player each day with their latest status; click to see all their joins and leaves
- History is saved between sessions in the plugin data folder (`.runelite/plugin-data/clan-guests/history.json`)
- Optional: track the clan chat you are visiting as a guest, record all members (not just guests), and post a chat message on each join/leave

## Settings

| Setting | Default | Description |
| --- | --- | --- |
| **Clan chat** | | |
| Track your clan chat | On | Record guests in your own clan's chat |
| Track guest clan chat | Off | Also record the clan chat you are visiting as a guest |
| Chat message | Off | Post a game message on each join/leave |
| Notify on join / leave | Off | RuneLite notification, configurable via the cog |
| **Friends chat** | | |
| Track friends chat | Off | Record guests in the friends chat you are in |
| Chat message | Off | Post a game message on each join/leave |
| Notify on join / leave | Off | RuneLite notification, configurable via the cog |
| **General** | | |
| Guests only | On | Turn off to record every player joining or leaving |
| Join / Leave message colour | Green / Red | Colours of the chat messages |
| Max history entries | 1000 | Oldest entries are removed beyond this, counted separately for clan and friends chats |
| Compact history | On | One line per player each day; turn off to list every entry separately |

## Development

Requires JDK 11.

```
./gradlew build
```

Launch RuneLite with the plugin loaded:

```
./gradlew run
```

To log in with a Jagex account, follow https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts.
