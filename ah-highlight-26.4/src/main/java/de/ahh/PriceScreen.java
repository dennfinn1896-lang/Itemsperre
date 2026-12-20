package de.ahh;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Preis einstellen: normales Textfeld, Enter speichert. Beispiele: 500k, 25M, 1,5 Mio, 25.000.000 */
public class PriceScreen extends Screen {
	private final Screen parent;
	private final Item item;
	private final ItemStack stack;
	private final SpecialItemRule rule;
	private final String key;
	private EditBox price;
	private String error = "";

	public PriceScreen(Screen parent, Item item) {
		this(parent, item, null);
	}

	public PriceScreen(Screen parent, SpecialItemRule rule) {
		this(parent, SpecialItems.itemOf(rule.itemId), rule);
	}

	private PriceScreen(Screen parent, Item item, SpecialItemRule rule) {
		super(Component.literal("AH-Preis"));
		this.parent = parent;
		this.item = item;
		this.stack = new ItemStack(item);
		this.rule = rule;
		this.key = rule != null ? rule.key() : BuiltInRegistries.ITEM.getKey(item).toString();
	}

	private double currentLimit() {
		if (rule != null) return rule.limit;
		Double d = Config.limits.get(key);
		return d == null ? 0 : d;
	}

	private void addRenderableOnly(net.minecraft.client.gui.components.Renderable r) {
		addRenderableWidget(Ui.layer(r));
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int y0 = this.height / 2 - 28;
		addRenderableOnly(g -> {
			int mx = g.mouseX(), my = g.mouseY();
			Ui.panel(g, cx - 124, y0 - 76, 248, 220);
			Ui.header(g, cx - 124, y0 - 76, 248, 22);
			g.text(this.font, "Preis einstellen", cx - 116, y0 - 69, Ui.ACCENT);
			g.fill(cx - 11, y0 - 53, cx + 11, y0 - 31, Ui.BORDER);
			g.fill(cx - 10, y0 - 52, cx + 10, y0 - 32, 0xFF0C0E14);
		});

		price = new EditBox(this.font, cx - 100, y0, 200, 20, Component.literal("Preis"));
		price.setHint(Component.literal("z. B. 25M oder 500k"));
		price.setMaxLength(24);
		double cur = currentLimit();
		if (cur > 0) price.setValue(String.valueOf((long) cur));
		price.setResponder(s -> error = "");
		addRenderableWidget(price);
		setInitialFocus(price);

		addRenderableWidget(Button.builder(Component.literal("Speichern"), b -> save())
				.bounds(cx - 100, y0 + 40, 98, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Entfernen"), b -> remove())
				.bounds(cx + 2, y0 + 40, 98, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Verzauberungen"),
				b -> {
					java.util.Map<String, Integer> m = Config.requiredEnchantments.computeIfAbsent(key, k -> new java.util.LinkedHashMap<>());
					Minecraft.getInstance().setScreenAndShow(new EnchantmentScreen(this, item, m, () -> {
						if (m.isEmpty()) Config.requiredEnchantments.remove(key);
						Config.saveEnchantments();
					}));
				})
				.bounds(cx - 100, y0 + 64, 200, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Weitere Preisstufen"),
				b -> Minecraft.getInstance().setScreenAndShow(new TierScreen(this, item, key)))
				.bounds(cx - 100, y0 + 88, 200, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Zurück"), b -> onClose())
				.bounds(cx - 100, y0 + 112, 200, 20).build());
			addRenderableOnly(Ui.skinner(this));
	}

	private void save() {
		double v = PriceParser.parse(price.getValue());
		if (v <= 0) {
			error = "Preis nicht erkannt. Beispiel: 500k oder 25M.";
			return;
		}
		if (rule != null) {
			rule.limit = v;
			Config.specialItems.put(rule.key(), rule);
			Config.saveSpecialItems();
		} else {
			Config.limits.put(key, v);
			Config.saveLimits();
		}
		onClose();
	}

	private void remove() {
		if (rule != null) {
			if (rule.builtin) {
				rule.limit = 0;
			} else {
				Config.specialItems.remove(rule.key());
			}
			Config.saveSpecialItems();
		} else {
			Config.limits.remove(key);
			Config.saveLimits();
		}
		if (Config.requiredEnchantments.remove(key) != null) Config.saveEnchantments();
		if (Config.tiers.remove(key) != null) Config.saveTiers();
		onClose();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int k = event.key();
		if (k == 257 || k == 335) { // Enter / Num-Enter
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
		int y0 = this.height / 2 - 28;
		g.item(stack, cx - 8, y0 - 50);
		g.centeredText(this.font, rule != null ? rule.label() : stack.getHoverName().getString(), cx, y0 - 27, 0xFFFFFFFF);
		g.centeredText(this.font, "Angebote bis zu diesem Stückpreis werden markiert", cx, y0 - 16, Ui.MUTED);

		if (!error.isEmpty()) {
			g.centeredText(this.font, error, cx, y0 + 25, 0xFFFF6666);
		} else {
			double v = PriceParser.parse(price.getValue());
			if (!price.getValue().isBlank() && v > 0) {
				g.centeredText(this.font, "= $" + Hud.money(v) + " pro Stück", cx, y0 + 25, 0xFF9BEF7A);
			}
		}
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
