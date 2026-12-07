package de.ahh;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Anzeige oben rechts: Statusmeldung und die letzten Kaeufe mit bezahltem Preis. */
public final class Hud {
	private static final int WIDTH = 150;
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

	public static void record(ItemStack stack, double total) {
		if (stack.isEmpty()) return;
		PurchaseRecord r = new PurchaseRecord(stack.getHoverName().getString(), stack.getCount(), Math.max(0, total),
				System.currentTimeMillis());
		List<PurchaseRecord> list = new ArrayList<>(Config.recentPurchases);
		list.add(r);
		while (list.size() > 20) list.remove(0);
		Config.recentPurchases = list;
		Config.savePurchases();
	}

	public static void render(GuiGraphicsExtractor g, int screenWidth, boolean inScreen) {
		long now = System.currentTimeMillis();
		boolean showStatus = !status.isEmpty() && now < statusUntil;
		List<PurchaseRecord> rows = new ArrayList<>();
		for (int i = Config.recentPurchases.size() - 1; i >= 0 && rows.size() < (inScreen ? 5 : 3); i--) {
			PurchaseRecord r = Config.recentPurchases.get(i);
			if (inScreen || now - r.timestamp < 20_000) rows.add(r);
		}
		if (rows.isEmpty() && !showStatus) return;

		Font font = Minecraft.getInstance().font;
		int h = 5 + (showStatus ? 11 : 0) + rows.size() * 11 + 1;
		int x = screenWidth - WIDTH - 4;
		int y = 4;
		g.fill(x, y, x + WIDTH, y + h, 0xB0101010);
		g.fill(x, y, x + 1, y + h, 0xFF22AA33);
		int cy = y + 4;
		if (showStatus) {
			g.text(font, font.plainSubstrByWidth(status, WIDTH - 8), x + 4, cy, 0xFFFFDD55);
			cy += 11;
		}
		for (PurchaseRecord r : rows) {
			String price = "$" + money(r.displayedTotal());
			String name = (r.count > 1 ? r.count + "x " : "") + r.name;
			int nameW = WIDTH - 12 - font.width(price);
			g.text(font, font.plainSubstrByWidth(name, nameW), x + 4, cy, 0xFFFFFFFF);
			g.text(font, price, x + WIDTH - 4 - font.width(price), cy, 0xFF80FF80);
			cy += 11;
		}
	}
}
