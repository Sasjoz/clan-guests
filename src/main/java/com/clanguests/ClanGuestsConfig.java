package com.clanguests;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Notification;
import net.runelite.client.config.Range;

@ConfigGroup(ClanGuestsConfig.GROUP)
public interface ClanGuestsConfig extends Config
{
	// Kept from when the plugin was named "Clan Guests"; renaming it would reset saved settings
	String GROUP = "clanguests";

	@ConfigItem(
		keyName = "trackClanChat",
		name = "Track your clan chat",
		description = "Record guests joining and leaving your own clan's chat channel",
		position = 1
	)
	default boolean trackClanChat()
	{
		return true;
	}

	@ConfigItem(
		keyName = "trackGuestClanChat",
		name = "Track guest clan chat",
		description = "Also record guests in the clan chat you are visiting as a guest",
		position = 2
	)
	default boolean trackGuestClanChat()
	{
		return false;
	}

	@ConfigItem(
		keyName = "trackFriendsChat",
		name = "Track friends chat",
		description = "Also record guests (unranked players) in the friends chat you are in.",
		position = 3
	)
	default boolean trackFriendsChat()
	{
		return false;
	}

	@ConfigItem(
		keyName = "guestsOnly",
		name = "Guests only",
		description = "Only record clan guests and unranked friends chat players. Turn off to record every player joining or leaving",
		position = 4
	)
	default boolean guestsOnly()
	{
		return true;
	}

	@ConfigItem(
		keyName = "chatNotification",
		name = "Chat notification",
		description = "Post a game message when a guest joins or leaves",
		position = 5
	)
	default boolean chatNotification()
	{
		return false;
	}

	@ConfigItem(
		keyName = "joinColor",
		name = "Join message colour",
		description = "Colour of the chat message when a guest joins",
		position = 6
	)
	default Color joinColor()
	{
		return new Color(0x1EC81E);
	}

	@ConfigItem(
		keyName = "leaveColor",
		name = "Leave message colour",
		description = "Colour of the chat message when a guest leaves",
		position = 7
	)
	default Color leaveColor()
	{
		return new Color(0xE83C3C);
	}

	@ConfigItem(
		keyName = "notifyOnJoin",
		name = "Notify on join",
		description = "Send a RuneLite notification when a guest joins",
		position = 8
	)
	default Notification notifyOnJoin()
	{
		return Notification.OFF;
	}

	@ConfigItem(
		keyName = "notifyOnLeave",
		name = "Notify on leave",
		description = "Send a RuneLite notification when a guest leaves",
		position = 9
	)
	default Notification notifyOnLeave()
	{
		return Notification.OFF;
	}

	@Range(min = 10, max = 5000)
	@ConfigItem(
		keyName = "maxEntries",
		name = "Max history entries",
		description = "How many join/leave entries to keep for clan chats, and separately for friends chats. Oldest entries are removed first",
		position = 10
	)
	default int maxEntries()
	{
		return 1000;
	}

	@ConfigItem(
		keyName = "compactHistory",
		name = "Compact history",
		description = "Show one line per player each day with their latest status. Click a player to see all their joins and leaves",
		position = 11
	)
	default boolean compactHistory()
	{
		return true;
	}
}
