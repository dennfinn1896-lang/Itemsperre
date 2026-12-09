package de.ahh;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Kompakte Anzeige oben rechts: Auto-Status, Statusmeldung und die letzten Kaeufe. */
public final class Hud {
	private static final int WIDTH = 140;
	private static String status = "";
	private static long statusUntil;

	private Hud() {}

	public static String money(double v) {
		return String.format(Locale.GERMANY, "%,.0f", v);
	}

	public static void setStatus(String s) {
		status = s == null ? "" : s;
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
		PurchaseRecord r = new PurchaseRecord(stack.getName().getString(), stack.getCount(), Math.max(0, total),
				System.currentTimeMillis()).withSeller(Prices.seller(stack));
		List<PurchaseRecord> list = new ArrayList<>(Config.recentPurchases);
		list.add(r);
		while (list.size() > 20) list.remove(0);
		Config.recentPurchases = list;
		Config.savePurchases();
	}

	public static void render(DrawContext g, int screenWidth, boolean inScreen) {
		long now = System.currentTimeMillis();
		boolean showStatus = !status.isEmpty() && now < statusUntil;
		boolean auto = Buyer.autoActive();
		List<PurchaseRecord> rows = new ArrayList<>();
		for (int i = Config.recentPurchases.size() - 1; i >= 0 && rows.size() < (inScreen ? 5 : 3); i--) {
			PurchaseRecord r = Config.recentPurchases.get(i);
			if (inScreen || now - r.timestamp < 30_000) rows.add(r);
		}
		if (rows.isEmpty() && !showStatus && !auto) return;

		TextRenderer font = MinecraftClient.getInstance().textRenderer;
		int lines = rows.size() + (showStatus ? 1 : 0) + (auto ? 1 : 0);
		int h = 5 + lines * 10;
		int x = screenWidth - WIDTH - 4;
		int y = 4;

		g.fill(x + 2, y + 2, x + WIDTH + 2, y + h + 2, 0x55000000);                 // Schatten
		g.fillGradient(x, y, x + WIDTH, y + h, 0xE61A2133, 0xE60D1018);              // Flaeche
		Ui.border(g, x, y, WIDTH, h, Ui.BORDER);
		if (auto) g.fillGradient(x, y, x + 2, y + h, 0xFFFFC060, 0xFFFF7A30);         // Akzentbalken links
		else g.fillGradient(x, y, x + 2, y + h, 0xFF3BF58A, 0xFF1FB4E6);

		int cy = y + 4;
		if (auto) {
			int color = (now / 500) % 2 == 0 ? 0xFFFFA040 : 0xFFFFD080;
			g.drawTextWithShadow(font, "AUTO " + Buyer.autoBought() + "/" + Config.autoMax + " · P = Stop", x + 6, cy, color);
			cy += 10;
		}
		if (showStatus) {
			g.drawTextWithShadow(font, font.trimToWidth(status, WIDTH - 10), x + 6, cy, 0xFFFFDD55);
			cy += 10;
		}
		for (PurchaseRecord r : rows) {
			String price = "$" + shortMoney(r.displayedTotal());
			int priceW = font.getWidth(price);
			String name = (r.count > 1 ? r.count + "x " : "") + r.name;
			int avail = WIDTH - 16 - priceW;
			String shownName = font.trimToWidth(name, avail);
			g.drawTextWithShadow(font, shownName, x + 6, cy, Ui.TEXT);
			if (r.seller != null && !r.seller.isEmpty()) {
				int used = font.getWidth(shownName) + 5;
				if (used + 12 < avail) {
					g.drawTextWithShadow(font, font.trimToWidth(r.seller, avail - used), x + 6 + used, cy, Ui.MUTED);
				}
			}
			g.drawTextWithShadow(font, price, x + WIDTH - 4 - priceW, cy, 0xFF7CF2A6);
			cy += 10;
		}
	}
}
