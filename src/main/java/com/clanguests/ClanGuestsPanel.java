package com.clanguests;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.IconTextField;

class ClanGuestsPanel extends PluginPanel
{
	private static final int MAX_ROWS = 500;
	private static final int MAX_ONLINE_ROWS = 100;
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
	private static final DateTimeFormatter SHORT_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH);
	private static final Color JOIN_COLOR = ColorScheme.PROGRESS_COMPLETE_COLOR;
	private static final Color LEAVE_COLOR = ColorScheme.PROGRESS_ERROR_COLOR;

	private enum Filter
	{
		ALL("All"),
		JOINED("Joins only"),
		LEFT("Leaves only");

		private final String label;

		Filter(String label)
		{
			this.label = label;
		}

		boolean matches(GuestEvent event)
		{
			switch (this)
			{
				case JOINED:
					return event.getType() == GuestEvent.Type.JOINED;
				case LEFT:
					return event.getType() == GuestEvent.Type.LEFT;
				default:
					return true;
			}
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	private final ClanGuestsPlugin plugin;
	private final ClanGuestsConfig config;
	private final JToggleButton clanButton = new JToggleButton("Clan", true);
	private final JToggleButton friendsChatButton = new JToggleButton("Friends chat");
	private final IconTextField searchBar = new IconTextField();
	private final JComboBox<Filter> filterBox = new JComboBox<>(Filter.values());
	private final JLabel onlineTitle = new JLabel();
	private final JPanel onlineList = new JPanel(new DynamicGridLayout(0, 1, 0, 2));
	private final JLabel historyTitle = new JLabel();
	private final JPanel historyList = new JPanel(new DynamicGridLayout(0, 1, 0, 2));

	/**
	 * Compact history groups which have been clicked, by chat type, date and lowercase player name.
	 */
	private final Set<String> toggledGroups = new HashSet<>();

	private List<GuestEvent> history = Collections.emptyList();
	private List<OnlineGuest> online = Collections.emptyList();

	ClanGuestsPanel(ClanGuestsPlugin plugin, ClanGuestsConfig config)
	{
		this.plugin = plugin;
		this.config = config;

		setLayout(new BorderLayout(0, 8));
		setBorder(new EmptyBorder(10, 10, 10, 10));
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		// Header
		JLabel title = new JLabel("Guest Tracker");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);

		JButton clearButton = new JButton("Clear");
		clearButton.setToolTipText("Delete the join/leave history of the selected chat type");
		clearButton.setFocusable(false);
		clearButton.addActionListener(e ->
		{
			boolean friendsChat = friendsChatButton.isSelected();
			int result = JOptionPane.showConfirmDialog(this,
				"Delete the entire " + (friendsChat ? "friends chat" : "clan") + " guest history?", "Guest Tracker",
				JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
			if (result == JOptionPane.YES_OPTION)
			{
				plugin.clearHistory(friendsChat);
			}
		});

		JPanel header = new JPanel(new BorderLayout());
		header.setOpaque(false);
		header.add(title, BorderLayout.WEST);
		header.add(clearButton, BorderLayout.EAST);

		// Chat type buttons
		ButtonGroup chatTypes = new ButtonGroup();
		JPanel chatTypeButtons = new JPanel(new GridLayout(1, 2, 5, 0));
		chatTypeButtons.setOpaque(false);
		for (JToggleButton button : new JToggleButton[]{clanButton, friendsChatButton})
		{
			button.setFocusable(false);
			button.addActionListener(e ->
			{
				rebuildOnline();
				rebuildHistory();
			});
			chatTypes.add(button);
			chatTypeButtons.add(button);
		}
		clanButton.setToolTipText("Show clan chat guests");
		friendsChatButton.setToolTipText("Show friends chat guests");

		// Search + filter
		searchBar.setIcon(IconTextField.Icon.SEARCH);
		searchBar.setPreferredSize(new Dimension(PANEL_WIDTH - 20, 30));
		searchBar.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		searchBar.setHoverBackgroundColor(ColorScheme.DARK_GRAY_HOVER_COLOR);
		searchBar.setToolTipText("Search by player name");
		searchBar.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				rebuildHistory();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				rebuildHistory();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				rebuildHistory();
			}
		});

		filterBox.setFocusable(false);
		filterBox.addActionListener(e -> rebuildHistory());

		JPanel controls = new JPanel(new DynamicGridLayout(0, 1, 0, 5));
		controls.setOpaque(false);
		controls.add(header);
		controls.add(chatTypeButtons);
		controls.add(searchBar);
		controls.add(filterBox);

		// Sections
		styleSectionTitle(onlineTitle);
		styleSectionTitle(historyTitle);
		onlineTitle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		onlineTitle.setIconTextGap(5);
		onlineTitle.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				if (SwingUtilities.isLeftMouseButton(e))
				{
					if (friendsChatButton.isSelected())
					{
						config.setFriendsChatOnlineHidden(!config.friendsChatOnlineHidden());
					}
					else
					{
						config.setClanOnlineHidden(!config.clanOnlineHidden());
					}
					rebuildOnline();
				}
			}
		});
		onlineList.setOpaque(false);
		historyList.setOpaque(false);

		JPanel body = new JPanel(new DynamicGridLayout(0, 1, 0, 6));
		body.setOpaque(false);
		body.add(onlineTitle);
		body.add(onlineList);
		body.add(historyTitle);
		body.add(historyList);

		add(controls, BorderLayout.NORTH);
		add(body, BorderLayout.CENTER);

		rebuildOnline();
		rebuildHistory();
	}

	void setHistory(List<GuestEvent> history)
	{
		this.history = history;
		rebuildHistory();
	}

	void setOnline(List<OnlineGuest> online)
	{
		this.online = online;
		rebuildOnline();
	}

	private void rebuildOnline()
	{
		onlineList.removeAll();
		boolean friendsChat = friendsChatButton.isSelected();
		List<OnlineGuest> online = new ArrayList<>(this.online);
		online.removeIf(guest -> guest.isFriendsChat() != friendsChat);
		boolean hidden = friendsChat ? config.friendsChatOnlineHidden() : config.clanOnlineHidden();
		onlineTitle.setText("Guests online now (" + online.size() + ")");
		onlineTitle.setIcon(new ArrowIcon(!hidden));
		onlineTitle.setToolTipText(hidden ? "Click to show the list" : "Click to hide the list");

		if (hidden)
		{
			// Only the title with the count is shown
		}
		else if (online.isEmpty())
		{
			onlineList.add(emptyLabel(friendsChat && !config.trackFriendsChat()
				? "Friends chat tracking is off in settings"
				: "No guests in chat"));
		}
		else
		{
			for (OnlineGuest guest : online.subList(0, Math.min(online.size(), MAX_ONLINE_ROWS)))
			{
				onlineList.add(onlineRow(guest));
			}
			if (online.size() > MAX_ONLINE_ROWS)
			{
				onlineList.add(emptyLabel("and " + (online.size() - MAX_ONLINE_ROWS) + " more"));
			}
		}

		onlineList.revalidate();
		onlineList.repaint();
	}

	private void rebuildHistory()
	{
		historyList.removeAll();
		boolean friendsChat = friendsChatButton.isSelected();
		List<GuestEvent> history = new ArrayList<>(this.history);
		history.removeIf(event -> event.isFriendsChat() != friendsChat);

		String query = searchBar.getText() == null ? "" : searchBar.getText().trim().toLowerCase(Locale.ROOT);
		Filter filter = (Filter) filterBox.getSelectedItem();
		if (filter == null)
		{
			filter = Filter.ALL;
		}

		boolean compact = config.compactHistory();
		int matches = 0;
		LocalDate lastDate = null;
		LocalDate today = LocalDate.now();
		// Compact view: one group per player for the day being read, newest first
		Map<String, List<GuestEvent>> groups = new LinkedHashMap<>();

		for (GuestEvent event : history)
		{
			if (!filter.matches(event)
				|| (!query.isEmpty() && !event.getName().toLowerCase(Locale.ROOT).contains(query)))
			{
				continue;
			}

			matches++;
			if (matches > MAX_ROWS)
			{
				continue;
			}

			ZonedDateTime time = Instant.ofEpochMilli(event.getTimestamp()).atZone(ZoneId.systemDefault());
			LocalDate date = time.toLocalDate();
			if (!date.equals(lastDate))
			{
				addGroups(groups, lastDate, query);
				historyList.add(dayHeader(date, today));
				lastDate = date;
			}

			if (compact)
			{
				groups.computeIfAbsent(event.getName().toLowerCase(Locale.ROOT), k -> new ArrayList<>()).add(event);
			}
			else
			{
				historyList.add(historyRow(event, time));
			}
		}
		addGroups(groups, lastDate, query);

		historyTitle.setText("History (" + matches + ")");

		if (matches == 0)
		{
			historyList.add(emptyLabel(history.isEmpty()
				? "No guests have joined or left yet"
				: "No entries match your search"));
		}
		else if (matches > MAX_ROWS)
		{
			historyList.add(emptyLabel("Showing newest " + MAX_ROWS + ". Search to narrow down."));
		}

		historyList.revalidate();
		historyList.repaint();
	}

	/**
	 * Adds the compact rows for one day and empties the groups for the next.
	 */
	private void addGroups(Map<String, List<GuestEvent>> groups, LocalDate date, String query)
	{
		groups.forEach((name, events) ->
		{
			GuestEvent latest = events.get(0);
			if (events.size() == 1)
			{
				historyList.add(compactRow(latest, latest.getName(), null));
				return;
			}

			// Groups start closed, except when searching for exactly this player
			String key = friendsChatButton.isSelected() + " " + date + " " + name;
			boolean open = name.equals(query) != toggledGroups.contains(key);

			JPanel header = compactRow(latest, latest.getName() + " (" + events.size() + ")", new ArrowIcon(open));
			header.setToolTipText(latest.getName() + ": " + events.size() + " entries. Click to " + (open ? "close" : "open"));
			header.setComponentPopupMenu(namePopup(latest.getName()));
			header.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			header.addMouseListener(new MouseAdapter()
			{
				@Override
				public void mousePressed(MouseEvent e)
				{
					if (SwingUtilities.isLeftMouseButton(e))
					{
						if (!toggledGroups.remove(key))
						{
							toggledGroups.add(key);
						}
						rebuildHistory();
					}
				}
			});
			historyList.add(header);

			if (open)
			{
				for (GuestEvent event : events)
				{
					historyList.add(groupEntryRow(event));
				}
			}
		});
		groups.clear();
	}

	private JPanel compactRow(GuestEvent event, String title, Icon icon)
	{
		JLabel name = new JLabel(title);
		name.setIcon(icon);
		name.setIconTextGap(4);
		name.setFont(FontManager.getRunescapeSmallFont());
		name.setForeground(Color.WHITE);

		return singleLineRow(event, name, SHORT_TIME_FORMAT, 0);
	}

	private JPanel groupEntryRow(GuestEvent event)
	{
		return singleLineRow(event, new JLabel(), TIME_FORMAT, 12);
	}

	private JPanel singleLineRow(GuestEvent event, JLabel left, DateTimeFormatter format, int indent)
	{
		boolean joined = event.getType() == GuestEvent.Type.JOINED;
		Color color = joined ? JOIN_COLOR : LEAVE_COLOR;
		ZonedDateTime time = Instant.ofEpochMilli(event.getTimestamp()).atZone(ZoneId.systemDefault());

		JLabel status = new JLabel((joined ? "Joined" : "Left")
			+ (event.getWorld() > 0 ? " W" + event.getWorld() : ""));
		status.setFont(FontManager.getRunescapeSmallFont());
		status.setForeground(color);

		JLabel clock = new JLabel(format.format(time));
		clock.setFont(FontManager.getRunescapeSmallFont());
		clock.setForeground(ColorScheme.LIGHT_GRAY_COLOR);

		JPanel right = new JPanel(new BorderLayout(6, 0));
		right.setOpaque(false);
		right.add(status, BorderLayout.CENTER);
		right.add(clock, BorderLayout.EAST);

		JPanel content = new JPanel(new BorderLayout(4, 0));
		content.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		content.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 3, 0, 0, color),
			new EmptyBorder(2, 5, 2, 5)));
		content.add(left, BorderLayout.CENTER);
		content.add(right, BorderLayout.EAST);
		if (indent > 0)
		{
			content.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, indent, 0, 0, ColorScheme.DARK_GRAY_COLOR), content.getBorder()));
		}
		finishHistoryRow(content, event, time);
		return content;
	}

	/**
	 * Small open/closed arrow. Painted because the RuneScape font has no arrow characters.
	 */
	private static class ArrowIcon implements Icon
	{
		private final boolean open;

		ArrowIcon(boolean open)
		{
			this.open = open;
		}

		@Override
		public void paintIcon(Component c, Graphics g, int x, int y)
		{
			g.setColor(ColorScheme.LIGHT_GRAY_COLOR);
			for (int i = 0; i < 4; i++)
			{
				if (open)
				{
					g.drawLine(x + i, y + 2 + i, x + 6 - i, y + 2 + i);
				}
				else
				{
					g.drawLine(x + 2 + i, y + i, x + 2 + i, y + 6 - i);
				}
			}
		}

		@Override
		public int getIconWidth()
		{
			return 7;
		}

		@Override
		public int getIconHeight()
		{
			return 7;
		}
	}

	private void finishHistoryRow(JPanel row, GuestEvent event, ZonedDateTime time)
	{
		String channel = event.getClanName() == null || event.getClanName().isEmpty()
			? "" : " " + event.getClanName() + (event.isFriendsChat() ? " (FC)" : "");
		row.setToolTipText(event.getName()
			+ (event.getType() == GuestEvent.Type.JOINED ? " joined" : " left") + channel + " at "
			+ DATE_FORMAT.format(time) + " " + TIME_FORMAT.format(time));

		JPopupMenu menu = namePopup(event.getName());
		JMenuItem remove = new JMenuItem("Remove entry");
		remove.addActionListener(e -> plugin.removeEvent(event));
		menu.add(remove);
		attachPopup(row, menu);
	}

	private JPanel historyRow(GuestEvent event, ZonedDateTime time)
	{
		boolean joined = event.getType() == GuestEvent.Type.JOINED;
		Color color = joined ? JOIN_COLOR : LEAVE_COLOR;

		JLabel name = new JLabel(event.getName());
		name.setFont(FontManager.getRunescapeSmallFont());
		name.setForeground(Color.WHITE);

		JLabel clock = new JLabel(TIME_FORMAT.format(time));
		clock.setFont(FontManager.getRunescapeSmallFont());
		clock.setForeground(ColorScheme.LIGHT_GRAY_COLOR);

		StringBuilder detail = new StringBuilder(joined ? "Joined" : "Left");
		if (event.getWorld() > 0)
		{
			detail.append(" · W").append(event.getWorld());
		}
		if (event.getClanName() != null && !event.getClanName().isEmpty())
		{
			detail.append(" · ").append(event.getClanName());
		}
		if (event.isFriendsChat())
		{
			detail.append(" (FC)");
		}

		JLabel status = new JLabel(detail.toString());
		status.setFont(FontManager.getRunescapeSmallFont());
		status.setForeground(color);

		JPanel top = new JPanel(new BorderLayout(5, 0));
		top.setOpaque(false);
		top.add(name, BorderLayout.CENTER);
		top.add(clock, BorderLayout.EAST);

		JPanel row = new JPanel(new BorderLayout(0, 2));
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 3, 0, 0, color),
			new EmptyBorder(4, 6, 4, 6)));
		row.add(top, BorderLayout.NORTH);
		row.add(status, BorderLayout.SOUTH);
		finishHistoryRow(row, event, time);
		return row;
	}

	private JPanel onlineRow(OnlineGuest guest)
	{
		JLabel name = new JLabel(guest.getName());
		name.setFont(FontManager.getRunescapeSmallFont());
		name.setForeground(Color.WHITE);

		String info = (guest.getWorld() > 0 ? "W" + guest.getWorld() : "")
			+ (guest.getClanName().isEmpty() ? "" : (guest.getWorld() > 0 ? " · " : "") + guest.getClanName());
		JLabel detail = new JLabel(info);
		detail.setFont(FontManager.getRunescapeSmallFont());
		detail.setForeground(ColorScheme.LIGHT_GRAY_COLOR);

		JPanel row = new JPanel(new BorderLayout(5, 0));
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 3, 0, 0, ColorScheme.BRAND_ORANGE),
			new EmptyBorder(4, 6, 4, 6)));
		row.add(name, BorderLayout.CENTER);
		row.add(detail, BorderLayout.EAST);

		attachPopup(row, namePopup(guest.getName()));
		return row;
	}

	private JPopupMenu namePopup(String playerName)
	{
		JPopupMenu menu = new JPopupMenu();
		menu.setBorder(new EmptyBorder(5, 5, 5, 5));

		JMenuItem copy = new JMenuItem("Copy name");
		copy.addActionListener(e -> Toolkit.getDefaultToolkit().getSystemClipboard()
			.setContents(new StringSelection(playerName), null));
		menu.add(copy);

		JMenuItem showHistory = new JMenuItem("Show history for player");
		showHistory.addActionListener(e -> searchBar.setText(playerName));
		menu.add(showHistory);

		return menu;
	}

	private static void attachPopup(JComponent root, JPopupMenu menu)
	{
		root.setComponentPopupMenu(menu);
		for (Component child : root.getComponents())
		{
			if (child instanceof JComponent)
			{
				((JComponent) child).setInheritsPopupMenu(true);
				attachPopup((JComponent) child, null);
			}
		}
	}

	private static JLabel dayHeader(LocalDate date, LocalDate today)
	{
		String text;
		if (date.equals(today))
		{
			text = "Today";
		}
		else if (date.equals(today.minusDays(1)))
		{
			text = "Yesterday";
		}
		else
		{
			text = DATE_FORMAT.format(date);
		}

		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(ColorScheme.BRAND_ORANGE);
		label.setBorder(new EmptyBorder(6, 0, 2, 0));
		return label;
	}

	private static JLabel emptyLabel(String text)
	{
		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(ColorScheme.MEDIUM_GRAY_COLOR);
		label.setBorder(new EmptyBorder(4, 0, 4, 0));
		return label;
	}

	private static void styleSectionTitle(JLabel label)
	{
		label.setFont(FontManager.getRunescapeBoldFont());
		label.setForeground(Color.WHITE);
		label.setBorder(new EmptyBorder(6, 0, 0, 0));
	}
}
