package com.clanguests;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.Value;

/**
 * Holds friends chat leaves back for a while. A world hop looks like a leave followed by
 * a join, so a leave only counts once the player has not come back in time.
 * Only used on the client thread.
 */
class PendingLeaves
{
	/**
	 * About 30 seconds. Hops commonly take 10 to 15 seconds.
	 */
	static final int DELAY_TICKS = 50;

	@Value
	private static class Entry
	{
		GuestEvent event;
		int tick;
	}

	private final Map<String, Entry> entries = new LinkedHashMap<>();

	void add(GuestEvent event, int tick)
	{
		entries.put(key(event.getName()), new Entry(event, tick));
	}

	/**
	 * @return true if the player had a pending leave, meaning they only hopped worlds
	 */
	boolean cancel(String name)
	{
		return entries.remove(key(name)) != null;
	}

	/**
	 * Removes and returns the leaves which have waited long enough, oldest first.
	 */
	List<GuestEvent> takeExpired(int tick)
	{
		List<GuestEvent> expired = new ArrayList<>();
		for (Iterator<Entry> it = entries.values().iterator(); it.hasNext(); )
		{
			Entry entry = it.next();
			if (tick - entry.getTick() >= DELAY_TICKS)
			{
				expired.add(entry.getEvent());
				it.remove();
			}
		}
		return expired;
	}

	void clear()
	{
		entries.clear();
	}

	private static String key(String name)
	{
		return name.toLowerCase(Locale.ROOT);
	}
}
