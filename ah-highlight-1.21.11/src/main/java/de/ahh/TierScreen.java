package de.ahh;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.Click;
import net.minecraft.text.Text;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Weitere Preisstufen eines Items, z. B. Windburst 1 = 8M, Windburst 2 = 11M. */
public class TierScreen extends Screen {
	private static final int TOP = 62;
	private static final int ROW = 24;

	private final Screen parent;
	private final Item item;
	private final String key;

	public TierScreen(Screen parent, Item item, String key) {
		super(Text.literal("Preisstufen"));
		this.parent = parent;
		this.item = item;
		this.key = key;
	}

	private List<Tier> tiers() {
		return Config.tiers.getOrDefault(key, new ArrayList<>());
	}

	private int rows() {
		return Math.max(1, (this.height - TOP - 36) / ROW);
	}

	private int left() {
		return this.width / 2 - 170;
	}

	private int right() {
		return this.width / 2 + 170;
	}

	@Override
	protected void init() {
		addDrawable((g, mx, my, d) -> {
			Ui.panel(g, this.width / 2 - 180, 6, 360, this.height - 12);
			Ui.header(g, this.width / 2 - 180, 6, 360, 22);
			g.drawTextWithShadow(this.textRenderer, "Preisstufen", this.width / 2 - 172, 13, Ui.ACCENT);
		});
		addDrawableChild(ButtonWidget.builder(Text.literal("+ Neue Stufe"),
				b -> MinecraftClient.getInstance().setScreen(new TierEditScreen(this, item, key, new Tier(), true)))
				.dimensions(this.width / 2 - 124, this.height - 28, 120, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Zurück"), b -> close())
				.dimensions(this.width / 2 + 4, this.height - 28, 120, 20).build());
	}

	@Override
	public void render(DrawContext g, int mx, int my, float delta) {
		super.render(g, mx, my, delta);
		g.drawCenteredTextWithShadow(this.textRenderer, new ItemStack(item).getName(), this.width / 2, 34, 0xFFFFFFFF);
		g.drawCenteredTextWithShadow(this.textRenderer, "Trifft mehrere Stufen zu, gilt der höchste Preis. Klick = ändern, X = löschen", this.width / 2, 46, 0xFF8E97AB);
		List<Tier> tiers = tiers();
		if (tiers.isEmpty()) {
			g.drawCenteredTextWithShadow(this.textRenderer, "Noch keine Stufen. Der Grundpreis gilt für alle Exemplare.", this.width / 2, TOP + 12, 0xFFCCCCCC);
			return;
		}
		for (int r = 0; r < rows() && r < tiers.size(); r++) {
			Tier t = tiers.get(r);
			int y = TOP + r * ROW;
			boolean hov = mx >= left() && mx < right() && my >= y && my < y + ROW - 2;
			g.fill(left(), y, right(), y + ROW - 2, hov ? Ui.ROW_HOVER : Ui.ROW);
			g.fill(left(), y, left() + 2, y + ROW - 2, Ui.ACCENT);
			g.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(t.label(), 200), left() + 8, y + 8, 0xFFFFFFFF);
			String p = "bis " + Hud.money(t.limit);
			g.drawTextWithShadow(this.textRenderer, p, right() - 30 - this.textRenderer.getWidth(p), y + 8, 0xFF80FF80);
			g.drawTextWithShadow(this.textRenderer, "X", right() - 14, y + 8, 0xFFFF6666);
		}
	}

	@Override
	public boolean mouseClicked(Click event, boolean doubled) {
		if (super.mouseClicked(event, doubled)) return true;
		double mx = event.x();
		double my = event.y();
		if (mx < left() || mx >= right() || my < TOP) return false;
		int r = (int) ((my - TOP) / ROW);
		List<Tier> tiers = tiers();
		if (r >= rows() || r >= tiers.size()) return false;
		Tier t = tiers.get(r);
		if (mx >= right() - 22) {
			tiers.remove(t);
			if (tiers.isEmpty()) Config.tiers.remove(key);
			Config.saveTiers();
		} else {
			MinecraftClient.getInstance().setScreen(new TierEditScreen(this, item, key, t, false));
		}
		return true;
	}

	@Override
	public void close() {
		MinecraftClient.getInstance().setScreen(parent);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
