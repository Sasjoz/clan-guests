package com.clanguests;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Notification;
import net.runelite.client.config.Range;

@ConfigGroup(ClanGuestsConfig.GROUP)
public interface ClanGuestsConfig extends Config
{
	// Kept from when the plugin was named "Clan Guests"; renaming it would reset saved settings
	String GROUP = "clanguests";

	@ConfigSection(
		name = "Clan chat",
		description = "Clan chat tracking and notifications",
		position = 0
	)
	String clanSection = "clanSection";

	@ConfigSection(
		name = "Friends chat",
		description = "Friends chat tracking and notifications",
		position = 1
	)
	String friendsChatSection = "friendsChatSection";

	@ConfigItem(
		keyName = "trackClanChat",
		name = "Track your clan chat",
		description = "Record guests joining and leaving your own clan's chat channel",
		position = 1,
		section = clanSection
	)
	default boolean trackClanChat()
	{
		return true;
	}

	@ConfigItem(
		keyName = "trackGuestClanChat",
		name = "Track guest clan chat",
		description = "Also record guests in the clan chat you are visiting as a guest",
		position = 2,
		section = clanSection
	)
	default boolean trackGuestClanChat()
	{
		return false;
	}

	// The clan items keep their original key names, from before friends chat had its own
	@ConfigItem(
		keyName = "chatNotification",
		name = "Chat message",
		description = "Post a game message when a guest joins or leaves the clan chat",
		position = 3,
		section = clanSection
	)
	default boolean chatNotification()
	{
		return false;
	}

	@ConfigItem(
		keyName = "notifyOnJoin",
		name = "Notify on join",
		description = "Send a RuneLite notification when a guest joins the clan chat",
		position = 4,
		section = clanSection
	)
	default Notification notifyOnJoin()
	{
		return Notification.OFF;
	}

	@ConfigItem(
		keyName = "notifyOnLeave",
		name = "Notify on leave",
		description = "Send a RuneLite notification when a guest leaves the clan chat",
		position = 5,
		section = clanSection
	)
	default Notification notifyOnLeave()
	{
		return Notification.OFF;
	}

	@ConfigItem(
		keyName = "trackFriendsChat",
		name = "Track friends chat",
		description = "Record guests (unranked players) in the friends chat you are in",
		position = 1,
		section = friendsChatSection
	)
	default boolean trackFriendsChat()
	{
		return false;
	}

	@ConfigItem(
		keyName = "friendsChatMessage",
		name = "Chat message",
		description = "Post a game message when a guest joins or leaves the friends chat",
		position = 2,
		section = friendsChatSection
	)
	default boolean friendsChatMessage()
	{
		return false;
	}

	@ConfigItem(
		keyName = "friendsChatNotifyOnJoin",
		name = "Notify on join",
		description = "Send a RuneLite notification when a guest joins the friends chat",
		position = 3,
		section = friendsChatSection
	)
	default Notification friendsChatNotifyOnJoin()
	{
		return Notification.OFF;
	}

	@ConfigItem(
		keyName = "friendsChatNotifyOnLeave",
		name = "Notify on leave",
		description = "Send a RuneLite notification when a guest leaves the friends chat. Sent about 30 seconds late to ignore world hops",
		position = 4,
		section = friendsChatSection
	)
	default Notification friendsChatNotifyOnLeave()
	{
		return Notification.OFF;
	}

	@ConfigItem(
		keyName = "guestsOnly",
		name = "Guests only",
		description = "Only record clan guests and unranked friends chat players. Turn off to record every player joining or leaving",
		position = 2
	)
	default boolean guestsOnly()
	{
		return true;
	}

	@ConfigItem(
		keyName = "joinColor",
		name = "Join message colour",
		description = "Colour of the chat message when a guest joins",
		position = 3
	)
	default Color joinColor()
	{
		return new Color(0x1EC81E);
	}

	@ConfigItem(
		keyName = "leaveColor",
		name = "Leave message colour",
		description = "Colour of the chat message when a guest leaves",
		position = 4
	)
	default Color leaveColor()
	{
		return new Color(0xE83C3C);
	}

	@Range(min = 10, max = 5000)
	@ConfigItem(
		keyName = "maxEntries",
		name = "Max history entries",
		description = "How many join/leave entries to keep for clan chats, and separately for friends chats. Oldest entries are removed first",
		position = 5
	)
	default int maxEntries()
	{
		return 1000;
	}

	@ConfigItem(
		keyName = "compactHistory",
		name = "Compact history",
		description = "Show one line per player each day with their latest status. Click a player to see all their joins and leaves",
		position = 6
	)
	default boolean compactHistory()
	{
		return true;
	}

	@ConfigItem(
		keyName = "clanOnlineHidden",
		name = "Hide online clan guests",
		description = "Remembers whether the online list is hidden in the panel",
		hidden = true
	)
	default boolean clanOnlineHidden()
	{
		return false;
	}

	@ConfigItem(
		keyName = "clanOnlineHidden",
		name = "",
		description = ""
	)
	void setClanOnlineHidden(boolean hidden);

	@ConfigItem(
		keyName = "friendsChatOnlineHidden",
		name = "Hide online friends chat guests",
		description = "Remembers whether the online list is hidden in the panel",
		hidden = true
	)
	default boolean friendsChatOnlineHidden()
	{
		return true;
	}

	@ConfigItem(
		keyName = "friendsChatOnlineHidden",
		name = "",
		description = ""
	)
	void setFriendsChatOnlineHidden(boolean hidden);
}
