package de.ahh;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.network.chat.Component;

/**
 * Nimmt das Spiel auf, solange der Clip-Modus von Aha Highlights (Taste U) an ist.
 * Dann zeichnet Aha Highlights nichts, das Bild ist also sauber. Das Spielbild selbst wird nicht veraendert.
 */
public class Recorder {
	private static boolean busy = false;
	private static boolean active = false;
	private static boolean failed = false;
	private static long last = 0;
	private static long lastCall = 0;
	private static long lastMenuAt = 0;
	private static boolean cleaned = false;
	private static double frameMs = 8;
	private static int errors = 0;
	private static volatile boolean saving = false;
	private static volatile long lastFrameAt = 0;
	private static boolean started = false;

	private static final BlockingQueue<Frame> QUEUE = new ArrayBlockingQueue<>(12);
	private static Thread writer;
	private static volatile Process proc;
	private static volatile boolean stopWriter = false;
	private static String pendingMsg;

	private record Frame(int w, int h, int[] px) {}

	static Path bufferDir() { return FabricLoader.getInstance().getGameDir().resolve("aha-clips-buffer"); }
	static Path clipDir() { return ClipConfig.clipDir(); }

	public static void toggle() {
		if (failed) failed = false;
		active = !active;
		msg(active ? "Aha Clips: Aufnahme AN (K = letzte Sekunden speichern)" : "Aha Clips: Aufnahme AUS");
		if (!active) stopFfmpeg();
	}

	public static void tick() {
		if (!started) {
			started = true;
			Runtime.getRuntime().addShutdownHook(new Thread(Recorder::stopFfmpeg));
		}
		if (pendingMsg != null) {
			String m = pendingMsg; pendingMsg = null;
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) mc.player.sendSystemMessage(Component.literal(m));
		}
	}

	static void msg(String s) { pendingMsg = s; }

	/** Nimmt gerade auf? Dann werden die Aha-Markierungen erst NACH der Aufnahme aufs Bild gezeichnet. */
	public static boolean recording() {
		if (!active || failed) return false;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) return false;
		if (!ClipConfig.onlyInMenus) return true;
		long now = System.currentTimeMillis();
		if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) lastMenuAt = now;
		return now - lastMenuAt < 3000;
	}

	/** Nach dem normalen GUI-Zeichnen: nur im Clip-Modus (Aha-Overlay aus) das fertige Bild aufnehmen. */
	public static void afterGui(GuiRenderer gr) {
		if (busy) return;
		if (recording()) {
			long now = System.currentTimeMillis();
			// Läuft das Spiel selbst schon langsam, wird noch seltener aufgenommen (schont die FPS)
			long dt = lastCall == 0 ? 0 : now - lastCall;
			lastCall = now;
			if (dt > 0 && dt < 1000) frameMs = frameMs * 0.9 + dt * 0.1;
			int slow = frameMs > 33 ? 4 : frameMs > 22 ? 2 : 1;
			if (now - last >= slow * 1000L / ClipConfig.fps) {
				last = now;
				try {
					Minecraft mc = Minecraft.getInstance();
					int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
					int down = 1;
					for (int d = Math.max(1, h / ClipConfig.height); d >= 1; d--) {
						if (w % d == 0 && h % d == 0) { down = d; break; }
					}
					// Bild ist jetzt fertig, aber noch OHNE Aha-Markierungen
					Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), down, Recorder::onImage);
					errors = 0;
				} catch (Throwable t) {
					System.err.println("[Aha Clips] Bildfehler: " + t);
					if (++errors == 1) msg("Aha Clips: Bildfehler: " + t);
					if (errors >= 30) {
						failed = true;
						msg("Aha Clips: zu viele Fehler - Aufnahme aus (I = neu starten): " + t);
					}
				}
			}
		}
		// Jetzt die Markierungen obendrauf zeichnen: du siehst sie, der Clip nicht
		if (Overlay.pending()) {
			busy = true;
			try {
				Overlay.flush();
				gr.render();
			} catch (Throwable t) {
				System.err.println("[Aha Clips] Overlay-Fehler: " + t);
				failed = true;
				msg("Aha Clips: Overlay-Fehler - Aufnahme aus: " + t);
			} finally {
				Overlay.clear();
				busy = false;
			}
		}
	}

	private static void onImage(NativeImage img) {
		try {
			int w = img.getWidth(), h = img.getHeight();
			int[] px = img.getPixelsABGR();
			lastFrameAt = System.currentTimeMillis();
			QUEUE.offer(new Frame(w, h, px)); // voll = Bild verwerfen; Umwandeln macht der Schreib-Thread
			ensureWriter();
		} catch (Throwable t) {
			System.err.println("[Aha Clips] Bild: " + t);
		} finally {
			img.close();
		}
	}

	private static synchronized void ensureWriter() {
		if (writer != null && writer.isAlive()) return;
		stopWriter = false;
		writer = new Thread(Recorder::writeLoop, "aha-clips-writer");
		writer.setDaemon(true);
		writer.setPriority(Thread.MIN_PRIORITY);
		writer.start();
	}

	private static void writeLoop() {
		int cw = -1, ch = -1, idle = 0;
		OutputStream out = null;
		byte[] buf = null;
		try {
			while (!stopWriter) {
				Frame f = QUEUE.poll(500, java.util.concurrent.TimeUnit.MILLISECONDS);
				if (f == null) { if (proc != null && ++idle >= 6) { closeProc(); cw = -1; ch = -1; idle = 0; } continue; }
				idle = 0;
				if (f.w != cw || f.h != ch || proc == null || !proc.isAlive()) {
					closeProc();
					cw = f.w; ch = f.h;
					out = startFfmpeg(cw, ch);
					if (out == null) { failed = true; msg("Aha Clips: ffmpeg nicht gefunden (config/aha-clips.json)"); return; }
				}
				int n = f.px.length * 4;
				if (buf == null || buf.length != n) buf = new byte[n];
				ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().put(f.px);
				out.write(buf, 0, n);
			}
		} catch (Throwable t) {
			System.err.println("[Aha Clips] Schreiben: " + t);
			failed = true;
			msg("Aha Clips: ffmpeg-Fehler - Aufnahme aus");
		} finally {
			closeProc();
		}
	}

	private static OutputStream startFfmpeg(int w, int h) {
		try {
			Path dir = bufferDir();
			Files.createDirectories(dir);
			if (!cleaned) {
				cleaned = true;
				try (var s = Files.list(dir)) { s.forEach(p -> p.toFile().delete()); }
			}
			List<String> c = new ArrayList<>(List.of(
				ClipConfig.ffmpeg, "-y", "-loglevel", "error",
				"-use_wallclock_as_timestamps", "1",
				"-f", "rawvideo", "-pix_fmt", "rgba", "-s", w + "x" + h, "-i", "-",
				"-vf", "scale=-2:min(" + ClipConfig.height + "\\,ih),format=yuv420p",
				"-fps_mode", "cfr", "-r", String.valueOf(ClipConfig.fps),
				"-threads", "2"));
			c.addAll(encoderArgs());
			c.addAll(List.of("-force_key_frames", "expr:gte(t,n_forced*1)",
				"-f", "segment", "-segment_time", "1", "-segment_wrap", "90",
				"-segment_format", "mpegts", dir.resolve("seg%02d.ts").toString()));
			ProcessBuilder pb = new ProcessBuilder(c);
			pb.redirectErrorStream(true);
			pb.redirectOutput(dir.resolve("ffmpeg.log").toFile());
			Process p = pb.start();
			proc = p;
			return p.getOutputStream();
		} catch (Throwable t) {
			System.err.println("[Aha Clips] ffmpeg-Start: " + t);
			return null;
		}
	}

	private static List<String> encoderArgs() {
		String e = ClipConfig.encoder;
		if (e.equals("h264_nvenc")) return List.of("-c:v", e, "-preset", "p1", "-tune", "ll", "-cq", "30");
		if (!e.equals("libx264")) return List.of("-c:v", e);
		return List.of("-c:v", "libx264", "-preset", "ultrafast", "-tune", "zerolatency", "-crf", "30");
	}

	private static void closeProc() {
		Process p = proc;
		proc = null;
		if (p == null) return;
		try { p.getOutputStream().close(); } catch (Throwable ignored) { }
		try { if (!p.waitFor(3, java.util.concurrent.TimeUnit.SECONDS)) p.destroy(); } catch (Throwable ignored) { }
	}

	private static void stopFfmpeg() {
		stopWriter = true;
		QUEUE.clear();
		Process p = proc;
		if (p != null) p.destroy();
	}

	/** Letzte Sekunden als mp4 speichern. */
	public static void saveClip() {
		if (!active) { msg("Aha Clips: Aufnahme ist aus (I)"); return; }
		if (saving) { msg("Aha Clips: speichert noch ..."); return; }
		if (System.currentTimeMillis() - lastFrameAt > 20000) { msg("Aha Clips: keine aktuelle Aufnahme (I = Aufnahme an?)"); return; }
		saving = true;
		msg("Aha Clips: speichere Clip ...");
		int need = ClipConfig.seconds + 1;
		Thread t = new Thread(() -> {
			try {
				File[] segs = bufferDir().toFile().listFiles((d, n) -> n.endsWith(".ts"));
				if (segs == null || segs.length == 0) { msg("Aha Clips: noch nichts aufgenommen"); return; }
				List<File> list = new ArrayList<>(List.of(segs));
				list.sort(Comparator.comparingLong(File::lastModified));
				if (list.size() > need) list = list.subList(list.size() - need, list.size());
				Path tmp = Files.createTempDirectory(bufferDir(), "save");
				List<String> names = new ArrayList<>();
				int i = 0;
				for (File f : list) {
					Path dst = tmp.resolve(String.format("p%03d.ts", i++));
					Files.copy(f.toPath(), dst, StandardCopyOption.REPLACE_EXISTING);
					names.add(dst.getFileName().toString());
				}
				Files.createDirectories(clipDir());
				Path out = clipDir().resolve("clip-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS")) + ".mp4");
				// Segmente als rohe Bytes zusammenhaengen und neu kodieren: robust gegen kaputte Zeitstempel/Keyframes
				Process p = new ProcessBuilder(ClipConfig.ffmpeg, "-y", "-loglevel", "error", "-fflags", "+genpts+discardcorrupt",
					"-i", "concat:" + String.join("|", names), "-threads", "2", "-c:v", "libx264", "-preset", "ultrafast", "-crf", "24",
					"-pix_fmt", "yuv420p", "-movflags", "+faststart", out.toString())
					.directory(tmp.toFile()).redirectErrorStream(true).redirectOutput(tmp.resolve("concat.log").toFile()).start();
				int code = p.waitFor();
				msg(code == 0 ? "Aha Clips: gespeichert -> " + out : "Aha Clips: Speichern fehlgeschlagen");
				try (var s = Files.walk(tmp)) { s.sorted(Comparator.reverseOrder()).forEach(x -> x.toFile().delete()); }
			} catch (Throwable e) {
				System.err.println("[Aha Clips] Speichern: " + e);
				msg("Aha Clips: Speichern fehlgeschlagen");
			} finally {
				saving = false;
			}
		}, "aha-clips-save");
		t.setDaemon(true);
		t.start();
	}
}
