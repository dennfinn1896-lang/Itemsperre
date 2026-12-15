package de.ahh;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Sammelt die Aha-Markierungen waehrend der Aufnahme. Sie werden erst gezeichnet, NACHDEM das Bild
 * fuer den Clip aufgenommen wurde. So sieht man sie im Spiel, aber nicht im Clip.
 */
public final class Overlay {
	private record Op(GuiGraphicsExtractor g, Consumer<GuiGraphicsExtractor> f) {}

	private static final List<Op> OPS = new ArrayList<>();

	private Overlay() {}

	/** Gilt nur, solange aufgenommen wird; sonst wird wie gewohnt direkt gezeichnet. */
	public static boolean deferred() {
		return Recorder.recording();
	}

	public static void add(GuiGraphicsExtractor g, Consumer<GuiGraphicsExtractor> f) {
		if (OPS.size() < 4000) OPS.add(new Op(g, f));
	}

	public static boolean pending() {
		return !OPS.isEmpty();
	}

	public static void flush() {
		for (Op op : new ArrayList<>(OPS)) {
			try {
				op.f().accept(op.g());
			} catch (Throwable t) {
				System.err.println("[Aha Highlights] Overlay: " + t);
			}
		}
	}

	public static void clear() {
		OPS.clear();
	}
}
