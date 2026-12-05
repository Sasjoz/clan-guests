package com.clanguests;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.RuneLite;

/**
 * Persists the join/leave history to ~/.runelite/clan-guests/history.json.
 */
@Slf4j
@Singleton
class GuestHistoryStore
{
	private static final File DIR = new File(RuneLite.RUNELITE_DIR, "clan-guests");
	private static final File FILE = new File(DIR, "history.json");
	private static final Type LIST_TYPE = new TypeToken<List<GuestEvent>>()
	{
	}.getType();

	private final Gson gson;

	@Inject
	GuestHistoryStore(Gson gson)
	{
		this.gson = gson;
	}

	List<GuestEvent> load()
	{
		if (!FILE.exists())
		{
			return new ArrayList<>();
		}

		try (Reader reader = Files.newBufferedReader(FILE.toPath(), StandardCharsets.UTF_8))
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

	synchronized void save(List<GuestEvent> events)
	{
		if (!DIR.exists() && !DIR.mkdirs())
		{
			log.warn("Unable to create directory {}", DIR);
			return;
		}

		File tmp = new File(DIR, "history.json.tmp");
		try (Writer writer = Files.newBufferedWriter(tmp.toPath(), StandardCharsets.UTF_8))
		{
			gson.toJson(events, LIST_TYPE, writer);
		}
		catch (IOException ex)
		{
			log.warn("Unable to save clan guest history", ex);
			return;
		}

		try
		{
			Files.move(tmp.toPath(), FILE.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		}
		catch (IOException ex)
		{
			try
			{
				Files.move(tmp.toPath(), FILE.toPath(), StandardCopyOption.REPLACE_EXISTING);
			}
			catch (IOException ex2)
			{
				log.warn("Unable to save clan guest history", ex2);
			}
		}
	}
}
