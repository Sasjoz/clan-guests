# Clan Guests

A [RuneLite](https://runelite.net) plugin that records guests joining and leaving your clan chat and shows a timestamped history in a side panel.

## Features

- Logs every guest (players with the Guest rank) who joins or leaves your clan chat channel
- History grouped by day with time, world and clan name; green for joins, red for leaves
- "Guests online now" list showing who is currently in chat as a guest
- Search by player name and filter by joins/leaves
- Right-click an entry to copy the name, show that player's history, or remove the entry
- History is saved between sessions in `.runelite/clan-guests/history.json`
- Optional: track the clan chat you are visiting as a guest, record all members (not just guests), and post a chat message on each join/leave

## Settings

| Setting | Default | Description |
| --- | --- | --- |
| Track your clan chat | On | Record guests in your own clan's chat |
| Track guest clan chat | Off | Also record the clan chat you are visiting as a guest |
| Guests only | On | Turn off to record every player joining or leaving |
| Chat notification | Off | Post a game message on each join/leave |
| Join / Leave message colour | Green / Red | Colours of the chat message |
| Notify on join | Off | RuneLite notification (tray, sound, flash — configurable via the cog) when a guest joins |
| Notify on leave | Off | Same, when a guest leaves |
| Max history entries | 1000 | Oldest entries are removed beyond this |

## Development

Requires JDK 11.

```
./gradlew build
```

Run RuneLite with the plugin loaded by running `ClanGuestsPluginTest` from your IDE (add `-ea` to VM options and `--developer-mode` to program arguments), or build a runnable jar:

```
./gradlew shadowJar
java -ea -jar build/libs/clan-guests-1.0.0-all.jar --developer-mode
```
