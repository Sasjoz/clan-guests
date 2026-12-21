package com.clanguests;

import com.google.inject.Provides;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.FriendsChatManager;
import net.runelite.api.FriendsChatMember;
import net.runelite.api.FriendsChatRank;
import net.runelite.api.Player;
import net.runelite.api.clan.ClanChannel;
import net.runelite.api.clan.ClanChannelMember;
import net.runelite.api.clan.ClanRank;
import net.runelite.api.events.ClanChannelChanged;
import net.runelite.api.events.ClanMemberJoined;
import net.runelite.api.events.ClanMemberLeft;
import net.runelite.api.events.FriendsChatMemberJoined;
import net.runelite.api.events.FriendsChatMemberLeft;
import net.runelite.api.events.FriendsChatSync;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.Notifier;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Notification;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.Filepath;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;

/**
 * Guest Tracker, formerly "Clan Guests". The class name, internalName and config group keep the
 * old name because users' enabled state, history and settings are stored under them.
 */
@Slf4j
@PluginDescriptor(
	name = "Guest Tracker",
	description = "Logs guests joining and leaving your clan chat or friends chat and shows a timestamped history",
	tags = {"clan", "guests", "guest", "friends", "chat", "cc", "fc", "history", "log", "join", "leave"},
	internalName = "clan-guests",
	legacyDataDirectory = "clan-guests"
)
public class ClanGuestsPlugin extends Plugin
{
	private static final Color TAG_COLOR = new Color(0xFF8C00);

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClanGuestsConfig config;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ChatMessageManager chatMessageManager;

	@Inject
	private Notifier notifier;

	@Inject
	private GuestHistoryStore store;

	@Inject
	private ScheduledExecutorService executor;

	/**
	 * Newest first. Guarded by {@code this}.
	 */
	private final List<GuestEvent> history = new ArrayList<>();

	/**
	 * Plugin data directory; null until the history has been loaded. Guarded by {@code this}.
	 */
	private Filepath dataDirectory;

	/**
	 * Incremented on every start/stop so a stale background load is discarded. Guarded by {@code this}.
	 */
	private int generation;

	private final PendingLeaves pendingLeaves = new PendingLeaves();

	/**
	 * Tick of the last full friends chat sync. Joins on that tick are the existing members loading.
	 */
	private int friendsChatSyncTick = -1;

	/**
	 * Set when the friends chat changed, so the online list is rebuilt at most once per tick.
	 */
	private boolean onlineDirty;

	private ClanGuestsPanel panel;
	private NavigationButton navButton;

	@Provides
	ClanGuestsConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ClanGuestsConfig.class);
	}

	@Override
	protected void startUp()
	{
		int gen;
		synchronized (this)
		{
			history.clear();
			dataDirectory = null;
			gen = ++generation;
		}

		panel = new ClanGuestsPanel(this, config);
		BufferedImage icon = ImageUtil.loadImageResource(ClanGuestsPlugin.class, "icon.png");
		navButton = NavigationButton.builder()
			.tooltip("Guest Tracker")
			.icon(icon)
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);

		refreshHistoryPanel();
		clientThread.invokeLater(() ->
		{
			pendingLeaves.clear();
			refreshOnline();
		});
		executor.execute(() -> loadHistory(gen));
	}

	@Override
	protected void shutDown()
	{
		clientToolbar.removeNavigation(navButton);
		navButton = null;
		panel = null;
		synchronized (this)
		{
			history.clear();
			dataDirectory = null;
			generation++;
		}
	}

	/**
	 * Runs on the executor: resolves the plugin data directory and merges the saved history
	 * behind any events recorded since startup.
	 */
	private void loadHistory(int gen)
	{
		Filepath directory;
		try
		{
			directory = getPluginDirectory();
		}
		catch (IOException | IllegalArgumentException ex)
		{
			log.warn("Unable to open guest data directory", ex);
			return;
		}

		List<GuestEvent> saved = store.load(directory);
		boolean hasNewEvents;
		synchronized (this)
		{
			if (gen != generation)
			{
				return;
			}
			hasNewEvents = !history.isEmpty();
			history.addAll(saved);
			trimHistory();
			dataDirectory = directory;
		}

		if (hasNewEvents)
		{
			saveAsync();
		}
		refreshHistoryPanel();
	}

	@Subscribe
	public void onClanMemberJoined(ClanMemberJoined event)
	{
		onMemberChange(event.getClanChannel(), event.getClanMember(), GuestEvent.Type.JOINED);
	}

	@Subscribe
	public void onClanMemberLeft(ClanMemberLeft event)
	{
		onMemberChange(event.getClanChannel(), event.getClanMember(), GuestEvent.Type.LEFT);
	}

	@Subscribe
	public void onClanChannelChanged(ClanChannelChanged event)
	{
		refreshOnline();
	}

	@Subscribe
	public void onFriendsChatSync(FriendsChatSync event)
	{
		// All previous state is invalid; joins for the current members follow on this tick
		friendsChatSyncTick = client.getTickCount();
		pendingLeaves.clear();
		onlineDirty = true;
	}

	@Subscribe
	public void onFriendsChatMemberJoined(FriendsChatMemberJoined event)
	{
		onlineDirty = true;
		if (friendsChatSyncTick == client.getTickCount())
		{
			return;
		}

		GuestEvent guestEvent = friendsChatEvent(event.getMember(), GuestEvent.Type.JOINED);
		if (guestEvent != null && !pendingLeaves.cancel(guestEvent.getName()))
		{
			recordEvent(guestEvent);
		}
	}

	@Subscribe
	public void onFriendsChatMemberLeft(FriendsChatMemberLeft event)
	{
		onlineDirty = true;
		GuestEvent guestEvent = friendsChatEvent(event.getMember(), GuestEvent.Type.LEFT);
		if (guestEvent != null)
		{
			pendingLeaves.add(guestEvent, client.getTickCount());
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		pendingLeaves.takeExpired(client.getTickCount()).forEach(this::recordEvent);

		if (onlineDirty)
		{
			onlineDirty = false;
			refreshOnline();
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		refreshOnline();
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!ClanGuestsConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}

		if ("compactHistory".equals(event.getKey()))
		{
			refreshHistoryPanel();
		}
		else if ("maxEntries".equals(event.getKey()))
		{
			synchronized (this)
			{
				trimHistory();
			}
			saveAsync();
			refreshHistoryPanel();
		}
		else
		{
			clientThread.invokeLater(this::refreshOnline);
		}
	}

	private void onMemberChange(ClanChannel channel, ClanChannelMember member, GuestEvent.Type type)
	{
		if (channel == null || member == null || member.getName() == null)
		{
			return;
		}

		boolean guestChannel = channel == client.getGuestClanChannel();
		boolean ownChannel = channel == client.getClanChannel();
		if (guestChannel ? !config.trackGuestClanChat() : !(ownChannel && config.trackClanChat()))
		{
			return;
		}

		if (config.guestsOnly() && !isGuest(member))
		{
			return;
		}

		String name = Text.toJagexName(member.getName());
		if (isLocalPlayer(name))
		{
			return;
		}

		recordEvent(new GuestEvent(
			name,
			type,
			System.currentTimeMillis(),
			member.getWorld(),
			channel.getName() == null ? "" : Text.toJagexName(channel.getName()),
			guestChannel,
			false));
		refreshOnline();
	}

	/**
	 * @return the event to record, or null if this member should not be recorded
	 */
	private GuestEvent friendsChatEvent(FriendsChatMember member, GuestEvent.Type type)
	{
		FriendsChatManager manager = client.getFriendsChatManager();
		if (!config.trackFriendsChat() || manager == null || member.getName() == null
			|| (config.guestsOnly() && !isGuest(member)))
		{
			return null;
		}

		String name = Text.toJagexName(member.getName());
		if (isLocalPlayer(name))
		{
			return null;
		}

		return new GuestEvent(name, type, System.currentTimeMillis(), member.getWorld(),
			friendsChatName(manager), false, true);
	}

	private static String friendsChatName(FriendsChatManager manager)
	{
		return manager.getName() == null ? "" : Text.toJagexName(Text.removeTags(manager.getName()));
	}

	private void recordEvent(GuestEvent guestEvent)
	{
		synchronized (this)
		{
			// Friends chat leaves are recorded with a delay, so newer events may already be present
			int index = 0;
			while (index < history.size() && history.get(index).getTimestamp() > guestEvent.getTimestamp())
			{
				index++;
			}
			history.add(index, guestEvent);
			trimHistory();
		}
		saveAsync();
		refreshHistoryPanel();

		boolean friendsChat = guestEvent.isFriendsChat();
		if (friendsChat ? config.friendsChatMessage() : config.chatNotification())
		{
			sendChatMessage(guestEvent);
		}

		boolean joined = guestEvent.getType() == GuestEvent.Type.JOINED;
		Notification notification;
		if (friendsChat)
		{
			notification = joined ? config.friendsChatNotifyOnJoin() : config.friendsChatNotifyOnLeave();
		}
		else
		{
			notification = joined ? config.notifyOnJoin() : config.notifyOnLeave();
		}
		notifier.notify(notification, guestEvent.getName() + (joined ? " joined " : " left ") + channelLabel(guestEvent));
	}

	private static String channelLabel(GuestEvent event)
	{
		if (!event.getClanName().isEmpty())
		{
			return event.getClanName();
		}
		return event.isFriendsChat() ? "friends chat" : "clan chat";
	}

	// Friends chats have no guest rank; players the owner has not ranked are the equivalent
	private static boolean isGuest(FriendsChatMember member)
	{
		return member.getRank() == FriendsChatRank.UNRANKED;
	}

	// ClanRank is a class (not an enum) and the client creates new instances, so compare by value
	private static boolean isGuest(ClanChannelMember member)
	{
		return ClanRank.GUEST.equals(member.getRank());
	}

	private boolean isLocalPlayer(String name)
	{
		Player local = client.getLocalPlayer();
		return local != null && local.getName() != null
			&& Text.toJagexName(local.getName()).equalsIgnoreCase(name);
	}

	private void sendChatMessage(GuestEvent event)
	{
		boolean joined = event.getType() == GuestEvent.Type.JOINED;
		Color color = joined ? config.joinColor() : config.leaveColor();

		String message = new ChatMessageBuilder()
			.append(TAG_COLOR, "[Guest Tracker] ")
			.append(color, event.getName() + (joined ? " has JOINED " : " has LEFT ") + channelLabel(event))
			.append(color, event.getWorld() > 0 ? " (W" + event.getWorld() + ")" : "")
			.build();

		chatMessageManager.queue(QueuedMessage.builder()
			.type(ChatMessageType.GAMEMESSAGE)
			.runeLiteFormattedMessage(message)
			.build());
	}

	/**
	 * Must be called on the client thread.
	 */
	private void refreshOnline()
	{
		List<OnlineGuest> online = new ArrayList<>();
		if (config.trackClanChat())
		{
			collectGuests(client.getClanChannel(), online);
		}
		if (config.trackGuestClanChat())
		{
			collectGuests(client.getGuestClanChannel(), online);
		}
		if (config.trackFriendsChat())
		{
			collectGuests(client.getFriendsChatManager(), online);
		}
		online.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));

		ClanGuestsPanel p = panel;
		if (p != null)
		{
			SwingUtilities.invokeLater(() -> p.setOnline(online));
		}
	}

	private void collectGuests(ClanChannel channel, List<OnlineGuest> out)
	{
		if (channel == null)
		{
			return;
		}

		String clanName = channel.getName() == null ? "" : Text.toJagexName(channel.getName());
		for (ClanChannelMember member : channel.getMembers())
		{
			if (isGuest(member) && member.getName() != null)
			{
				String name = Text.toJagexName(member.getName());
				if (!isLocalPlayer(name))
				{
					out.add(new OnlineGuest(name, member.getWorld(), clanName, false));
				}
			}
		}
	}

	private void collectGuests(FriendsChatManager manager, List<OnlineGuest> out)
	{
		if (manager == null)
		{
			return;
		}

		String chatName = friendsChatName(manager);
		for (FriendsChatMember member : manager.getMembers())
		{
			if (isGuest(member) && member.getName() != null)
			{
				String name = Text.toJagexName(member.getName());
				if (!isLocalPlayer(name))
				{
					out.add(new OnlineGuest(name, member.getWorld(), chatName, true));
				}
			}
		}
	}

	// Guarded by this
	private void trimHistory()
	{
		// Limited per chat type, so a busy friends chat cannot push out the clan history
		int max = config.maxEntries();
		int[] kept = new int[2];
		history.removeIf(event -> ++kept[event.isFriendsChat() ? 1 : 0] > max);
	}

	private synchronized List<GuestEvent> snapshot()
	{
		return new ArrayList<>(history);
	}

	private void saveAsync()
	{
		Filepath directory;
		List<GuestEvent> copy;
		synchronized (this)
		{
			if (dataDirectory == null)
			{
				// Not loaded yet; the load merges and saves these events
				return;
			}
			directory = dataDirectory;
			copy = new ArrayList<>(history);
		}
		executor.execute(() -> store.save(directory, copy));
	}

	private void refreshHistoryPanel()
	{
		ClanGuestsPanel p = panel;
		if (p != null)
		{
			List<GuestEvent> copy = snapshot();
			SwingUtilities.invokeLater(() -> p.setHistory(copy));
		}
	}

	void removeEvent(GuestEvent event)
	{
		synchronized (this)
		{
			history.remove(event);
		}
		saveAsync();
		refreshHistoryPanel();
	}

	void clearHistory(boolean friendsChat)
	{
		synchronized (this)
		{
			history.removeIf(event -> event.isFriendsChat() == friendsChat);
		}
		saveAsync();
		refreshHistoryPanel();
	}
}
