package de.ahh;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

import java.util.ArrayList;

/** Eine Preisstufe bearbeiten: Hoechstpreis + Mindest-Verzauberungen. */
public class TierEditScreen extends Screen {
	private final Screen parent;
	private final Item item;
	private final String key;
	private final Tier tier;
	private final boolean isNew;
	private EditBox price;
	private String error = "";

	public TierEditScreen(Screen parent, Item item, String key, Tier tier, boolean isNew) {
		super(Component.literal("Preisstufe"));
		this.parent = parent;
		this.item = item;
		this.key = key;
		this.tier = tier;
		this.isNew = isNew;
	}

	private void addRenderableOnly(net.minecraft.client.gui.components.Renderable r) {
		addRenderableWidget(Ui.layer(r));
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int y0 = this.height / 2 - 40;
		addRenderableOnly(g -> {
			int mx = g.mouseX(), my = g.mouseY();
			Ui.panel(g, cx - 124, y0 - 34, 248, 160);
			Ui.header(g, cx - 124, y0 - 34, 248, 22);
			g.text(this.font, isNew ? "Neue Preisstufe" : "Preisstufe bearbeiten", cx - 116, y0 - 27, Ui.ACCENT);
		});

		price = new EditBox(this.font, cx - 100, y0 + 10, 200, 20, Component.literal("Preis"));
		price.setHint(Component.literal("Preis, z. B. 11M"));
		price.setMaxLength(24);
		if (tier.limit > 0) price.setValue(String.valueOf((long) tier.limit));
		price.setResponder(s -> error = "");
		addRenderableWidget(price);
		setInitialFocus(price);

		addRenderableWidget(Button.builder(Component.literal("Verzauberungen wählen"),
				b -> Minecraft.getInstance().setScreenAndShow(new EnchantmentScreen(this, item, tier.enchants, () -> { })))
				.bounds(cx - 100, y0 + 54, 200, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Speichern"), b -> save())
				.bounds(cx - 100, y0 + 78, 98, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Zurück"), b -> onClose())
				.bounds(cx + 2, y0 + 78, 98, 20).build());
			addRenderableOnly(Ui.skinner(this));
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
		Minecraft.getInstance().setScreenAndShow(parent);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int k = event.key();
		if (k == 257 || k == 335) {
			save();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mx = g.mouseX(), my = g.mouseY();
		float delta = 0f;
		super.extractRenderState(g);
		int cx = this.width / 2;
		int y0 = this.height / 2 - 40;
		g.centeredText(this.font, "Gilt nur mit: " + tier.label(), cx, y0 + 36, Ui.MUTED);
		if (!error.isEmpty()) {
			g.centeredText(this.font, error, cx, y0 + 102, 0xFFFF6666);
		} else {
			double v = PriceParser.parse(price.getValue());
			if (!price.getValue().isBlank() && v > 0) {
				g.centeredText(this.font, "= $" + Hud.money(v) + " pro Stück", cx, y0 + 102, 0xFF9BEF7A);
			}
		}
	}

	@Override
	public void onClose() {
		if (!isNew) Config.saveTiers();
		Minecraft.getInstance().setScreenAndShow(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
