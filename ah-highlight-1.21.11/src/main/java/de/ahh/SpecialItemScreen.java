package de.ahh;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.Click;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Liste deiner Spezialitems: Klick = Preis aendern, X = loeschen. */
public class SpecialItemScreen extends Screen {
	private static final int TOP = 62;
	private static final int ROW = 24;

	private final Screen parent;
	private int scroll;

	public SpecialItemScreen(Screen parent) {
		super(Text.literal("Spezialitems"));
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

	@Override
	protected void init() {
		addDrawable((g, mx, my, d) -> {
			Ui.panel(g, this.width / 2 - 180, 6, 360, this.height - 12);
			Ui.header(g, this.width / 2 - 180, 6, 360, 22);
			g.drawTextWithShadow(this.textRenderer, "Spezialitems", this.width / 2 - 172, 13, Ui.ACCENT);
		});
		addDrawableChild(ButtonWidget.builder(Text.literal("Zurück"), b -> close())
				.dimensions(this.width / 2 - 60, this.height - 28, 120, 20).build());
	}

	@Override
	public void render(DrawContext g, int mx, int my, float delta) {
		super.render(g, mx, my, delta);
		g.drawCenteredTextWithShadow(this.textRenderer, "Spezialitems: „Aus Hand hinzufügen“ mit Item in der Haupthand", this.width / 2, 34, 0xFF8E97AB);
		g.drawCenteredTextWithShadow(this.textRenderer, "Klick = Preis ändern, X = löschen", this.width / 2, 46, 0xFF8E97AB);

		List<SpecialItemRule> rules = rules();
		if (rules.isEmpty()) {
			g.drawCenteredTextWithShadow(this.textRenderer, "Noch keine Spezialitems gespeichert", this.width / 2, TOP + 12, 0xFFCCCCCC);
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
			g.drawItem(new ItemStack(Registries.ITEM.get(Identifier.of(rule.itemId))), left() + 4, y + 3);
			g.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(rule.label(), 190), left() + 28, y + 8, 0xFFFFFFFF);
			String t = rule.limit > 0 ? "bis " + Hud.money(rule.limit) : "kein Preis";
			g.drawTextWithShadow(this.textRenderer, t, right() - 30 - this.textRenderer.getWidth(t), y + 8, 0xFF80FF80);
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
			MinecraftClient.getInstance().setScreen(new PriceScreen(this, rule));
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
	public void close() {
		MinecraftClient.getInstance().setScreen(parent);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
