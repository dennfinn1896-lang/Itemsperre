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
	private static final int WIDTH = 200;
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
		int h = 16 + (showStatus ? 13 : 0) + rows.size() * 22 + 3;
		int x = screenWidth - WIDTH - 6;
		int y = 6;
		g.fill(x, y, x + WIDTH, y + h, 0xD0101010);
		g.fill(x, y, x + WIDTH, y + 1, 0xFF22AA33);
		g.text(font, "Letzte Käufe", x + 6, y + 5, 0xFFFFFFFF);
		int cy = y + 16;
		if (showStatus) {
			g.text(font, font.plainSubstrByWidth(status, WIDTH - 12), x + 6, cy, 0xFFFFDD55);
			cy += 13;
		}
		for (PurchaseRecord r : rows) {
			String name = (r.count > 1 ? r.count + "x " : "") + r.name;
			g.text(font, font.plainSubstrByWidth(name, WIDTH - 12), x + 6, cy, 0xFFFFFFFF);
			g.text(font, "bezahlt $" + money(r.displayedTotal()), x + 6, cy + 10, 0xFF80FF80);
			cy += 22;
		}
	}
}
