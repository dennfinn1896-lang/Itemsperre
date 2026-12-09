package de.ahh;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Gemeinsamer Look: dunkle Panels mit Schatten, gruener Akzent. */
public final class Ui {
	public static final int BG = 0xF0121520;
	public static final int HEADER = 0xFF1A2030;
	public static final int BORDER = 0xFF2E3547;
	public static final int ACCENT = 0xFF2BD66B;
	public static final int TEXT = 0xFFE8EBF2;
	public static final int MUTED = 0xFF8E97AB;
	public static final int ROW = 0x90202636;
	public static final int ROW_HOVER = 0xB02B3448;

	private Ui() {}

	public static void border(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
		g.fill(x, y, x + w, y + 1, c);
		g.fill(x, y + h - 1, x + w, y + h, c);
		g.fill(x, y, x + 1, y + h, c);
		g.fill(x + w - 1, y, x + w, y + h, c);
	}

	/** Panel mit Schatten und abgerundeten Ecken. */
	public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		g.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x55000000);
		g.fill(x + 1, y, x + w - 1, y + h, BORDER);
		g.fill(x, y + 1, x + w, y + h - 1, BORDER);
		g.fill(x + 2, y + 1, x + w - 2, y + h - 1, BG);
		g.fill(x + 1, y + 2, x + w - 1, y + h - 2, BG);
		g.fillGradient(x + 2, y + 2, x + w - 2, y + h - 2, 0x1A2BD66B, 0x00000000);
	}

	/** Kopfzeile mit gruener Linie darunter (innerhalb des Panels). */
	public static void header(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		g.fillGradient(x + 2, y + 1, x + w - 2, y + h, 0xFF263049, 0xFF161B29);
		g.fillGradient(x + 1, y + 2, x + w - 1, y + h, 0xFF263049, 0xFF161B29);
		for (int i = x + 2; i < x + w - 2; i += 2) { // Akzentlinie: gruen -> tuerkis
			float t = (i - x) / (float) w;
			int r = (int) (0x2B + (0x1F - 0x2B) * t), gr = (int) (0xD6 + (0xB4 - 0xD6) * t), b = (int) (0x6B + (0xE6 - 0x6B) * t);
			g.fill(i, y + h, Math.min(i + 2, x + w - 2), y + h + 1, 0xFF000000 | (r << 16) | (gr << 8) | b);
		}
	}
}
