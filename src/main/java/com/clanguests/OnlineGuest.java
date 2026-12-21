package com.clanguests;

import lombok.Value;

/**
 * A guest currently present in a tracked clan or friends chat channel.
 */
@Value
class OnlineGuest
{
	String name;
	int world;
	String clanName;
	boolean friendsChat;
}
