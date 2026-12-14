package de.ahc;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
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
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.network.chat.Component;

/**
 * Nimmt das Spiel auf. Pro Bild wird (ca. fps mal pro Sekunde) ein zweiter,
 * "sauberer" Durchgang gerendert: gleiche Welt, gleiche Oberflaeche, aber mit
 * ausgeschaltetem Aha-Highlights-Overlay. Nur dieses saubere Bild geht an ffmpeg.
 * Danach wird das normale Bild gezeichnet - der Spieler sieht alles wie immer.
 */
public class Recorder {
	private static Gui gui;
	private static DeltaTracker tracker;
	private static boolean argA, argB;

	private static boolean busy = false;
	private static boolean active = false;
	private static boolean failed = false;
	private static long last = 0;
	private static TextureTarget world;
	private static int worldW, worldH;
	private static boolean started = false;
	private static boolean started2 = false;

	private static final BlockingQueue<Frame> QUEUE = new ArrayBlockingQueue<>(12);
	private static Thread writer;
	private static volatile Process proc;
	private static volatile boolean stopWriter = false;
	private static String pendingMsg;

	private record Frame(int w, int h, byte[] data) {}

	static Path bufferDir() { return FabricLoader.getInstance().getGameDir().resolve("aha-clips-buffer"); }
	static Path clipDir() { return ClipConfig.clipDir(); }

	public static void remember(Gui g, DeltaTracker t, boolean a, boolean b) {
		if (busy) return;
		gui = g; tracker = t; argA = a; argB = b;
	}

	public static void toggle() {
		if (failed) { failed = false; started2 = false; }
		active = !active;
		msg(active ? "Aha Clips: Aufnahme AN" : "Aha Clips: Aufnahme AUS");
		if (!active) stopFfmpeg();
	}

	public static void tick() {
		if (!started) {
			started = true;
			active = ClipConfig.autoStart;
			Runtime.getRuntime().addShutdownHook(new Thread(Recorder::stopFfmpeg));
		}
		if (pendingMsg != null) {
			String m = pendingMsg; pendingMsg = null;
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) mc.player.sendSystemMessage(Component.literal(m));
		}
	}

	static void msg(String s) { pendingMsg = s; }

	private static boolean getClip() {
		try { return Class.forName("de.ahh.Config").getField("clipMode").getBoolean(null); }
		catch (Throwable t) { return false; }
	}

	private static void setClip(boolean v) {
		try {
			Class.forName("de.ahh.Config").getField("clipMode").setBoolean(null, v);
		} catch (Throwable ignored) { }
	}

	/** Wird direkt vor dem normalen GUI-Zeichnen aufgerufen. */
	public static void beforeGui(GuiRenderer gr) {
		if (!active || failed || busy || gui == null || proc == null && started2) return;
		long now = System.currentTimeMillis();
		if (now - last < 1000L / ClipConfig.fps) return;
		last = now;
		busy = true;
		boolean wasClip = false;
		boolean userClip = getClip();
		boolean consumed = false;
		try {
			Minecraft mc = Minecraft.getInstance();
			RenderTarget main = mc.gameRenderer.mainRenderTarget();
			int w = main.getColorTexture().getWidth(0), h = main.getColorTexture().getHeight(0);
			if (world == null || worldW != w || worldH != h) {
				if (world != null) world.destroyBuffers();
				world = new TextureTarget("ahaclips-world", w, h, true, main.getColorTexture().getFormat());
				worldW = w; worldH = h;
			}
			if (world.getColorTexture().getWidth(0) != w || world.getColorTexture().getHeight(0) != h)
				throw new IllegalStateException("Texturgroesse " + world.getColorTexture().getWidth(0) + "x" + world.getColorTexture().getHeight(0) + " != " + w + "x" + h);
			var enc = RenderSystem.getDevice().createCommandEncoder();
			// 1) Welt (ohne Oberflaeche) sichern
			enc.copyTextureToTexture(main.getColorTexture(), world.getColorTexture(), 0, 0, 0, 0, 0, w, h);
			// 2) sauberer Durchgang ohne Aha-Overlay
			setClip(true); wasClip = true;
			gui.extractRenderState(tracker, argA, argB);
			consumed = true;
			gr.render();
			gr.endFrame();
			int down = Math.max(1, (int) Math.ceil(h / (double) ClipConfig.height));
			Screenshot.takeScreenshot(main, down, Recorder::onImage);
			// 3) Welt zurueck, normalen Durchgang vorbereiten
			enc.copyTextureToTexture(world.getColorTexture(), main.getColorTexture(), 0, 0, 0, 0, 0, w, h);
			setClip(userClip); wasClip = false;
			gui.extractRenderState(tracker, argA, argB);
			consumed = false;
		} catch (Throwable t) {
			failed = true;
			System.err.println("[Aha Clips] Aufnahme-Fehler, deaktiviert: " + t);
			t.printStackTrace();
			msg("Aha Clips: Fehler - Aufnahme aus (siehe Log)");
		} finally {
			if (wasClip) setClip(userClip);
			if (consumed) { try { gui.extractRenderState(tracker, argA, argB); } catch (Throwable ignored) { } }
			busy = false;
		}
	}

	private static void onImage(NativeImage img) {
		try {
			int w = img.getWidth(), h = img.getHeight();
			int[] px = img.getPixelsABGR();
			ByteBuffer bb = ByteBuffer.allocate(px.length * 4).order(ByteOrder.LITTLE_ENDIAN);
			bb.asIntBuffer().put(px);
			QUEUE.offer(new Frame(w, h, bb.array())); // voll = Bild verwerfen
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
		writer.start();
	}

	private static void writeLoop() {
		int cw = -1, ch = -1;
		OutputStream out = null;
		try {
			while (!stopWriter) {
				Frame f = QUEUE.poll(500, java.util.concurrent.TimeUnit.MILLISECONDS);
				if (f == null) continue;
				if (f.w != cw || f.h != ch || proc == null || !proc.isAlive()) {
					closeProc();
					cw = f.w; ch = f.h;
					out = startFfmpeg(cw, ch);
					started2 = out != null;
					if (out == null) { failed = true; msg("Aha Clips: ffmpeg nicht gefunden (config/aha-clips.json)"); return; }
				}
				out.write(f.data);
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
			try (var s = Files.list(dir)) { s.forEach(p -> p.toFile().delete()); }
			List<String> c = new ArrayList<>(List.of(
				ClipConfig.ffmpeg, "-y", "-loglevel", "error",
				"-use_wallclock_as_timestamps", "1",
				"-f", "rawvideo", "-pix_fmt", "rgba", "-s", w + "x" + h, "-i", "-",
				"-vf", "scale=-2:min(" + ClipConfig.height + "\\,ih),format=yuv420p",
				"-fps_mode", "cfr", "-r", String.valueOf(ClipConfig.fps),
				"-c:v", "libx264", "-preset", "ultrafast", "-crf", "27",
				"-force_key_frames", "expr:gte(t,n_forced*5)",
				"-f", "segment", "-segment_time", "5", "-segment_wrap", "14",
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
		if (!active) { msg("Aha Clips: Aufnahme ist aus (J)"); return; }
		msg("Aha Clips: speichere Clip ...");
		int need = (int) Math.ceil(ClipConfig.seconds / 5.0) + 1;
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
					Path dst = tmp.resolve(String.format("p%02d.ts", i++));
					Files.copy(f.toPath(), dst, StandardCopyOption.REPLACE_EXISTING);
					names.add(dst.getFileName().toString());
				}
				Files.createDirectories(clipDir());
				Path out = clipDir().resolve("clip-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".mp4");
				// Segmente als rohe Bytes zusammenhaengen und neu kodieren: robust gegen kaputte Zeitstempel/Keyframes
				Process p = new ProcessBuilder(ClipConfig.ffmpeg, "-y", "-loglevel", "error", "-fflags", "+genpts+discardcorrupt",
					"-i", "concat:" + String.join("|", names), "-c:v", "libx264", "-preset", "veryfast", "-crf", "23",
					"-pix_fmt", "yuv420p", "-movflags", "+faststart", out.toString())
					.directory(tmp.toFile()).redirectErrorStream(true).redirectOutput(tmp.resolve("concat.log").toFile()).start();
				int code = p.waitFor();
				msg(code == 0 ? "Aha Clips: gespeichert -> " + out : "Aha Clips: Speichern fehlgeschlagen");
				try (var s = Files.walk(tmp)) { s.sorted(Comparator.reverseOrder()).forEach(x -> x.toFile().delete()); }
			} catch (Throwable e) {
				System.err.println("[Aha Clips] Speichern: " + e);
				msg("Aha Clips: Speichern fehlgeschlagen");
			}
		}, "aha-clips-save");
		t.setDaemon(true);
		t.start();
	}
}
