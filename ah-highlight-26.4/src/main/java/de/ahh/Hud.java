package de.ahh;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Kompakte Anzeige oben rechts: Auto-Status, Statusmeldung und die letzten Kaeufe. */
public final class Hud {
	private static final int WIDTH = 190;
	private static String status = "";
	private static long statusUntil;

	private Hud() {}

	public static String money(double v) {
		return String.format(Locale.GERMANY, "%,.0f", v);
	}

	/** Diagnose: Meldung zusaetzlich im Chat, falls die Anzeige oben rechts nicht gezeichnet wird. */
	public static void chat(String m) {
		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
		if (mc.player != null && m != null && !m.isEmpty()) mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("[Aha] " + m));
	}

	public static void setStatus(String s) {
		status = s == null ? "" : s;
		chat(status);
		statusUntil = System.currentTimeMillis() + 6000;
	}

	/** Kurzform fuer die Anzeige: 11M, 850k, 1,5B. */
	public static String shortMoney(double v) {
		if (v >= 1e9) return trim(v / 1e9) + "B";
		if (v >= 1e6) return trim(v / 1e6) + "M";
		if (v >= 1e3) return trim(v / 1e3) + "k";
		return String.format(Locale.GERMANY, "%.0f", v);
	}

	private static String trim(double d) {
		String s = String.format(Locale.GERMANY, "%.2f", d);
		return s.replaceAll("0+$", "").replaceAll(",$", "");
	}

	public static void record(ItemStack stack, double total) {
		if (stack.isEmpty()) return;
		PurchaseRecord r = new PurchaseRecord(stack.getHoverName().getString(), stack.getCount(), Math.max(0, total),
				System.currentTimeMillis()).withSeller(Prices.seller(stack));
		List<PurchaseRecord> list = new ArrayList<>(Config.recentPurchases);
		list.add(r);
		while (list.size() > 20) list.remove(0);
		Config.recentPurchases = list;
		Config.savePurchases();
	}

	private static final float S = 0.75f;

	public static void render(GuiGraphicsExtractor g, int screenWidth, boolean inScreen) {
		long now = System.currentTimeMillis();
		boolean showStatus = !status.isEmpty() && now < statusUntil;
		boolean auto = Buyer.autoActive();
		List<PurchaseRecord> rows = new ArrayList<>();
		for (int i = Config.recentPurchases.size() - 1; i >= 0 && rows.size() < (inScreen ? 5 : 3); i--) {
			PurchaseRecord r = Config.recentPurchases.get(i);
			if (inScreen || now - r.timestamp < 30_000) rows.add(r);
		}
		if (rows.isEmpty() && !showStatus && !auto) return;

		Font font = Minecraft.getInstance().font;
		int lines = rows.size() + (showStatus ? 1 : 0) + (auto ? 1 : 0);
		int h = 7 + lines * 11;
		float px = screenWidth - WIDTH * S - 5;

		g.pose().pushMatrix();
		g.pose().translate(px, 5f);
		g.pose().scale(S, S);

		g.fill(2, 2, WIDTH + 2, h + 2, 0x44000000);                                  // Schatten
		g.fillGradient(0, 0, WIDTH, h, 0xEE2E3850, 0xEE232B3C);                       // Flaeche
		Ui.border(g, 0, 0, WIDTH, h, Ui.BORDER);
		g.fill(0, 0, WIDTH, 1, auto ? 0xFFFFB454 : Ui.ACCENT);                        // Akzentlinie oben

		int cy = 5;
		if (auto) {
			int color = (now / 500) % 2 == 0 ? 0xFFFFB454 : 0xFFFFD99A;
			g.text(font, "AUTO " + Buyer.autoBought() + "/" + Config.autoMax + " · P = Stop", 6, cy, color);
			cy += 11;
		}
		if (showStatus) {
			g.text(font, font.plainSubstrByWidth(status, WIDTH - 12), 6, cy, 0xFFFFE08A);
			cy += 11;
		}
		for (PurchaseRecord r : rows) {
			String price = "$" + shortMoney(r.displayedTotal());
			int priceW = font.width(price);
			String name = (r.count > 1 ? r.count + "x " : "") + r.name;
			int avail = WIDTH - 18 - priceW;
			String shownName = font.plainSubstrByWidth(name, avail);
			g.text(font, shownName, 6, cy, Ui.TEXT);
			if (r.seller != null && !r.seller.isEmpty()) {
				int used = font.width(shownName) + 5;
				if (used + 12 < avail) {
					g.text(font, font.plainSubstrByWidth(r.seller, avail - used), 6 + used, cy, Ui.MUTED);
				}
			}
			g.text(font, price, WIDTH - 6 - priceW, cy, 0xFF86EFAC);
			cy += 11;
		}
		g.pose().popMatrix();
	}
}
