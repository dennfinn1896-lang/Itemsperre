package de.ahh;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;

/** Gemeinsamer Look "Lush Cave": dunkle Hoehle, Moos, leuchtende Glow-Berries, Azaleen-Rosa, treibende Sporen. */
public final class Ui {
	public static final int BG = 0xF2091510;
	public static final int HEADER = 0xFF16301F;
	public static final int BORDER = 0xFF2F6B45;
	public static final int ACCENT = 0xFF8CE06B;
	public static final int BERRY = 0xFFFFC857;
	public static final int AZALEA = 0xFFFF9EC8;
	public static final int TEXT = 0xFFEAF5E4;
	public static final int MUTED = 0xFF9DB8A0;
	public static final int ROW = 0x90142A1E;
	public static final int ROW_HOVER = 0xB02A4A32;

	private Ui() {}

	private static int hash(int i) {
		i *= 0x9E3779B1;
		i ^= i >>> 15;
		i *= 0x85EBCA6B;
		i ^= i >>> 13;
		return i & 0x7FFFFFFF;
	}

	private static int argb(double alpha, int rgb) {
		int a = (int) Math.max(0, Math.min(255, alpha * 255));
		return (a << 24) | (rgb & 0xFFFFFF);
	}

	private static double pulse(long t, double speed, double phase) {
		return 0.5 + 0.5 * Math.sin(t * speed + phase);
	}

	public static void border(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
		g.fill(x, y, x + w, y + 1, c);
		g.fill(x, y + h - 1, x + w, y + h, c);
		g.fill(x, y, x + 1, y + h, c);
		g.fill(x + w - 1, y, x + w, y + h, c);
	}

	/** Dunkle Hoehle ueber dem ganzen Bildschirm: Lichtschaechte, Nebel und aufsteigende Sporen. */
	public static void backdrop(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		int W = mc.getWindow().getGuiScaledWidth(), H = mc.getWindow().getGuiScaledHeight();
		long t = System.currentTimeMillis();
		g.fillGradient(0, 0, W, H, 0xE6020805, 0xF00B2A1A);
		// Lichtschaechte von der Hoehlendecke
		for (int i = 0; i < 4; i++) {
			int cx = (int) (W * (0.12 + 0.26 * i + 0.03 * Math.sin(t * 0.0003 + i)));
			int w = 16 + hash(i + 7) % 26;
			double a = 0.05 + 0.04 * pulse(t, 0.0011, i * 2.1);
			g.fillGradient(cx - w, 0, cx + w, (int) (H * 0.75), argb(a, 0xBFFF9A), 0x00000000);
			g.fillGradient(cx - w / 3, 0, cx + w / 3, (int) (H * 0.6), argb(a * 0.8, 0xFFF1B0), 0x00000000);
		}
		// Azaleen-Schimmer am Boden
		g.fillGradient(0, (int) (H * 0.62), W, H, 0x00000000, argb(0.16, 0xFF9EC8));
		// Stalaktiten an der Decke, Stalagmiten am Boden, Wassertropfen
		for (int i = 0; i * 13 < W + 13; i++) {
			int sx = i * 13 + hash(i + 3) % 6;
			int len = 5 + hash(i * 3 + 11) % 26;
			for (int k = 0; k < len; k += 2) {
				int hw = Math.max(1, (len - k) * 5 / len);
				g.fill(sx - hw, k, sx + hw + 1, k + 2, k < len / 3 ? 0xFF0A1C13 : 0xFF061109);
				g.fill(sx - hw, k, sx - hw + 1, k + 2, 0xFF1C4A2E);
			}
			g.fill(sx - 1, 0, sx + 2, 2, 0x60C8FFB0);
			if (i % 4 == 1) {
				double ph = ((t * 0.045 + i * 523) % 1800) / 1800.0;
				int dy = len + (int) (ph * ph * (H * 0.55));
				if (ph > 0.02) g.fill(sx, dy, sx + 1, dy + 3, argb(0.75 * (1 - ph), 0xA8E8FF));
			}
		}
		for (int i = 0; i * 17 < W + 17; i++) {
			int sx = i * 17 + hash(i + 40) % 8;
			int len = 4 + hash(i * 5 + 2) % 18;
			for (int k = 0; k < len; k += 2) {
				int hw = Math.max(1, (len - k) * 4 / len);
				g.fill(sx - hw, H - k - 2, sx + hw + 1, H - k, 0xFF07130D);
			}
			g.fill(sx - 3, H - 3, sx + 4, H, 0xFF2F7A3A);
		}
		// Sporen
		for (int i = 0; i < 44; i++) {
			int a = hash(i), b = hash(i + 101), c = hash(i + 977);
			double speed = 0.010 + (a % 100) / 100.0 * 0.022;
			double y = H + 10 - ((t * speed + b % (H + 20)) % (H + 20));
			int x = (int) ((a >> 8) % Math.max(1, W) + Math.sin(t * 0.0007 + i) * 9);
			int rgb = switch (c % 3) {
				case 0 -> 0xFFC857;
				case 1 -> 0xFF9EC8;
				default -> 0x8CE06B;
			};
			double al = 0.25 + 0.75 * pulse(t, 0.003, i * 1.7);
			int iy = (int) y;
			if (c % 4 == 0) {
				g.fill(x - 1, iy - 1, x + 3, iy + 3, argb(al * 0.22, rgb));
				g.fill(x, iy, x + 2, iy + 2, argb(al, rgb));
			} else {
				g.fill(x, iy, x + 1, iy + 1, argb(al, rgb));
			}
		}
	}

	/** Hoehlen-Panel mit Schatten, Moosrand und Glow-Schimmer (zeichnet auch den Hintergrund). */
	public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		backdrop(g);
		long t = System.currentTimeMillis();
		g.fill(x + 4, y + 4, x + w + 4, y + h + 4, 0x66000000);
		// aeusserer Glow
		double glow = 0.10 + 0.07 * pulse(t, 0.0016, 0);
		g.fill(x - 2, y + 1, x + w + 2, y + h - 1, argb(glow, 0x8CE06B));
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, argb(glow * 1.6, 0x8CE06B));
		g.fill(x + 1, y, x + w - 1, y + h, BORDER);
		g.fill(x, y + 1, x + w, y + h - 1, BORDER);
		g.fill(x + 2, y + 1, x + w - 2, y + h - 1, BG);
		g.fill(x + 1, y + 2, x + w - 1, y + h - 2, BG);
		g.fillGradient(x + 2, y + 2, x + w - 2, y + h / 2, 0x228CE06B, 0x00000000);
		g.fillGradient(x + 2, y + h / 2, x + w - 2, y + h - 2, 0x00000000, 0x1CFF9EC8);
		// Moos am unteren Rand
		for (int i = x + 3; i < x + w - 3; i++) {
			int hh = 1 + hash(i * 31 + 5) % 3;
			if (hash(i * 7 + 1) % 3 != 0) g.fill(i, y + h - 1 - hh, i + 1, y + h - 1, (hash(i) % 2 == 0) ? 0xFF3F8A3F : 0xFF2C6B34);
		}
	}

	/** Kopfzeile mit leuchtender Linie und haengenden Ranken mit Glow-Berries. */
	public static void header(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		long t = System.currentTimeMillis();
		g.fillGradient(x + 2, y + 1, x + w - 2, y + h, 0xFF1D4430, 0xFF102619);
		g.fillGradient(x + 1, y + 2, x + w - 1, y + h, 0xFF1D4430, 0xFF102619);
		// leuchtende Akzentlinie: Moos -> Berry -> Azalee
		for (int i = x + 2; i < x + w - 2; i += 2) {
			float k = (i - x) / (float) w;
			int rgb = k < 0.5f ? lerp(0x8CE06B, 0xFFC857, k * 2) : lerp(0xFFC857, 0xFF9EC8, (k - 0.5f) * 2);
			double a = 0.75 + 0.25 * Math.sin(t * 0.002 + k * 6);
			g.fill(i, y + h, Math.min(i + 2, x + w - 2), y + h + 1, argb(a, rgb));
			g.fill(i, y + h + 1, Math.min(i + 2, x + w - 2), y + h + 3, argb(0.10 * a, rgb));
		}
		// Ranken
		for (int vx = x + 5; vx < x + w - 5; vx += 7) {
			int hs = hash(vx * 13 + 3);
			boolean corner = vx < x + 12 || vx > x + w - 14;
			if (!corner && hs % 5 != 0) continue;
			int len = corner ? h + 6 + hs % 12 : 4 + hs % Math.max(1, h - 8);
			int sway = (int) Math.round(Math.sin(t * 0.0012 + vx) * 1.2);
			for (int dy = 0; dy < len; dy++) {
				int px = vx + (dy > len / 2 ? sway : 0);
				g.fill(px, y + 1 + dy, px + 1, y + 2 + dy, 0xFF2F7A3A);
				if (dy % 4 == 2) g.fill(px + ((dy / 4) % 2 == 0 ? 1 : -1), y + 1 + dy, px + ((dy / 4) % 2 == 0 ? 2 : 0), y + 2 + dy, 0xFF4FA84A);
			}
			int bx = vx + sway, by = y + 1 + len;
			double bp = 0.5 + 0.5 * pulse(t, 0.0035, hs % 10);
			g.fill(bx - 2, by - 1, bx + 3, by + 4, argb(0.12 + 0.18 * bp, 0xFFC857));
			g.fill(bx - 1, by, bx + 2, by + 3, 0xFFFFA83A);
			g.fill(bx, by, bx + 1, by + 1, 0xFFFFF0B0);
		}
	}

	private static int lerp(int a, int b, float k) {
		int r = (int) (((a >> 16) & 255) + ((((b >> 16) & 255) - ((a >> 16) & 255)) * k));
		int gr = (int) (((a >> 8) & 255) + ((((b >> 8) & 255) - ((a >> 8) & 255)) * k));
		int bl = (int) ((a & 255) + (((b & 255) - (a & 255)) * k));
		return (r << 16) | (gr << 8) | bl;
	}

	/** Zeichnet alle Buttons des Bildschirms im Hoehlen-Look neu (am Ende von init() hinzufuegen). */
	public static Renderable skinner(Screen s) {
		return g -> {
			int mx = g.mouseX(), my = g.mouseY();
			long t = System.currentTimeMillis();
			for (var child : s.children()) {
				if (!(child instanceof Button b)) continue;
				int x = b.getX(), y = b.getY(), w = b.getWidth(), h = b.getHeight();
				boolean hover = b.active && mx >= x && mx < x + w && my >= y && my < y + h;
				int top, bot, edge;
				if (!b.active) {
					top = 0xFF0F1A14; bot = 0xFF0B130F; edge = 0xFF22382A;
				} else if (hover) {
					top = 0xFF3B7A4C; bot = 0xFF235236; edge = BERRY;
					double gl = 0.18 + 0.14 * pulse(t, 0.006, 0);
					g.fill(x - 2, y - 1, x + w + 2, y + h + 1, argb(gl, 0xFFC857));
				} else {
					top = 0xFF214632; bot = 0xFF132A1E; edge = 0xFF3F8A55;
				}
				g.fillGradient(x, y, x + w, y + h, top, bot);
				border(g, x, y, w, h, edge);
				if (b.active) g.fill(x + 1, y + 1, x + w - 1, y + 2, hover ? 0x40FFFFFF : 0x22FFFFFF);
				int col = !b.active ? 0xFF6F8575 : hover ? 0xFFFFF3C4 : TEXT;
				g.centeredText(Minecraft.getInstance().font, b.getMessage(), x + w / 2, y + (h - 8) / 2, col);
			}
		};
	}

	/** Unsichtbares Widget, das nur zeichnet (Ersatz fuer addRenderableOnly ab 26.4). */
	public static AbstractWidget layer(Renderable r) {
		return new Layer(r);
	}

	private static final class Layer extends AbstractWidget {
		private final Renderable r;

		Layer(Renderable r) {
			super(0, 0, 0, 0, net.minecraft.network.chat.Component.empty());
			this.r = r;
			this.active = false;
		}

		@Override
		protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
			r.extractRenderState(g);
		}

		@Override
		protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput out) {}

		@Override
		public boolean isMouseOver(double x, double y) {
			return false;
		}

		@Override
		public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean b) {
			return false;
		}
	}
}
