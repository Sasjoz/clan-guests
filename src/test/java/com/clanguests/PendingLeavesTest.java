package com.clanguests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import com.google.gson.Gson;
import java.util.Collections;
import org.junit.Test;

public class PendingLeavesTest
{
	private final PendingLeaves pending = new PendingLeaves();

	private static GuestEvent leave(String name)
	{
		return new GuestEvent(name, GuestEvent.Type.LEFT, 1L, 302, "Chat", false, true);
	}

	@Test
	public void leaveIsReportedOnceAfterDelay()
	{
		GuestEvent event = leave("Bob");
		pending.add(event, 100);
		assertTrue(pending.takeExpired(100 + PendingLeaves.DELAY_TICKS - 1).isEmpty());
		assertEquals(Collections.singletonList(event), pending.takeExpired(100 + PendingLeaves.DELAY_TICKS));
		assertTrue(pending.takeExpired(200).isEmpty());
	}

	@Test
	public void rejoinCancelsLeave()
	{
		pending.add(leave("Bob"), 100);
		assertFalse(pending.cancel("Alice"));
		assertTrue(pending.cancel("bob"));
		assertFalse(pending.cancel("bob"));
		assertTrue(pending.takeExpired(200).isEmpty());
	}

	@Test
	public void historySavedByOldVersionStillLoads()
	{
		GuestEvent event = new Gson().fromJson("{\"name\":\"Bob\",\"type\":\"JOINED\",\"timestamp\":5,"
			+ "\"world\":302,\"clanName\":\"Clan\",\"guestChannel\":false}", GuestEvent.class);
		assertEquals(new GuestEvent("Bob", GuestEvent.Type.JOINED, 5L, 302, "Clan", false, false), event);
	}
}
