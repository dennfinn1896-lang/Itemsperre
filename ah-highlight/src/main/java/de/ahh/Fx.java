package de.ahh;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.Slot;

/**
 * Optik: Ein orangefarbener Cursor gleitet in gerader Linie zum Slot, der gerade geklickt wird,
 * mit kurzer Welle beim Klick. Rein visuell, deine echte Maus wird nicht bewegt.
 * Absichtlich orange und gleichfoermig, damit man ihn als Mod-Anzeige erkennt.
 */
public final class Fx {
	private static final long DURATION = 220;
	private static final long RIPPLE = 260;
	private static final long VISIBLE = 1000;

	private static Slot slot;
	private static int menuId = -1;
	private static long start;
	private static long lastClick;
	private static float fromX, fromY, drawX, drawY;
	private static boolean haveDraw;
	private static boolean needFromMouse;

	private Fx() {}

	public static void clicked(Slot s, int id) {
		slot = s;
		menuId = id;
		long prev = lastClick;
		start = System.currentTimeMillis();
		lastClick = start;
		if (haveDraw && start - prev < VISIBLE) {
			fromX = drawX;
			fromY = drawY;
		} else {
			needFromMouse = true;
		}
	}

	public static void render(GuiGraphicsExtractor g, int left, int top, int mouseX, int mouseY, int currentMenuId) {
		if (Config.clipMode || slot == null || currentMenuId != menuId) return;
		long now = System.currentTimeMillis();
		if (now - lastClick > VISIBLE) {
			haveDraw = false;
			return;
		}
		if (needFromMouse) {
			fromX = mouseX;
			fromY = mouseY;
			needFromMouse = false;
		}
		float tx = left + slot.x + 8;
		float ty = top + slot.y + 8;
		float t = Math.min(1f, (now - start) / (float) DURATION);
		drawX = fromX + (tx - fromX) * t;
		drawY = fromY + (ty - fromY) * t;
		haveDraw = true;

		long since = now - start - DURATION;
		if (since >= 0 && since < RIPPLE) {
			float p = since / (float) RIPPLE;
			int r = 4 + (int) (10 * p);
			int a = (int) (200 * (1f - p));
			int c = (a << 24) | 0xFFB454;
			int x = (int) tx, y = (int) ty;
			g.fill(x - r, y - r, x + r + 1, y - r + 1, c);
			g.fill(x - r, y + r, x + r + 1, y + r + 1, c);
			g.fill(x - r, y - r, x - r + 1, y + r + 1, c);
			g.fill(x + r, y - r, x + r + 1, y + r + 1, c);
		}
		arrow(g, (int) drawX, (int) drawY);
	}

	private static final int[] WIDTHS = {1, 2, 3, 4, 5, 6, 4, 3, 3};

	private static void arrow(GuiGraphicsExtractor g, int x, int y) {
		for (int i = 0; i < WIDTHS.length; i++) g.fill(x + 1, y + i + 1, x + 1 + WIDTHS[i], y + i + 2, 0xAA000000);
		for (int i = 0; i < WIDTHS.length; i++) g.fill(x, y + i, x + WIDTHS[i], y + i + 1, 0xFFFFB454);
	}
}
