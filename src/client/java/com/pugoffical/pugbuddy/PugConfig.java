package com.pugoffical.pugbuddy;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

/** Remembers his name and whether he's turned on. */
public final class PugConfig {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("pugbuddy.properties");

	public static String name = "Pug";
	public static boolean enabled = true;

	private PugConfig() {
	}

	public static void load() {
		if (!Files.exists(FILE)) return;
		Properties props = new Properties();
		try (Reader reader = Files.newBufferedReader(FILE)) {
			props.load(reader);
			name = props.getProperty("name", name);
			enabled = Boolean.parseBoolean(props.getProperty("enabled", "true"));
		} catch (IOException | IllegalArgumentException e) {
			System.err.println("[Pug Buddy] Couldn't read config: " + e);
		}
	}

	public static void save() {
		Properties props = new Properties();
		props.setProperty("name", name);
		props.setProperty("enabled", Boolean.toString(enabled));
		try (Writer writer = Files.newBufferedWriter(FILE)) {
			props.store(writer, "Pug Buddy");
		} catch (IOException e) {
			System.err.println("[Pug Buddy] Couldn't save config: " + e);
		}
	}
}
