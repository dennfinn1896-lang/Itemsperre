package de.ahc;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public class ClipConfig {
	public static String ffmpeg = "ffmpeg";
	public static int clipSeconds = 15;
	public static int fps = 20;
	public static int height = 720;
	public static boolean autoStart = false;
	public static String clipFolder = "";

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("aha-clips.json"); }

	static class Data { String ffmpeg = "ffmpeg"; int clipSeconds = 15; int fps = 20; int height = 720; boolean autoStart = false; String clipFolder = ""; }

	public static void load() {
		try {
			Path p = file();
			if (Files.exists(p)) {
				Data d = GSON.fromJson(Files.readString(p), Data.class);
				if (d != null) {
					ffmpeg = d.ffmpeg == null || d.ffmpeg.isBlank() ? "ffmpeg" : d.ffmpeg;
					seconds = Math.max(5, Math.min(60, d.clipSeconds));
					fps = Math.max(10, Math.min(60, d.fps));
					height = Math.max(240, Math.min(1080, d.height));
					autoStart = d.autoStart;
					clipFolder = d.clipFolder == null ? "" : d.clipFolder.trim();
				}
			} else {
				Files.writeString(p, GSON.toJson(new Data()));
			}
		} catch (Exception e) {
			System.err.println("[Aha Clips] Config: " + e);
		}
	}

	public static Path clipDir() {
		if (!clipFolder.isEmpty()) return Path.of(clipFolder);
		return Path.of(System.getProperty("user.home"), "Videos", "Aufzeichnungen");
	}
}
