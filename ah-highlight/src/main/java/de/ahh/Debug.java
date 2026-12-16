package de.ahh;

import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.fabricmc.loader.api.FabricLoader;

/** Schreibt jeden Schritt des Auto-Kaufs nach config/ahhighlight-debug.log (wird bei jedem Spielstart neu angelegt). */
public final class Debug {
	private static BufferedWriter out;
	private static boolean tried;
	private static int lines;
	private static final DateTimeFormatter T = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

	private Debug() {}

	public static synchronized void log(String s) {
		try {
			if (!tried) {
				tried = true;
				Path p = FabricLoader.getInstance().getConfigDir().resolve("ahhighlight-debug.log");
				out = Files.newBufferedWriter(p, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
			}
			if (out == null || lines > 4000) return;
			lines++;
			out.write(LocalTime.now().format(T) + "  " + s + "\n");
			out.flush();
		} catch (Throwable ignored) { }
	}
}
