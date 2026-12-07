package de.hugosmp.hugodrop;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Kleines rotes Schloss oben rechts in Slots mit geschuetztem Item. */
public final class LockOverlay {
	private LockOverlay() {}

	public static void draw(GuiGraphicsExtractor g, int x, int y) {
		g.fill(x - 1, y - 1, x + 6, y + 8, 0xCC000000);      // dunkler Hintergrund
		g.fill(x + 1, y, x + 4, y + 1, 0xFFB01818);           // Buegel oben
		g.fill(x, y + 1, x + 1, y + 3, 0xFFB01818);           // Buegel links
		g.fill(x + 4, y + 1, x + 5, y + 3, 0xFFB01818);       // Buegel rechts
		g.fill(x, y + 3, x + 5, y + 7, 0xFFFF3030);           // Koerper
		g.fill(x + 2, y + 4, x + 3, y + 6, 0xFF500000);       // Schluesselloch
	}
}
