package com.clanguests;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A single join or leave of a player in a clan chat channel.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GuestEvent
{
	public enum Type
	{
		JOINED,
		LEFT
	}

	private String name;
	private Type type;
	private long timestamp;
	private int world;
	private String clanName;
	/**
	 * True when this happened in the clan chat the local player was visiting as a guest.
	 */
	private boolean guestChannel;
}
