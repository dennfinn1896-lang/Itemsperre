package de.ahh;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public class ClipConfig {
	public static String ffmpeg = "ffmpeg";
	public static int seconds = 15;
	public static int fps = 15;
	public static int height = 720;
	/** libx264 (CPU), oder h264_nvenc (Nvidia) / h264_amf (AMD) / h264_qsv (Intel) = schont die CPU. */
	/** Nur aufnehmen, solange ein Container (AH, Truhe) offen ist, plus 3 Sekunden danach. Schont die FPS in der Welt. */
	public static boolean onlyInMenus = true;
	public static String encoder = "libx264";
	public static String clipFolder = "";

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("aha-clips.json"); }

	static class Data { String ffmpeg = "ffmpeg"; int clipSeconds = 15; int captureFps = 15; int videoHeight = 720; boolean onlyInMenus = true; String encoder = "libx264"; String clipFolder = ""; }

	public static void load() {
		try {
			Path p = file();
			if (Files.exists(p)) {
				Data d = GSON.fromJson(Files.readString(p), Data.class);
				if (d != null) {
					ffmpeg = d.ffmpeg == null || d.ffmpeg.isBlank() ? "ffmpeg" : d.ffmpeg;
					seconds = Math.max(5, Math.min(60, d.clipSeconds));
					fps = Math.max(8, Math.min(60, d.captureFps));
					height = Math.max(240, Math.min(1080, d.videoHeight));
					onlyInMenus = d.onlyInMenus;
					encoder = d.encoder == null || d.encoder.isBlank() ? "libx264" : d.encoder.trim();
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
