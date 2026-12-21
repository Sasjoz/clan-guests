package com.clanguests;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A single join or leave of a player in a clan or friends chat channel.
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
	/**
	 * Clan or friends chat name. Keeps its original field name so saved histories still load.
	 */
	private String clanName;
	/**
	 * True when this happened in the clan chat the local player was visiting as a guest.
	 */
	private boolean guestChannel;
	/**
	 * True when this happened in a friends chat rather than a clan chat.
	 */
	private boolean friendsChat;
}
