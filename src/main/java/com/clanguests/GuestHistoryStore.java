package com.clanguests;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.util.Filepath;

/**
 * Persists the join/leave history as history.json in the plugin's data directory.
 * All methods do disk IO and must not be called on the client thread.
 */
@Slf4j
@Singleton
class GuestHistoryStore
{
	private static final String FILE_NAME = "history.json";
	private static final String TEMP_FILE_NAME = "history.json.tmp";
	private static final Type LIST_TYPE = new TypeToken<List<GuestEvent>>()
	{
	}.getType();

	private final Gson gson;

	@Inject
	GuestHistoryStore(Gson gson)
	{
		this.gson = gson;
	}

	List<GuestEvent> load(Filepath directory)
	{
		Filepath file = directory.joinSegment(FILE_NAME);
		if (!file.exists())
		{
			return new ArrayList<>();
		}

		try (Reader reader = file.openBufferedReader())
		{
			List<GuestEvent> events = gson.fromJson(reader, LIST_TYPE);
			if (events == null)
			{
				return new ArrayList<>();
			}
			events.removeIf(e -> e == null || e.getName() == null || e.getType() == null);
			return events;
		}
		catch (IOException | JsonParseException ex)
		{
			log.warn("Unable to load clan guest history", ex);
			return new ArrayList<>();
		}
	}

	synchronized void save(Filepath directory, List<GuestEvent> events)
	{
		Filepath file = directory.joinSegment(FILE_NAME);
		Filepath temp = directory.joinSegment(TEMP_FILE_NAME);

		try
		{
			directory.createDirectories();
			try (Writer writer = temp.openBufferedWriter())
			{
				gson.toJson(events, LIST_TYPE, writer);
			}
			temp.moveTo(file, StandardCopyOption.REPLACE_EXISTING);
		}
		catch (IOException ex)
		{
			log.warn("Unable to save clan guest history", ex);
		}
	}
}
