package de.ahh;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.item.Item;

import java.util.ArrayList;

/** Eine Preisstufe bearbeiten: Hoechstpreis + Mindest-Verzauberungen. */
public class TierEditScreen extends Screen {
	private final Screen parent;
	private final Item item;
	private final String key;
	private final Tier tier;
	private final boolean isNew;
	private TextFieldWidget price;
	private String error = "";

	public TierEditScreen(Screen parent, Item item, String key, Tier tier, boolean isNew) {
		super(Text.literal("Preisstufe"));
		this.parent = parent;
		this.item = item;
		this.key = key;
		this.tier = tier;
		this.isNew = isNew;
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int y0 = this.height / 2 - 40;
		addDrawable((g, mx, my, d) -> {
			Ui.panel(g, cx - 124, y0 - 34, 248, 160);
			Ui.header(g, cx - 124, y0 - 34, 248, 22);
			g.drawTextWithShadow(this.textRenderer, isNew ? "Neue Preisstufe" : "Preisstufe bearbeiten", cx - 116, y0 - 27, Ui.ACCENT);
		});

		price = new TextFieldWidget(this.textRenderer, cx - 100, y0 + 10, 200, 20, Text.literal("Preis"));
		price.setPlaceholder(Text.literal("Preis, z. B. 11M"));
		price.setMaxLength(24);
		if (tier.limit > 0) price.setText(String.valueOf((long) tier.limit));
		price.setChangedListener(s -> error = "");
		addDrawableChild(price);
		setInitialFocus(price);

		addDrawableChild(ButtonWidget.builder(Text.literal("Verzauberungen wählen"),
				b -> MinecraftClient.getInstance().setScreen(new EnchantmentScreen(this, item, tier.enchants, () -> { })))
				.dimensions(cx - 100, y0 + 54, 200, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Speichern"), b -> save())
				.dimensions(cx - 100, y0 + 78, 98, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Zurück"), b -> close())
				.dimensions(cx + 2, y0 + 78, 98, 20).build());
	}

	private void save() {
		double v = PriceParser.parse(price.getValue());
		if (v <= 0) {
			error = "Preis nicht erkannt. Beispiel: 11M";
			return;
		}
		tier.limit = v;
		if (isNew) Config.tiers.computeIfAbsent(key, k -> new ArrayList<>()).add(tier);
		Config.saveTiers();
		MinecraftClient.getInstance().setScreen(parent);
	}

	@Override
	public boolean keyPressed(KeyInput event) {
		int k = event.key();
		if (k == 257 || k == 335) {
			save();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void render(DrawContext g, int mx, int my, float delta) {
		super.render(g, mx, my, delta);
		int cx = this.width / 2;
		int y0 = this.height / 2 - 40;
		g.drawCenteredTextWithShadow(this.textRenderer, "Gilt nur mit: " + tier.label(), cx, y0 + 36, 0xFF8E97AB);
		if (!error.isEmpty()) {
			g.drawCenteredTextWithShadow(this.textRenderer, error, cx, y0 + 102, 0xFFFF6666);
		} else {
			double v = PriceParser.parse(price.getValue());
			if (!price.getValue().isBlank() && v > 0) {
				g.drawCenteredTextWithShadow(this.textRenderer, "= $" + Hud.money(v) + " pro Stück", cx, y0 + 102, 0xFF80FF80);
			}
		}
	}

	@Override
	public void close() {
		if (!isNew) Config.saveTiers();
		MinecraftClient.getInstance().setScreen(parent);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
