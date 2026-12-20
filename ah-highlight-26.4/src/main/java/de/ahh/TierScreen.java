package de.ahh;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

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
		super(Component.literal("Preisstufen"));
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

	private void addRenderableOnly(net.minecraft.client.gui.components.Renderable r) {
		addRenderableWidget(Ui.layer(r));
	}

	@Override
	protected void init() {
		addRenderableOnly(g -> {
			int mx = g.mouseX(), my = g.mouseY();
			Ui.panel(g, this.width / 2 - 180, 6, 360, this.height - 12);
			Ui.header(g, this.width / 2 - 180, 6, 360, 22);
			g.text(this.font, "Preisstufen", this.width / 2 - 172, 13, Ui.ACCENT);
		});
		addRenderableWidget(Button.builder(Component.literal("+ Neue Stufe"),
				b -> Minecraft.getInstance().setScreenAndShow(new TierEditScreen(this, item, key, new Tier(), true)))
				.bounds(this.width / 2 - 124, this.height - 28, 120, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Zurück"), b -> onClose())
				.bounds(this.width / 2 + 4, this.height - 28, 120, 20).build());
			addRenderableOnly(Ui.skinner(this));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mx = g.mouseX(), my = g.mouseY();
		float delta = 0f;
		super.extractRenderState(g);
		g.centeredText(this.font, new ItemStack(item).getHoverName(), this.width / 2, 34, 0xFFFFFFFF);
		g.centeredText(this.font, "Trifft mehrere Stufen zu, gilt der höchste Preis. Klick = ändern, X = löschen", this.width / 2, 46, Ui.MUTED);
		List<Tier> tiers = tiers();
		if (tiers.isEmpty()) {
			g.centeredText(this.font, "Noch keine Stufen. Der Grundpreis gilt für alle Exemplare.", this.width / 2, TOP + 12, 0xFFCCCCCC);
			return;
		}
		for (int r = 0; r < rows() && r < tiers.size(); r++) {
			Tier t = tiers.get(r);
			int y = TOP + r * ROW;
			boolean hov = mx >= left() && mx < right() && my >= y && my < y + ROW - 2;
			g.fill(left(), y, right(), y + ROW - 2, hov ? Ui.ROW_HOVER : Ui.ROW);
			g.fill(left(), y, left() + 2, y + ROW - 2, Ui.ACCENT);
			g.text(this.font, this.font.plainSubstrByWidth(t.label(), 200), left() + 8, y + 8, 0xFFFFFFFF);
			String p = "bis " + Hud.money(t.limit);
			g.text(this.font, p, right() - 30 - this.font.width(p), y + 8, 0xFF9BEF7A);
			g.text(this.font, "X", right() - 14, y + 8, 0xFFFF6666);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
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
			Minecraft.getInstance().setScreenAndShow(new TierEditScreen(this, item, key, t, false));
		}
		return true;
	}

	@Override
	public void onClose() {
		Minecraft.getInstance().setScreenAndShow(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
