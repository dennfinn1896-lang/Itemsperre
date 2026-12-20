package de.ahh;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Liste deiner Spezialitems: Klick = Preis aendern, X = loeschen. */
public class SpecialItemScreen extends Screen {
	private static final int TOP = 62;
	private static final int ROW = 24;

	private final Screen parent;
	private int scroll;

	public SpecialItemScreen(Screen parent) {
		super(Component.literal("Spezialitems"));
		this.parent = parent;
	}

	private List<SpecialItemRule> rules() {
		return new ArrayList<>(Config.specialItems.values());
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
			g.text(this.font, "Spezialitems", this.width / 2 - 172, 13, Ui.ACCENT);
		});
		addRenderableWidget(Button.builder(Component.literal("Zurück"), b -> onClose())
				.bounds(this.width / 2 - 60, this.height - 28, 120, 20).build());
			addRenderableOnly(Ui.skinner(this));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mx = g.mouseX(), my = g.mouseY();
		float delta = 0f;
		super.extractRenderState(g);
		g.centeredText(this.font, "Spezialitems: „Aus Hand hinzufügen“ mit Item in der Haupthand", this.width / 2, 34, Ui.MUTED);
		g.centeredText(this.font, "Klick = Preis ändern, X = löschen", this.width / 2, 46, Ui.MUTED);

		List<SpecialItemRule> rules = rules();
		if (rules.isEmpty()) {
			g.centeredText(this.font, "Noch keine Spezialitems gespeichert", this.width / 2, TOP + 12, 0xFFCCCCCC);
			return;
		}
		for (int r = 0; r < rows(); r++) {
			int i = scroll + r;
			if (i >= rules.size()) break;
			SpecialItemRule rule = rules.get(i);
			int y = TOP + r * ROW;
			boolean hov = mx >= left() && mx < right() && my >= y && my < y + ROW - 2;
			g.fill(left(), y, right(), y + ROW - 2, hov ? Ui.ROW_HOVER : Ui.ROW);
			g.fill(left(), y, left() + 2, y + ROW - 2, rule.limit > 0 ? Ui.ACCENT : Ui.MUTED);
			g.item(new ItemStack(SpecialItems.itemOf(rule.itemId)), left() + 4, y + 3);
			g.text(this.font, this.font.plainSubstrByWidth(rule.label(), 190), left() + 28, y + 8, 0xFFFFFFFF);
			String t = rule.limit > 0 ? "bis " + Hud.money(rule.limit) : "kein Preis";
			g.text(this.font, t, right() - 30 - this.font.width(t), y + 8, 0xFF9BEF7A);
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
		List<SpecialItemRule> rules = rules();
		int i = scroll + r;
		if (r >= rows() || i >= rules.size()) return false;
		SpecialItemRule rule = rules.get(i);
		if (mx >= right() - 22) {
			if (rule.builtin) rule.limit = 0;
			else Config.specialItems.remove(rule.key());
			Config.requiredEnchantments.remove(rule.key());
			Config.saveSpecialItems();
			Config.saveEnchantments();
		} else {
			Minecraft.getInstance().setScreenAndShow(new PriceScreen(this, rule));
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		int max = Math.max(0, Config.specialItems.size() - rows());
		scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(scrollY)));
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
